package com.daijia.controller;

import com.daijia.common.Result;
import com.daijia.common.UserContext;
import com.daijia.mapper.StatsMapper;
import com.daijia.service.SafetyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** 统计看板：概览卡片、趋势、分布、Top 司机 */
@RestController
@RequestMapping("/api/stat")
public class StatController {

    @Autowired private StatsMapper statsMapper;

    /** 首页概览 + 图表数据，一次请求返回，减少首屏请求数 */
    @GetMapping("/dashboard")
    public Result<Map<String, Object>> dashboard() {
        UserContext.requireRole("admin", "dispatcher");
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("overview", statsMapper.overview());
        m.put("trend", statsMapper.trend());
        m.put("hourly", statsMapper.hourly());
        m.put("orderStatus", withStatusName(statsMapper.orderStatus()));
        m.put("eventType", withTypeName(statsMapper.eventType()));
        m.put("compliance", statsMapper.driverCompliance());
        m.put("topDrivers", statsMapper.topDrivers(5));
        m.put("efficiency", statsMapper.eventHandleEfficiency());
        return Result.ok(m);
    }

    /** 司机端收入统计 */
    @GetMapping("/driver/income")
    public Result<Map<String, Object>> driverIncome(@RequestParam(defaultValue = "7") int days) {
        UserContext.requireRole("driver");
        Long driverId = UserContext.driverId();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("summary", statsMapper.driverSummary(driverId));
        m.put("daily", statsMapper.dailyIncome(driverId, days));
        return Result.ok(m);
    }

    private List<Map<String, Object>> withStatusName(List<Map<String, Object>> rows) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            Map<String, Object> m = new LinkedHashMap<>(r);
            Object s = r.get("status");
            int v = s == null ? -1 : ((Number) s).intValue();
            m.put("name", SafetyService.statusName(v));
            out.add(m);
        }
        return out;
    }

    private List<Map<String, Object>> withTypeName(List<Map<String, Object>> rows) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            Map<String, Object> m = new LinkedHashMap<>(r);
            Object t = r.get("type");
            int v = t == null ? -1 : ((Number) t).intValue();
            m.put("name", SafetyService.typeName(v));
            out.add(m);
        }
        return out;
    }
}
