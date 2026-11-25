package com.daijia.controller;

import com.daijia.common.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;

/** 字典：车型、订单状态、事件类型、告警等级，前端筛选与标签统一取此处 */
@RestController
@RequestMapping("/api/dict")
public class DictController {

    @GetMapping("/{type}")
    public Result<List<Map<String, Object>>> dict(@PathVariable String type) {
        switch (type) {
            case "carType":
                return Result.ok(items("小型轿车", "中型SUV", "商务MPV", "豪华轿车"));
            case "orderStatus":
                return Result.ok(pairs(new String[]{"待接单", "已接单", "行程中", "已完成", "已取消"}));
            case "eventType":
                return Result.ok(pairs(new String[]{"", "偏航", "异常停留", "纠纷", "事故"}));
            case "auditStatus":
                return Result.ok(pairs(new String[]{"未审核", "审核通过", "审核驳回"}));
            case "course":
                return Result.ok(items("安全驾驶与服务规范", "夜间风险识别", "客户沟通与纠纷处理", "应急处置与急救常识"));
            default:
                return Result.ok(Collections.emptyList());
        }
    }

    private List<Map<String, Object>> items(String... names) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (String n : names) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("label", n);
            m.put("value", n);
            list.add(m);
        }
        return list;
    }

    private List<Map<String, Object>> pairs(String[] names) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (int i = 0; i < names.length; i++) {
            if (names[i].isEmpty()) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("label", names[i]);
            m.put("value", i);
            list.add(m);
        }
        return list;
    }
}
