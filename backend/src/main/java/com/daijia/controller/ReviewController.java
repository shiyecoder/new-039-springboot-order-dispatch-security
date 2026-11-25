package com.daijia.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.daijia.common.BizException;
import com.daijia.common.PageResult;
import com.daijia.common.Result;
import com.daijia.common.UserContext;
import com.daijia.config.OpLog;
import com.daijia.entity.DriveOrder;
import com.daijia.entity.Driver;
import com.daijia.entity.OrderReview;
import com.daijia.entity.SysUser;
import com.daijia.mapper.DriveOrderMapper;
import com.daijia.mapper.DriverMapper;
import com.daijia.mapper.OrderReviewMapper;
import com.daijia.mapper.SysUserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

/** 订单评价：客户提交评价、管理员回复、评分汇总 */
@RestController
@RequestMapping("/api/review")
public class ReviewController {

    @Autowired private OrderReviewMapper reviewMapper;
    @Autowired private DriveOrderMapper orderMapper;
    @Autowired private DriverMapper driverMapper;
    @Autowired private SysUserMapper userMapper;

    @GetMapping("/page")
    public Result<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long page,
                                                       @RequestParam(defaultValue = "10") long size,
                                                       @RequestParam(required = false) String rating,
                                                       @RequestParam(required = false) String keyword) {
        QueryWrapper<OrderReview> w = new QueryWrapper<>();
        if (rating != null && !rating.isBlank()) {
            if ("low".equals(rating)) w.le("rating", 3);
            else w.eq("rating", rating);
        }
        if (keyword != null && !keyword.isBlank()) w.like("content", keyword);
        w.orderByDesc("create_time");
        IPage<OrderReview> p = reviewMapper.selectPage(new Page<>(page, size > 100 ? 100 : size), w);

        List<Map<String, Object>> rows = new ArrayList<>();
        for (OrderReview r : p.getRecords()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("rating", r.getRating());
            m.put("content", r.getContent());
            m.put("reply", r.getReply());
            m.put("createTime", r.getCreateTime());
            DriveOrder o = orderMapper.selectById(r.getOrderId());
            m.put("orderNo", o == null ? "—" : o.getOrderNo());
            m.put("orderId", r.getOrderId());
            SysUser c = userMapper.selectById(r.getCustomerId());
            m.put("customerName", c == null ? "—" : c.getRealName());
            Driver d = r.getDriverId() == null ? null : driverMapper.selectById(r.getDriverId());
            m.put("driverName", d == null ? "—" : d.getName());
            rows.add(m);
        }
        return Result.ok(PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize()));
    }

    /** 评分概览：累计、平均、中差评数、待回复差评数 */
    @GetMapping("/summary")
    public Result<Map<String, Object>> summary() {
        Map<String, Object> m = new LinkedHashMap<>();
        Long total = reviewMapper.selectCount(null);
        List<OrderReview> all = reviewMapper.selectList(null);
        double avg = all.stream().filter(r -> r.getRating() != null).mapToInt(OrderReview::getRating).average().orElse(0);
        long low = all.stream().filter(r -> r.getRating() != null && r.getRating() <= 3).count();
        long noReply = all.stream().filter(r -> r.getRating() != null && r.getRating() <= 3
                && (r.getReply() == null || r.getReply().isBlank())).count();
        m.put("total", total);
        m.put("avg", BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP));
        m.put("lowCount", low);
        m.put("lowRate", total == 0 ? "0.00%" : String.format("%.2f%%", low * 100.0 / total));
        m.put("noReply", noReply);
        return Result.ok(m);
    }

    /** 客户提交评价：仅本人已完成订单，一单一评 */
    @PostMapping
    @OpLog(module = "评价", action = "提交订单评价")
    public Result<Void> create(@RequestBody Map<String, Object> body) {
        Long orderId = Long.parseLong(String.valueOf(body.get("orderId")));
        DriveOrder o = orderMapper.selectById(orderId);
        if (o == null) throw new BizException(404, "订单不存在");
        if (!o.getCustomerId().equals(UserContext.id())) throw new BizException(403, "只能评价自己的订单");
        if (o.getStatus() != 3) throw new BizException(400, "行程结束后才能评价");
        Long exist = reviewMapper.selectCount(new QueryWrapper<OrderReview>().eq("order_id", orderId));
        if (exist != null && exist > 0) throw new BizException(400, "该订单已评价");
        int rating = Integer.parseInt(String.valueOf(body.get("rating")));
        if (rating < 1 || rating > 5) throw new BizException(400, "评分需在 1-5 之间");

        OrderReview r = new OrderReview();
        r.setOrderId(orderId);
        r.setCustomerId(o.getCustomerId());
        r.setDriverId(o.getDriverId());
        r.setRating(rating);
        r.setContent(body.get("content") == null ? "" : String.valueOf(body.get("content")));
        r.setCreateTime(LocalDateTime.now());
        reviewMapper.insert(r);

        // 重算司机评分：历史评价均值
        if (o.getDriverId() != null) {
            List<OrderReview> list = reviewMapper.selectList(new QueryWrapper<OrderReview>().eq("driver_id", o.getDriverId()));
            double avg = list.stream().mapToInt(OrderReview::getRating).average().orElse(5);
            Driver du = new Driver();
            du.setId(o.getDriverId());
            du.setRating(BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP));
            driverMapper.updateById(du);
        }
        return Result.ok();
    }

    /** 平台回复评价 */
    @PutMapping("/{id}/reply")
    @OpLog(module = "评价", action = "回复评价")
    public Result<Void> reply(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        UserContext.requireRole("admin");
        String reply = body.get("reply") == null ? "" : String.valueOf(body.get("reply"));
        if (reply.isBlank()) throw new BizException(400, "请填写回复内容");
        OrderReview upd = new OrderReview();
        upd.setId(id);
        upd.setReply(reply);
        upd.setReplyTime(LocalDateTime.now());
        reviewMapper.updateById(upd);
        return Result.ok();
    }
}
