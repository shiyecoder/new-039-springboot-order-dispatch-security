package com.daijia.controller;

import com.daijia.common.Result;
import com.daijia.common.UserContext;
import com.daijia.config.OpLog;
import com.daijia.service.SafetyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 行程分享：客户生成链接，紧急联系人免登录查看 */
@RestController
@RequestMapping("/api")
public class ShareController {

    @Autowired private SafetyService safetyService;

    @PostMapping("/share")
    @OpLog(module = "行程分享", action = "生成行程分享链接")
    public Result<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        Long orderId = Long.parseLong(String.valueOf(body.get("orderId")));
        String name = body.get("contactName") == null ? "家人" : String.valueOf(body.get("contactName"));
        String phone = body.get("contactPhone") == null ? "" : String.valueOf(body.get("contactPhone"));
        return Result.ok(safetyService.share(orderId, name, phone, UserContext.id()));
    }

    /** 免登录查看（分享链接打开即用） */
    @GetMapping("/public/share/{token}")
    public Result<Map<String, Object>> view(@PathVariable String token) {
        return Result.ok(safetyService.viewShare(token));
    }
}
