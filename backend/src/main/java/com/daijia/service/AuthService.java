package com.daijia.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.daijia.common.BizException;
import com.daijia.common.LoginUser;
import com.daijia.config.JwtUtil;
import com.daijia.config.TokenBlacklist;
import com.daijia.entity.*;
import com.daijia.mapper.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/** 认证、个人资料、权限与菜单 */
@Service
public class AuthService {

    @Autowired private SysUserMapper userMapper;
    @Autowired private SysRoleMapper roleMapper;
    @Autowired private SysMenuMapper menuMapper;
    @Autowired private SysRoleMenuMapper roleMenuMapper;
    @Autowired private DriverMapper driverMapper;
    @Autowired private PasswordEncoder encoder;
    @Autowired private JwtUtil jwtUtil;
    @Autowired private TokenBlacklist blacklist;

    private static final ObjectMapper JSON = new ObjectMapper();

    /** 账号密码登录，返回 token + 用户信息 + 权限点 + 菜单树 */
    public Map<String, Object> login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new BizException(400, "请输入账号和密码");
        }
        SysUser u = userMapper.selectOne(new QueryWrapper<SysUser>().eq("username", username.trim()));
        if (u == null) throw new BizException(401, "账号不存在");
        if (u.getStatus() != null && u.getStatus() == 0) throw new BizException(403, "账号已被禁用，请联系管理员");
        if (!encoder.matches(password, u.getPassword())) throw new BizException(401, "密码错误");

        // 司机账号必须背景审核与培训均通过才能进入司机端（需求 3.4 第 1 条）
        Long driverId = null;
        if ("driver".equals(u.getRoleCode())) {
            Driver d = driverMapper.selectOne(new QueryWrapper<Driver>().eq("user_id", u.getId()));
            if (d == null) throw new BizException(403, "司机档案不存在，请联系管理员");
            driverId = d.getId();
        }

        SysUser upd = new SysUser();
        upd.setId(u.getId());
        upd.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(upd);

        LoginUser lu = new LoginUser(u.getId(), u.getUsername(), u.getRealName(), u.getRoleCode(), driverId);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("token", jwtUtil.create(lu));
        data.put("userInfo", userInfo(u, driverId));
        data.put("permissions", permissions(u.getRoleCode()));
        data.put("menus", menuTree(u.getRoleCode()));
        return data;
    }

    public void logout(String token) {
        if (token != null && !token.isBlank()) blacklist.add(token, jwtUtil.getExpireSeconds());
    }

    public Map<String, Object> userInfo(SysUser u) {
        return userInfo(u, null);
    }

    public Map<String, Object> userInfo(SysUser u, Long driverId) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("username", u.getUsername());
        m.put("realName", u.getRealName());
        m.put("phone", u.getPhone());
        m.put("avatar", u.getAvatar());
        m.put("roleCode", u.getRoleCode());
        m.put("status", u.getStatus());
        m.put("lastLoginAt", u.getLastLoginAt());
        if (driverId == null && "driver".equals(u.getRoleCode())) {
            Driver d = driverMapper.selectOne(new QueryWrapper<Driver>().eq("user_id", u.getId()));
            if (d != null) driverId = d.getId();
        }
        m.put("driverId", driverId);
        return m;
    }

    /** 权限点：sys_role.permissions 存 JSON 数组 */
    public List<String> permissions(String roleCode) {
        SysRole r = roleMapper.selectOne(new QueryWrapper<SysRole>().eq("code", roleCode));
        if (r == null || r.getPermissions() == null) return Collections.emptyList();
        try {
            return JSON.readValue(r.getPermissions(), new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    /** 菜单树：按角色 -> 角色菜单 -> 菜单，父子组装；按钮类不进树 */
    public List<Map<String, Object>> menuTree(String roleCode) {
        SysRole r = roleMapper.selectOne(new QueryWrapper<SysRole>().eq("code", roleCode));
        if (r == null) return Collections.emptyList();
        List<SysRoleMenu> rels = roleMenuMapper.selectList(new QueryWrapper<SysRoleMenu>().eq("role_id", r.getId()));
        Set<Long> menuIds = rels.stream().map(SysRoleMenu::getMenuId).collect(Collectors.toSet());
        if (menuIds.isEmpty()) return Collections.emptyList();
        List<SysMenu> menus = menuMapper.selectList(new QueryWrapper<SysMenu>()
                .in("id", menuIds).eq("visible", 1).ne("type", 3).orderByAsc("sort"));
        Map<Long, Map<String, Object>> nodes = new LinkedHashMap<>();
        for (SysMenu m : menus) {
            Map<String, Object> n = new LinkedHashMap<>();
            n.put("id", m.getId());
            n.put("name", m.getName());
            n.put("path", m.getPath());
            n.put("type", m.getType());
            n.put("children", new ArrayList<Map<String, Object>>());
            nodes.put(m.getId(), n);
        }
        List<Map<String, Object>> roots = new ArrayList<>();
        for (SysMenu m : menus) {
            Map<String, Object> n = nodes.get(m.getId());
            if (m.getParentId() != null && nodes.containsKey(m.getParentId())) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> ch = (List<Map<String, Object>>) nodes.get(m.getParentId()).get("children");
                ch.add(n);
            } else {
                roots.add(n);
            }
        }
        return roots;
    }

    @Transactional
    public void changePassword(Long userId, String oldPwd, String newPwd) {
        SysUser u = userMapper.selectById(userId);
        if (u == null) throw new BizException(404, "用户不存在");
        if (!encoder.matches(oldPwd, u.getPassword())) throw new BizException(400, "原密码不正确");
        if (newPwd == null || newPwd.length() < 6) throw new BizException(400, "新密码至少 6 位");
        SysUser upd = new SysUser();
        upd.setId(userId);
        upd.setPassword(encoder.encode(newPwd));
        userMapper.updateById(upd);
    }

    @Transactional
    public void updateProfile(Long userId, Map<String, Object> body) {
        SysUser upd = new SysUser();
        upd.setId(userId);
        if (body.get("realName") != null) upd.setRealName(String.valueOf(body.get("realName")));
        if (body.get("phone") != null) upd.setPhone(String.valueOf(body.get("phone")));
        if (body.get("avatar") != null) upd.setAvatar(String.valueOf(body.get("avatar")));
        userMapper.updateById(upd);
    }
}
