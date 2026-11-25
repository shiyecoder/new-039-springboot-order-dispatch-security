package com.daijia.controller;

import com.daijia.common.Result;
import com.daijia.common.UserContext;
import com.daijia.config.OpLog;
import com.daijia.entity.SysUser;
import com.daijia.mapper.SysUserMapper;
import com.daijia.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;

/** 认证与个人信息 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired private AuthService authService;
    @Autowired private SysUserMapper userMapper;

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody Map<String, Object> body) {
        String u = body.get("username") == null ? "" : String.valueOf(body.get("username"));
        String p = body.get("password") == null ? "" : String.valueOf(body.get("password"));
        return Result.ok(authService.login(u, p));
    }

    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest req) {
        String auth = req.getHeader("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) authService.logout(auth.substring(7));
        return Result.ok();
    }

    @GetMapping("/profile")
    public Result<Map<String, Object>> profile() {
        SysUser u = userMapper.selectById(UserContext.id());
        Map<String, Object> m = new LinkedHashMap<>(authService.userInfo(u));
        m.put("permissions", authService.permissions(u.getRoleCode()));
        m.put("menus", authService.menuTree(u.getRoleCode()));
        return Result.ok(m);
    }

    @PutMapping("/profile")
    @OpLog(module = "个人中心", action = "修改资料")
    public Result<Void> updateProfile(@RequestBody Map<String, Object> body) {
        authService.updateProfile(UserContext.id(), body);
        return Result.ok();
    }

    @PutMapping("/password")
    @OpLog(module = "个人中心", action = "修改密码")
    public Result<Void> password(@RequestBody Map<String, Object> body) {
        authService.changePassword(UserContext.id(),
                String.valueOf(body.get("oldPassword")), String.valueOf(body.get("newPassword")));
        return Result.ok();
    }
}
