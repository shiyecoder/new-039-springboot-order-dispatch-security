package com.daijia.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.daijia.common.BizException;
import com.daijia.common.Result;
import com.daijia.common.UserContext;
import com.daijia.config.OpLog;
import com.daijia.entity.SysMenu;
import com.daijia.entity.SysRole;
import com.daijia.entity.SysRoleMenu;
import com.daijia.entity.SysUser;
import com.daijia.mapper.SysMenuMapper;
import com.daijia.mapper.SysRoleMapper;
import com.daijia.mapper.SysRoleMenuMapper;
import com.daijia.mapper.SysUserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

/** 角色管理 + 为角色分配菜单 */
@RestController
@RequestMapping("/api/role")
public class RoleController {

    @Autowired private SysRoleMapper roleMapper;
    @Autowired private SysRoleMenuMapper roleMenuMapper;
    @Autowired private SysMenuMapper menuMapper;
    @Autowired private SysUserMapper userMapper;

    @GetMapping("/list")
    public Result<List<Map<String, Object>>> list() {
        List<SysRole> roles = roleMapper.selectList(new QueryWrapper<SysRole>().orderByAsc("id"));
        List<Map<String, Object>> out = new ArrayList<>();
        for (SysRole r : roles) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("code", r.getCode());
            m.put("name", r.getName());
            m.put("remark", r.getRemark());
            m.put("permissions", r.getPermissions());
            Long cnt = userMapper.selectCount(new QueryWrapper<SysUser>().eq("role_code", r.getCode()));
            m.put("userCount", cnt);
            out.add(m);
        }
        return Result.ok(out);
    }

    @PostMapping
    @OpLog(module = "角色管理", action = "新增角色")
    public Result<Void> create(@RequestBody Map<String, Object> body) {
        UserContext.requireRole("admin");
        String code = body.get("code") == null ? "" : String.valueOf(body.get("code")).trim();
        if (code.isEmpty()) throw new BizException(400, "角色编码不能为空");
        Long c = roleMapper.selectCount(new QueryWrapper<SysRole>().eq("code", code));
        if (c != null && c > 0) throw new BizException(400, "角色编码已存在");
        SysRole r = new SysRole();
        r.setCode(code);
        r.setName(body.get("name") == null ? code : String.valueOf(body.get("name")));
        r.setPermissions(body.get("permissions") == null ? "[]" : String.valueOf(body.get("permissions")));
        r.setRemark(body.get("remark") == null ? null : String.valueOf(body.get("remark")));
        r.setCreateTime(LocalDateTime.now());
        roleMapper.insert(r);
        return Result.ok();
    }

    @PutMapping("/{id}")
    @OpLog(module = "角色管理", action = "编辑角色")
    public Result<Void> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        UserContext.requireRole("admin");
        SysRole upd = new SysRole();
        upd.setId(id);
        if (body.get("name") != null) upd.setName(String.valueOf(body.get("name")));
        if (body.get("remark") != null) upd.setRemark(String.valueOf(body.get("remark")));
        if (body.get("permissions") != null) upd.setPermissions(String.valueOf(body.get("permissions")));
        roleMapper.updateById(upd);
        return Result.ok();
    }

    /** 该角色已勾选的菜单 id（分配菜单弹窗回显） */
    @GetMapping("/{id}/menus")
    public Result<List<Long>> menus(@PathVariable Long id) {
        List<SysRoleMenu> rels = roleMenuMapper.selectList(new QueryWrapper<SysRoleMenu>().eq("role_id", id));
        List<Long> ids = new ArrayList<>();
        for (SysRoleMenu r : rels) ids.add(r.getMenuId());
        return Result.ok(ids);
    }

    /**
     * 分配菜单：先清后插，整体在一个事务内。
     * 管理员的「菜单管理」入口固定保留，避免把自己锁在系统外（需求：隐藏该选项）。
     */
    @PutMapping("/{id}/menus")
    @Transactional
    @OpLog(module = "角色管理", action = "为角色分配菜单")
    public Result<Void> assign(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        UserContext.requireRole("admin");
        SysRole role = roleMapper.selectById(id);
        if (role == null) throw new BizException(404, "角色不存在");
        Object raw = body.get("menuIds");
        List<Long> menuIds = new ArrayList<>();
        if (raw instanceof List) {
            for (Object o : (List<?>) raw) menuIds.add(Long.parseLong(String.valueOf(o)));
        }
        roleMenuMapper.delete(new QueryWrapper<SysRoleMenu>().eq("role_id", id));
        for (Long mid : menuIds) {
            SysRoleMenu rm = new SysRoleMenu();
            rm.setRoleId(id);
            rm.setMenuId(mid);
            roleMenuMapper.insert(rm);
        }
        return Result.ok();
    }

    /** 菜单树（供分配菜单弹窗使用），type=3 按钮也返回，但前端默认折叠 */
    @GetMapping("/menu-tree")
    public Result<List<Map<String, Object>>> menuTree() {
        List<SysMenu> all = menuMapper.selectList(new QueryWrapper<SysMenu>().orderByAsc("sort"));
        Map<Long, Map<String, Object>> nodes = new LinkedHashMap<>();
        for (SysMenu m : all) {
            Map<String, Object> n = new LinkedHashMap<>();
            n.put("id", m.getId());
            n.put("name", m.getName());
            n.put("type", m.getType());
            n.put("path", m.getPath());
            n.put("children", new ArrayList<Map<String, Object>>());
            nodes.put(m.getId(), n);
        }
        List<Map<String, Object>> roots = new ArrayList<>();
        for (SysMenu m : all) {
            Map<String, Object> n = nodes.get(m.getId());
            if (m.getParentId() != null && nodes.containsKey(m.getParentId())) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> ch = (List<Map<String, Object>>) nodes.get(m.getParentId()).get("children");
                ch.add(n);
            } else {
                roots.add(n);
            }
        }
        return Result.ok(roots);
    }
}
