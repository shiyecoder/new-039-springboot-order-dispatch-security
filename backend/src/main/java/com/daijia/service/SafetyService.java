package com.daijia.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.daijia.common.BizException;
import com.daijia.common.PageResult;
import com.daijia.entity.*;
import com.daijia.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 安全监控：轨迹上报、偏航/异常停留判定、安全事件生成与处理、行程分享。
 * 判定口径（需求 3.2 / 3.4）：
 *   偏航     —— 当前位置到「起点→终点」参考线的垂直距离 > 1 公里
 *   异常停留 —— 与上一个轨迹点间隔 >= 10 分钟且位移 < 0.2 公里
 */
@Service
public class SafetyService {

    @Autowired private TripTrackMapper trackMapper;
    @Autowired private SafetyEventMapper eventMapper;
    @Autowired private DriveOrderMapper orderMapper;
    @Autowired private TripShareMapper shareMapper;
    @Autowired private DriverMapper driverMapper;
    @Autowired private SysUserMapper userMapper;

    @Value("${app.safety.yaw-km:1.0}")
    private double yawKm;

    @Value("${app.safety.idle-minutes:10}")
    private int idleMinutes;

    private static final DateTimeFormatter EVENT_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final String[] TYPE_NAME = {"", "偏航", "异常停留", "纠纷", "事故"};
    private static final String[] STATUS_NAME = {"待接单", "已接单", "行程中", "已完成", "已取消"};

    public static String typeName(int t) {
        return t >= 0 && t < TYPE_NAME.length ? TYPE_NAME[t] : "其它";
    }

    public static String statusName(int s) {
        return s >= 0 && s < STATUS_NAME.length ? STATUS_NAME[s] : "未知";
    }

    /**
     * 上报轨迹点：写入 trip_track，同时做偏航与异常停留判定。
     * 命中任一规则即生成安全事件（同一订单同一类型 10 分钟内不重复生成，避免刷屏）。
     */
    @Transactional
    public Map<String, Object> report(Long orderId, BigDecimal lng, BigDecimal lat) {
        DriveOrder o = orderMapper.selectById(orderId);
        if (o == null) throw new BizException(404, "订单不存在");
        if (o.getStatus() != 2) throw new BizException(400, "只有行程中的订单可以上报轨迹");

        LocalDateTime now = LocalDateTime.now();
        TripTrack t = new TripTrack();
        t.setOrderId(orderId);
        t.setLng(lng);
        t.setLat(lat);
        t.setRecordTime(now);
        t.setAbnormal(0);

        TripTrack last = trackMapper.selectOne(new QueryWrapper<TripTrack>()
                .eq("order_id", orderId).orderByDesc("record_time").last("LIMIT 1"));

        int abnormal = 0;
        String reason = null;

        // 规则一：偏航（到参考线的垂直距离）
        if (o.getStartLng() != null && o.getEndLng() != null) {
            double off = distanceToSegment(lng.doubleValue(), lat.doubleValue(),
                    o.getStartLng().doubleValue(), o.getStartLat().doubleValue(),
                    o.getEndLng().doubleValue(), o.getEndLat().doubleValue());
            if (off > yawKm) {
                abnormal = 1;
                reason = String.format("偏离规划路线 %.1f 公里", off);
            }
        }

        // 规则二：异常停留（间隔 >= 10 分钟且几乎没有位移）
        if (abnormal == 0 && last != null) {
            long gapMin = Duration.between(last.getRecordTime(), now).toMinutes();
            double moved = OrderService.geo(last.getLng(), last.getLat(), lng, lat);
            if (gapMin >= idleMinutes && moved < 0.2) {
                abnormal = 2;
                reason = String.format("原地停留 %d 分钟未移动", gapMin);
            }
        }

        t.setAbnormal(abnormal);
        t.setRemark(reason);
        trackMapper.insert(t);

        SafetyEvent event = null;
        if (abnormal > 0) {
            event = createEvent(orderId, abnormal, reason, true);
        }

        // 同步分享链接里的最后位置
        TripShare s = shareMapper.selectOne(new QueryWrapper<TripShare>().eq("order_id", orderId));
        if (s != null) {
            TripShare su = new TripShare();
            su.setId(s.getId());
            su.setLastLocation(String.format("%.5f, %.5f", lng.doubleValue(), lat.doubleValue()));
            su.setUpdateTime(now);
            shareMapper.updateById(su);
        }

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("abnormal", abnormal);
        r.put("abnormalName", abnormal == 0 ? "正常" : typeName(abnormal));
        r.put("remark", reason);
        r.put("eventId", event == null ? null : event.getId());
        r.put("eventNo", event == null ? null : event.getEventNo());
        return r;
    }

    /** 生成安全事件；去重：同订单同类型 10 分钟内只留一条未处理的 */
    public SafetyEvent createEvent(Long orderId, int type, String description, boolean dedup) {
        if (dedup) {
            SafetyEvent exist = eventMapper.selectOne(new QueryWrapper<SafetyEvent>()
                    .eq("order_id", orderId).eq("type", type).eq("status", 0)
                    .ge("create_time", LocalDateTime.now().minusMinutes(10))
                    .orderByDesc("create_time").last("LIMIT 1"));
            if (exist != null) return exist;
        }
        SafetyEvent e = new SafetyEvent();
        e.setEventNo("SE" + LocalDateTime.now().format(EVENT_FMT) + String.format("%02d", new Random().nextInt(100)));
        e.setOrderId(orderId);
        e.setType(type);
        e.setDescription(description == null ? typeName(type) : description);
        e.setStatus(0);
        e.setCreateTime(LocalDateTime.now());
        eventMapper.insert(e);
        return e;
    }

    /** 处理安全事件：写入处理人、结论与处理时间 */
    @Transactional
    public void handle(Long id, String result, Long handlerId) {
        SafetyEvent e = eventMapper.selectById(id);
        if (e == null) throw new BizException(404, "安全事件不存在");
        if (e.getStatus() != null && e.getStatus() == 1) throw new BizException(400, "该事件已处理");
        if (result == null || result.isBlank()) throw new BizException(400, "请填写处理结果");
        SafetyEvent upd = new SafetyEvent();
        upd.setId(id);
        upd.setStatus(1);
        upd.setResult(result);
        upd.setHandlerId(handlerId);
        upd.setHandleTime(LocalDateTime.now());
        eventMapper.updateById(upd);
    }

    public PageResult<Map<String, Object>> page(long page, long size, Map<String, Object> q) {
        if (size <= 0) size = 10;
        if (size > 100) size = 100;
        IPage<Map<String, Object>> p = eventMapper.selectEventPage(new Page<>(page, size), q);
        for (Map<String, Object> r : p.getRecords()) {
            Object t = r.get("type");
            if (t != null) r.put("typeName", typeName(((Number) t).intValue()));
        }
        return PageResult.of(p);
    }

    public Map<String, Object> eventDetail(Long id) {
        Map<String, Object> m = eventMapper.selectEventDetail(id);
        if (m == null) throw new BizException(404, "安全事件不存在");
        Object oid = m.get("orderId");
        if (oid != null) m.put("tracks", tracksOf(((Number) oid).longValue()));
        return m;
    }

    public List<TripTrack> tracksOf(Long orderId) {
        return trackMapper.selectList(new QueryWrapper<TripTrack>()
                .eq("order_id", orderId).orderByAsc("record_time"));
    }

    /** 生成行程分享：令牌 32 位，有效期至行程结束后 2 小时（未结束时给 4 小时） */
    @Transactional
    public Map<String, Object> share(Long orderId, String contactName, String contactPhone, Long customerId) {
        DriveOrder o = orderMapper.selectById(orderId);
        if (o == null) throw new BizException(404, "订单不存在");
        if (!o.getCustomerId().equals(customerId)) throw new BizException(403, "只能分享自己的行程");
        if (o.getStatus() == 3 || o.getStatus() == 4) throw new BizException(400, "行程已结束，无法分享");
        if (contactPhone == null || !contactPhone.matches("^1[3-9]\\d{9}$")) {
            throw new BizException(400, "请填写 11 位紧急联系人手机号");
        }

        TripShare exist = shareMapper.selectOne(new QueryWrapper<TripShare>().eq("order_id", orderId));
        LocalDateTime expire = o.getFinishTime() != null ? o.getFinishTime().plusHours(2) : LocalDateTime.now().plusHours(4);
        String token = UUID.randomUUID().toString().replace("-", "");
        if (exist == null) {
            TripShare s = new TripShare();
            s.setOrderId(orderId);
            s.setContactName(contactName);
            s.setContactPhone(contactPhone);
            s.setShareToken(token);
            s.setLastLocation(o.getStartAddress());
            s.setExpireTime(expire);
            s.setUpdateTime(LocalDateTime.now());
            s.setCreateTime(LocalDateTime.now());
            shareMapper.insert(s);
        } else {
            token = exist.getShareToken();
            TripShare su = new TripShare();
            su.setId(exist.getId());
            su.setContactName(contactName);
            su.setContactPhone(contactPhone);
            su.setExpireTime(expire);
            su.setUpdateTime(LocalDateTime.now());
            shareMapper.updateById(su);
        }
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("shareToken", token);
        r.put("link", "/share/" + token);
        r.put("expireTime", expire);
        return r;
    }

    /** 公开查看分享（无需登录）：令牌有效期内返回订单进度与最后位置 */
    public Map<String, Object> viewShare(String token) {
        TripShare s = shareMapper.selectOne(new QueryWrapper<TripShare>().eq("share_token", token));
        if (s == null) throw new BizException(404, "分享链接不存在或已失效");
        if (s.getExpireTime() != null && s.getExpireTime().isBefore(LocalDateTime.now())) {
            throw new BizException(400, "分享链接已过期");
        }
        Map<String, Object> m = orderMapper.selectOrderDetail(s.getOrderId());
        if (m == null) throw new BizException(404, "订单不存在");
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("orderNo", m.get("orderNo"));
        r.put("status", m.get("status"));
        r.put("statusName", statusName(m.get("status") == null ? -1 : ((Number) m.get("status")).intValue()));
        r.put("startAddress", m.get("startAddress"));
        r.put("endAddress", m.get("endAddress"));
        r.put("driverName", m.get("driverName"));
        r.put("driverPhone", maskPhone(m.get("driverPhone")));
        r.put("lastLocation", s.getLastLocation());
        r.put("contactName", s.getContactName());
        r.put("expireTime", s.getExpireTime());
        r.put("tracks", tracksOf(s.getOrderId()));
        return r;
    }

    private static String maskPhone(Object p) {
        if (p == null) return null;
        String s = String.valueOf(p);
        return s.length() == 11 ? s.substring(0, 3) + "****" + s.substring(7) : s;
    }

    /**
     * 点到线段的球面近似距离（km）：把经纬度按等距圆柱投影换算成公里后做平面几何。
     * 1 度纬度约 111 公里，1 度经度约 111*cos(lat) 公里。
     */
    public static double distanceToSegment(double px, double py, double ax, double ay, double bx, double by) {
        double kx = Math.cos(Math.toRadians((ay + by) / 2)) * 111.0;
        double ky = 111.0;
        double x = px * kx, y = py * ky;
        double x1 = ax * kx, y1 = ay * ky;
        double x2 = bx * kx, y2 = by * ky;
        double dx = x2 - x1, dy = y2 - y1;
        double len2 = dx * dx + dy * dy;
        double t = len2 == 0 ? 0 : ((x - x1) * dx + (y - y1) * dy) / len2;
        t = Math.max(0, Math.min(1, t));
        double cx = x1 + t * dx, cy = y1 + t * dy;
        return Math.hypot(x - cx, y - cy);
    }
}
