package com.daijia.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.daijia.common.BizException;
import com.daijia.common.PageResult;
import com.daijia.common.Result;
import com.daijia.common.UserContext;
import com.daijia.config.OpLog;
import com.daijia.entity.SysUser;
import com.daijia.mapper.SysUserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

/** 用户管理：账号增删改查、启用禁用、重置密码 */
@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired private SysUserMapper userMapper;
    @Autowired private PasswordEncoder encoder;

    @GetMapping("/page")
    public Result<PageResult<SysUser>> page(@RequestParam(defaultValue = "1") long page,
                                            @RequestParam(defaultValue = "10") long size,
                                            @RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) String roleCode,
                                            @RequestParam(required = false) String status) {
        UserContext.requireRole("admin");
        QueryWrapper<SysUser> w = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            w.and(q -> q.like("username", keyword).or().like("real_name", keyword).or().like("phone", keyword));
        }
        if (roleCode != null && !roleCode.isBlank()) w.eq("role_code", roleCode);
        if (status != null && !status.isBlank()) w.eq("status", status);
        w.orderByDesc("create_time");
        IPage<SysUser> p = userMapper.selectPage(new Page<>(page, size > 100 ? 100 : size), w);
        p.getRecords().forEach(u -> u.setPassword(null));
        return Result.ok(PageResult.of(p));
    }

    @PostMapping
    @OpLog(module = "用户管理", action = "新增用户")
    public Result<Void> create(@RequestBody Map<String, Object> body) {
        UserContext.requireRole("admin");
        String username = str(body.get("username"));
        if (username.isEmpty()) throw new BizException(400, "账号不能为空");
        Long c = userMapper.selectCount(new QueryWrapper<SysUser>().eq("username", username));
        if (c != null && c > 0) throw new BizException(400, "账号已存在");
        SysUser u = new SysUser();
        u.setUsername(username);
        u.setPassword(encoder.encode(body.get("password") == null ? "123456" : String.valueOf(body.get("password"))));
        u.setRealName(str(body.get("realName")));
        u.setPhone(str(body.get("phone")));
        u.setAvatar(body.get("avatar") == null ? null : String.valueOf(body.get("avatar")));
        u.setRoleCode(body.get("roleCode") == null ? "customer" : String.valueOf(body.get("roleCode")));
        u.setStatus(1);
        u.setCreateTime(LocalDateTime.now());
        u.setUpdateTime(LocalDateTime.now());
        userMapper.insert(u);
        return Result.ok();
    }

    @PutMapping("/{id}")
    @OpLog(module = "用户管理", action = "编辑用户")
    public Result<Void> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        UserContext.requireRole("admin");
        SysUser upd = new SysUser();
        upd.setId(id);
        if (body.get("realName") != null) upd.setRealName(str(body.get("realName")));
        if (body.get("phone") != null) upd.setPhone(str(body.get("phone")));
        if (body.get("roleCode") != null) upd.setRoleCode(String.valueOf(body.get("roleCode")));
        if (body.get("status") != null) upd.setStatus(Integer.parseInt(String.valueOf(body.get("status"))));
        if (body.get("avatar") != null) upd.setAvatar(String.valueOf(body.get("avatar")));
        userMapper.updateById(upd);
        return Result.ok();
    }

    /** 重置密码为 123456 */
    @PutMapping("/{id}/reset-password")
    @OpLog(module = "用户管理", action = "重置密码")
    public Result<Void> reset(@PathVariable Long id) {
        UserContext.requireRole("admin");
        SysUser upd = new SysUser();
        upd.setId(id);
        upd.setPassword(encoder.encode("123456"));
        userMapper.updateById(upd);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @OpLog(module = "用户管理", action = "删除用户")
    public Result<Void> delete(@PathVariable Long id) {
        UserContext.requireRole("admin");
        if (id != null && id == 1L) throw new BizException(400, "内置管理员不可删除");
        userMapper.deleteById(id);
        return Result.ok();
    }

    private static String str(Object o) { return o == null ? "" : String.valueOf(o).trim(); }
}
