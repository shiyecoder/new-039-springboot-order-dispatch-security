package com.daijia.controller;

import com.daijia.common.PageResult;
import com.daijia.common.Result;
import com.daijia.common.UserContext;
import com.daijia.config.OpLog;
import com.daijia.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 订单：下单、接单、开始、结束、取消、派单、查询 */
@RestController
@RequestMapping("/api/order")
public class OrderController {

    @Autowired private OrderService orderService;

    /** 客户下单（就近派单，返回候选司机与预估费用） */
    @PostMapping
    @OpLog(module = "订单", action = "创建代驾订单")
    public Result<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        return Result.ok(orderService.create(UserContext.id(), body));
    }

    /** 订单分页：客户只看自己，司机只看自己，调度/管理员看全部 */
    @GetMapping("/page")
    public Result<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long page,
                                                       @RequestParam(defaultValue = "10") long size,
                                                       @RequestParam(required = false) String keyword,
                                                       @RequestParam(required = false) String status,
                                                       @RequestParam(required = false) String carType,
                                                       @RequestParam(required = false) String startDate,
                                                       @RequestParam(required = false) String endDate) {
        Map<String, Object> q = new HashMap<>();
        q.put("keyword", keyword);
        q.put("status", status);
        q.put("carType", carType);
        q.put("startDate", startDate);
        q.put("endDate", endDate);
        String role = UserContext.role();
        if ("customer".equals(role)) q.put("customerId", UserContext.id());
        if ("driver".equals(role)) q.put("driverId", UserContext.driverId());
        return Result.ok(orderService.page(page, size, q));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(orderService.detail(id));
    }

    /** 司机接单 */
    @PostMapping("/{id}/accept")
    @OpLog(module = "订单", action = "司机接单")
    public Result<Void> accept(@PathVariable Long id) {
        orderService.accept(id, UserContext.driverId());
        return Result.ok();
    }

    /** 开始行程：必须携带与订单一致的身份码 */
    @PostMapping("/{id}/start")
    @OpLog(module = "订单", action = "核对身份码开始行程")
    public Result<Void> start(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        String code = body == null || body.get("verifyCode") == null ? null : String.valueOf(body.get("verifyCode"));
        orderService.start(id, code, UserContext.driverId());
        return Result.ok();
    }

    /** 结束计费：按实际里程与时长算钱 */
    @PostMapping("/{id}/finish")
    @OpLog(module = "订单", action = "结束行程计费")
    public Result<Map<String, Object>> finish(@PathVariable Long id,
                                              @RequestBody(required = false) Map<String, Object> body) {
        BigDecimal distance = null;
        Integer duration = null;
        if (body != null) {
            if (body.get("distance") != null && !String.valueOf(body.get("distance")).isBlank()) {
                distance = new BigDecimal(String.valueOf(body.get("distance")));
            }
            if (body.get("duration") != null && !String.valueOf(body.get("duration")).isBlank()) {
                duration = new BigDecimal(String.valueOf(body.get("duration"))).intValue();
            }
        }
        return Result.ok(orderService.finish(id, distance, duration, UserContext.driverId()));
    }

    /** 取消订单：客户取消自己的、司机取消本单、调度/管理员可取消任意单 */
    @PostMapping("/{id}/cancel")
    @OpLog(module = "订单", action = "取消订单")
    public Result<Void> cancel(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        String reason = body == null || body.get("reason") == null ? null : String.valueOf(body.get("reason"));
        orderService.cancel(id, reason, UserContext.id(), "driver".equals(UserContext.role()));
        return Result.ok();
    }

    /** 调度手动派单 */
    @PostMapping("/{id}/dispatch")
    @OpLog(module = "调度派单", action = "手动派单")
    public Result<Void> dispatch(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        UserContext.requireRole("admin", "dispatcher");
        Long driverId = new BigDecimal(String.valueOf(body.get("driverId"))).longValue();
        String note = body.get("note") == null ? "" : String.valueOf(body.get("note"));
        orderService.dispatch(id, driverId, note, UserContext.id());
        return Result.ok();
    }

    /** 司机接单列表（已接单待开始 + 行程中） */
    @GetMapping("/driver/active")
    public Result<List<Map<String, Object>>> driverActive() {
        UserContext.requireRole("driver");
        return Result.ok(orderService.driverActive(UserContext.driverId()));
    }

    /** 听单池：司机端首页展示全平台待接单订单 */
    @GetMapping("/pending")
    public Result<List<Map<String, Object>>> pending(@RequestParam(defaultValue = "8") int limit) {
        UserContext.requireRole("driver");
        return Result.ok(orderService.pending(limit));
    }
}
