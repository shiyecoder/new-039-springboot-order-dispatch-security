package com.daijia.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.daijia.common.PageResult;
import com.daijia.common.Result;
import com.daijia.common.UserContext;
import com.daijia.entity.SysOperationLog;
import com.daijia.entity.SysUser;
import com.daijia.mapper.SysOperationLogMapper;
import com.daijia.mapper.SysUserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** 操作日志查询 */
@RestController
@RequestMapping("/api/log")
public class LogController {

    @Autowired private SysOperationLogMapper logMapper;
    @Autowired private SysUserMapper userMapper;

    @GetMapping("/page")
    public Result<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long page,
                                                       @RequestParam(defaultValue = "10") long size,
                                                       @RequestParam(required = false) String keyword,
                                                       @RequestParam(required = false) String module,
                                                       @RequestParam(required = false) String startDate,
                                                       @RequestParam(required = false) String endDate) {
        UserContext.requireRole("admin");
        QueryWrapper<SysOperationLog> w = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) w.and(q -> q.like("action", keyword).or().like("request_uri", keyword));
        if (module != null && !module.isBlank()) w.eq("module", module);
        if (startDate != null && !startDate.isBlank()) w.ge("create_time", startDate + " 00:00:00");
        if (endDate != null && !endDate.isBlank()) w.le("create_time", endDate + " 23:59:59");
        w.orderByDesc("create_time");
        IPage<SysOperationLog> p = logMapper.selectPage(new Page<>(page, size > 100 ? 100 : size), w);

        Map<Long, String> nameCache = new HashMap<>();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SysOperationLog l : p.getRecords()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", l.getId());
            String on = "—";
            if (l.getOperatorId() != null) {
                on = nameCache.computeIfAbsent(l.getOperatorId(), id -> {
                    SysUser u = userMapper.selectById(id);
                    return u == null ? "—" : u.getRealName();
                });
            }
            m.put("operatorName", on);
            m.put("module", l.getModule());
            m.put("action", l.getAction());
            m.put("requestUri", l.getRequestUri());
            m.put("requestMethod", l.getRequestMethod());
            m.put("params", l.getParams());
            m.put("ip", l.getIp());
            m.put("costMs", l.getCostMs());
            m.put("createTime", l.getCreateTime());
            rows.add(m);
        }
        return Result.ok(PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize()));
    }
}
