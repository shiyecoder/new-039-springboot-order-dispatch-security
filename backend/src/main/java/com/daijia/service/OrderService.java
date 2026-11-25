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
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 订单主流程：下单 -> 派单 -> 接单 -> 核对身份码开始 -> 结束计费。
 * 状态机：0 待接单 → 1 已接单 → 2 行程中 → 3 已完成；0/1 可取消为 4。
 */
@Service
public class OrderService {

    @Autowired private DriveOrderMapper orderMapper;
    @Autowired private DriverMapper driverMapper;
    @Autowired private SysUserMapper userMapper;
    @Autowired private TripShareMapper shareMapper;
    @Autowired private SafetyService safetyService;

    /** 夜间加价系数（22:00 - 06:00） */
    @Value("${app.fee.night-rate:1.2}")
    private BigDecimal nightRate;

    private static final DateTimeFormatter ORDER_NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    /** 车型起步价 */
    private BigDecimal basePrice(String carType) {
        if (carType == null) return new BigDecimal("18.00");
        switch (carType) {
            case "中型SUV": return new BigDecimal("22.00");
            case "商务MPV": return new BigDecimal("28.00");
            default: return new BigDecimal("18.00");
        }
    }

    /** 车型配图（本地静态资源，避免外链） */
    public String carImage(String carType) {
        if (carType == null) return "/uploads/seed/vehicle/01.jpg";
        switch (carType) {
            case "中型SUV": return "/uploads/seed/vehicle/02.jpg";
            case "商务MPV": return "/uploads/seed/vehicle/03.jpg";
            case "豪华轿车": return "/uploads/seed/vehicle/04.jpg";
            default: return "/uploads/seed/vehicle/01.jpg";
        }
    }

    /** 预估费用：起步价 + 里程单价 2.8 元/km + 时长单价 0.6 元/分钟，夜间加收 20% */
    public BigDecimal estimate(String carType, BigDecimal km, int minutes, LocalDateTime at) {
        BigDecimal amount = basePrice(carType)
                .add(km.multiply(new BigDecimal("2.80")))
                .add(new BigDecimal(minutes).multiply(new BigDecimal("0.60")));
        int h = at.getHour();
        if (h >= 22 || h < 6) amount = amount.multiply(nightRate);
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    @Transactional
    public Map<String, Object> create(Long customerId, Map<String, Object> body) {
        String start = str(body.get("startAddress"));
        String end = str(body.get("endAddress"));
        String carType = str(body.get("carType"));
        if (start.isEmpty()) throw new BizException(400, "请填写起点");
        if (end.isEmpty()) throw new BizException(400, "请填写终点");
        if (carType.isEmpty()) carType = "小型轿车";

        BigDecimal km = num(body.get("distance"), new BigDecimal("6.00"));
        int minutes = num(body.get("duration"), new BigDecimal("20")).intValue();

        DriveOrder o = new DriveOrder();
        o.setOrderNo("DJ" + LocalDateTime.now().format(ORDER_NO_FMT) + String.format("%03d", new Random().nextInt(1000)));
        o.setCustomerId(customerId);
        o.setStartAddress(start);
        o.setEndAddress(end);
        o.setCarType(carType);
        o.setCarImage(carImage(carType));
        o.setDistance(km);
        o.setDuration(minutes);
        o.setAmount(estimate(carType, km, minutes, LocalDateTime.now()));
        o.setVerifyCode(String.format("%04d", new Random().nextInt(10000)));
        o.setStatus(0);
        o.setDispatchType(1);
        o.setStartLng(num(body.get("startLng"), new BigDecimal("120.155070")));
        o.setStartLat(num(body.get("startLat"), new BigDecimal("30.274085")));
        o.setEndLng(num(body.get("endLng"), new BigDecimal("120.210000")));
        o.setEndLat(num(body.get("endLat"), new BigDecimal("30.208000")));
        o.setCreateTime(LocalDateTime.now());
        o.setUpdateTime(LocalDateTime.now());
        orderMapper.insert(o);

        // 自动派单：找距离最近且评分高的可用司机
        Map<String, Object> candidate = nearestDriver(o);
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("id", o.getId());
        resp.put("orderNo", o.getOrderNo());
        resp.put("amount", o.getAmount());
        resp.put("verifyCode", o.getVerifyCode());
        resp.put("candidate", candidate);
        return resp;
    }

    /** 就近派单：在线的、背景审核通过、培训通过的司机，按 (距离 - 评分*0.3) 升序取第一名 */
    public Map<String, Object> nearestDriver(DriveOrder o) {
        List<Driver> drivers = driverMapper.selectList(new QueryWrapper<Driver>()
                .eq("background_check", 1).eq("training_passed", 1).eq("online", 1).eq("status", 1));
        if (drivers.isEmpty()) return null;
        Driver best = null;
        double bestScore = Double.MAX_VALUE;
        double bestKm = 0;
        for (Driver d : drivers) {
            if (d.getLng() == null || d.getLat() == null) continue;
            double km = geo(o.getStartLng(), o.getStartLat(), d.getLng(), d.getLat());
            double score = km - d.getRating().doubleValue() * 0.3;
            if (score < bestScore) {
                bestScore = score;
                bestKm = km;
                best = d;
            }
        }
        if (best == null) return null;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", best.getId());
        m.put("name", best.getName());
        m.put("rating", best.getRating());
        m.put("avatar", best.getAvatar());
        m.put("distanceKm", Math.round(bestKm * 10) / 10.0);
        return m;
    }

    /** 司机接单：必须背景审核与培训均通过，且订单仍在待接单 */
    @Transactional
    public void accept(Long orderId, Long driverId) {
        DriveOrder o = mustGet(orderId);
        if (o.getStatus() != 0) throw new BizException(400, "该订单已被接单或已取消");
        Driver d = driverMapper.selectById(driverId);
        if (d == null) throw new BizException(404, "司机不存在");
        if (d.getBackgroundCheck() == null || d.getBackgroundCheck() != 1) {
            throw new BizException(403, "背景审核未通过，暂不能接单");
        }
        if (d.getTrainingPassed() == null || d.getTrainingPassed() != 1) {
            throw new BizException(403, "培训考核未通过，暂不能接单");
        }
        DriveOrder upd = new DriveOrder();
        upd.setId(orderId);
        upd.setDriverId(driverId);
        upd.setStatus(1);
        upd.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(upd);

        // 司机接单后离线，避免同时被派多单
        Driver du = new Driver();
        du.setId(driverId);
        du.setOnline(0);
        driverMapper.updateById(du);
    }

    /** 开始行程：必须核对上车身份码，未核对不允许开始计费（需求 3.4 第 2 条） */
    @Transactional
    public void start(Long orderId, String verifyCode, Long operatorDriverId) {
        DriveOrder o = mustGet(orderId);
        if (o.getStatus() == 2) throw new BizException(400, "行程已开始");
        if (o.getStatus() != 1) throw new BizException(400, "当前状态不能开始行程");
        if (verifyCode == null || !verifyCode.trim().equals(o.getVerifyCode())) {
            throw new BizException(400, "身份码不一致，请与客户重新核对");
        }
        if (operatorDriverId != null && o.getDriverId() != null && !operatorDriverId.equals(o.getDriverId())) {
            throw new BizException(403, "不是本单司机，无权操作");
        }
        DriveOrder upd = new DriveOrder();
        upd.setId(orderId);
        upd.setStatus(2);
        upd.setStartTime(LocalDateTime.now());
        upd.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(upd);

        // 行程开始即刷新分享有效期（行程结束后 2 小时，开始阶段先给 4 小时兜底）
        TripShare s = shareMapper.selectOne(new QueryWrapper<TripShare>().eq("order_id", orderId));
        if (s != null) {
            TripShare su = new TripShare();
            su.setId(s.getId());
            su.setExpireTime(LocalDateTime.now().plusHours(4));
            su.setUpdateTime(LocalDateTime.now());
            shareMapper.updateById(su);
        }
    }

    /** 结束行程并计费：按实际里程与时长计算，写入完成时间并回写司机接单量 */
    @Transactional
    public Map<String, Object> finish(Long orderId, BigDecimal distance, Integer duration, Long operatorDriverId) {
        DriveOrder o = mustGet(orderId);
        if (o.getStatus() != 2) throw new BizException(400, "只有行程中的订单可以结束");
        if (operatorDriverId != null && o.getDriverId() != null && !operatorDriverId.equals(o.getDriverId())) {
            throw new BizException(403, "不是本单司机，无权操作");
        }
        BigDecimal km = distance != null ? distance : o.getDistance();
        if (km == null) km = new BigDecimal("5.00");
        LocalDateTime now = LocalDateTime.now();
        int minutes = duration != null ? duration
                : (o.getStartTime() == null ? 20 : (int) Math.max(1, Duration.between(o.getStartTime(), now).toMinutes()));
        BigDecimal amount = estimate(o.getCarType(), km, minutes, o.getStartTime() == null ? now : o.getStartTime());

        DriveOrder upd = new DriveOrder();
        upd.setId(orderId);
        upd.setStatus(3);
        upd.setDistance(km);
        upd.setDuration(minutes);
        upd.setAmount(amount);
        upd.setFinishTime(now);
        upd.setUpdateTime(now);
        orderMapper.updateById(upd);

        if (o.getDriverId() != null) {
            Driver d = driverMapper.selectById(o.getDriverId());
            if (d != null) {
                Driver du = new Driver();
                du.setId(d.getId());
                du.setTotalOrders((d.getTotalOrders() == null ? 0 : d.getTotalOrders()) + 1);
                du.setOnline(1);
                driverMapper.updateById(du);
            }
            // 行程结束后分享链接再保留 2 小时（需求 3.4 第 4 条）
            TripShare s = shareMapper.selectOne(new QueryWrapper<TripShare>().eq("order_id", orderId));
            if (s != null) {
                TripShare su = new TripShare();
                su.setId(s.getId());
                su.setExpireTime(now.plusHours(2));
                su.setLastLocation(o.getEndAddress());
                su.setUpdateTime(now);
                shareMapper.updateById(su);
            }
        }

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("amount", amount);
        r.put("distance", km);
        r.put("duration", minutes);
        r.put("finishTime", now);
        return r;
    }

    @Transactional
    public void cancel(Long orderId, String reason, Long operatorId, boolean byDriver) {
        DriveOrder o = mustGet(orderId);
        if (o.getStatus() == 3 || o.getStatus() == 4) throw new BizException(400, "订单已结束，不能取消");
        if (o.getStatus() == 2 && !byDriver) throw new BizException(400, "行程中不能取消，请联系调度介入");
        DriveOrder upd = new DriveOrder();
        upd.setId(orderId);
        upd.setStatus(4);
        upd.setCancelReason(reason == null || reason.isBlank() ? "用户取消" : reason);
        upd.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(upd);
        if (o.getDriverId() != null) {
            Driver du = new Driver();
            du.setId(o.getDriverId());
            du.setOnline(1);
            driverMapper.updateById(du);
        }
    }

    /** 调度手动派单：无司机接单或客户指定时由调度介入 */
    @Transactional
    public void dispatch(Long orderId, Long driverId, String note, Long dispatcherId) {
        DriveOrder o = mustGet(orderId);
        if (o.getStatus() != 0) throw new BizException(400, "只有待接单订单可以手动派单");
        Driver d = driverMapper.selectById(driverId);
        if (d == null) throw new BizException(404, "司机不存在");
        if (d.getBackgroundCheck() == null || d.getBackgroundCheck() != 1) throw new BizException(400, "该司机背景审核未通过");
        if (d.getTrainingPassed() == null || d.getTrainingPassed() != 1) throw new BizException(400, "该司机培训未通过");
        DriveOrder upd = new DriveOrder();
        upd.setId(orderId);
        upd.setDriverId(driverId);
        upd.setStatus(1);
        upd.setDispatchType(2);
        upd.setDispatchNote((note == null ? "" : note) + " | 调度员#" + dispatcherId);
        upd.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(upd);

        Driver du = new Driver();
        du.setId(driverId);
        du.setOnline(0);
        driverMapper.updateById(du);
    }

    public DriveOrder mustGet(Long id) {
        DriveOrder o = orderMapper.selectById(id);
        if (o == null) throw new BizException(404, "订单不存在");
        return o;
    }

    public PageResult<Map<String, Object>> page(long page, long size, Map<String, Object> q) {
        if (size <= 0) size = 10;
        if (size > 100) size = 100;
        IPage<Map<String, Object>> p = orderMapper.selectOrderPage(new Page<>(page, size), q);
        return PageResult.of(p);
    }

    public Map<String, Object> detail(Long id) {
        Map<String, Object> m = orderMapper.selectOrderDetail(id);
        if (m == null) throw new BizException(404, "订单不存在");
        m.put("tracks", safetyService.tracksOf(id));
        return m;
    }

    /** 司机今日待办：已接单待开始的 + 行程中的 */
    public List<Map<String, Object>> driverActive(Long driverId) {
        Map<String, Object> q = new HashMap<>();
        q.put("driverId", driverId);
        q.put("status", null);
        IPage<Map<String, Object>> p = orderMapper.selectOrderPage(new Page<>(1, 20), q);
        List<Map<String, Object>> list = new ArrayList<>();
        for (Map<String, Object> r : p.getRecords()) {
            Object st = r.get("status");
            int s = st == null ? -1 : ((Number) st).intValue();
            if (s == 1 || s == 2) list.add(r);
        }
        return list;
    }

    /** 听单池：全平台待接单且未被接走的订单，按时间倒序 */
    public List<Map<String, Object>> pending(int limit) {
        Map<String, Object> q = new HashMap<>();
        q.put("status", 0);
        IPage<Map<String, Object>> p = orderMapper.selectOrderPage(new Page<>(1, limit <= 0 ? 8 : limit), q);
        return p.getRecords();
    }

    private static String str(Object o) { return o == null ? "" : String.valueOf(o).trim(); }

    private static BigDecimal num(Object o, BigDecimal def) {
        if (o == null || String.valueOf(o).isBlank()) return def;
        try {
            return new BigDecimal(String.valueOf(o));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    /** 两点球面距离（km），就近派单与偏航判断共用 */
    public static double geo(BigDecimal lng1, BigDecimal lat1, BigDecimal lng2, BigDecimal lat2) {
        if (lng1 == null || lat1 == null || lng2 == null || lat2 == null) return 0;
        double r = 6371.0;
        double dLat = Math.toRadians(lat2.doubleValue() - lat1.doubleValue());
        double dLng = Math.toRadians(lng2.doubleValue() - lng1.doubleValue());
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1.doubleValue())) * Math.cos(Math.toRadians(lat2.doubleValue()))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
