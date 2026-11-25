package com.daijia.controller;

import com.daijia.common.PageResult;
import com.daijia.common.Result;
import com.daijia.common.UserContext;
import com.daijia.config.OpLog;
import com.daijia.entity.TripTrack;
import com.daijia.service.SafetyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** 轨迹上报与安全事件 */
@RestController
@RequestMapping("/api")
public class SafetyEventController {

    @Autowired private SafetyService safetyService;

    /** 上报轨迹点：返回是否触发异常（1 偏航 2 异常停留） */
    @PostMapping("/track")
    @OpLog(module = "安全监控", action = "上报轨迹")
    public Result<Map<String, Object>> track(@RequestBody Map<String, Object> body) {
        Long orderId = new BigDecimal(String.valueOf(body.get("orderId"))).longValue();
        BigDecimal lng = new BigDecimal(String.valueOf(body.get("lng")));
        BigDecimal lat = new BigDecimal(String.valueOf(body.get("lat")));
        return Result.ok(safetyService.report(orderId, lng, lat));
    }

    @GetMapping("/track/{orderId}")
    public Result<List<TripTrack>> tracks(@PathVariable Long orderId) {
        return Result.ok(safetyService.tracksOf(orderId));
    }

    /** 安全事件分页 */
    @GetMapping("/safety-event/page")
    public Result<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long page,
                                                       @RequestParam(defaultValue = "10") long size,
                                                       @RequestParam(required = false) String type,
                                                       @RequestParam(required = false) String status,
                                                       @RequestParam(required = false) String keyword) {
        UserContext.requireRole("admin", "dispatcher");
        Map<String, Object> q = new java.util.HashMap<>();
        q.put("type", type);
        q.put("status", status);
        q.put("keyword", keyword);
        return Result.ok(safetyService.page(page, size, q));
    }

    @GetMapping("/safety-event/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(safetyService.eventDetail(id));
    }

    /** 上报安全事件（司机或客户）：纠纷、事故等非自动判定类型 */
    @PostMapping("/safety-event")
    @OpLog(module = "安全事件", action = "上报安全事件")
    public Result<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        Long orderId = new BigDecimal(String.valueOf(body.get("orderId"))).longValue();
        int type = new BigDecimal(String.valueOf(body.get("type"))).intValue();
        if (type < 1 || type > 4) return Result.fail(400, "事件类型不合法");
        String desc = body.get("description") == null ? "" : String.valueOf(body.get("description"));
        if (desc.isBlank()) return Result.fail(400, "请填写事件描述");
        var e = safetyService.createEvent(orderId, type, desc, false);
        Map<String, Object> r = new java.util.LinkedHashMap<>();
        r.put("id", e.getId());
        r.put("eventNo", e.getEventNo());
        return Result.ok(r);
    }

    /** 处理安全事件 */
    @PutMapping("/safety-event/{id}/handle")
    @OpLog(module = "安全事件", action = "处理安全事件")
    public Result<Void> handle(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        UserContext.requireRole("admin", "dispatcher");
        String result = body.get("result") == null ? "" : String.valueOf(body.get("result"));
        safetyService.handle(id, result, UserContext.id());
        return Result.ok();
    }
}
