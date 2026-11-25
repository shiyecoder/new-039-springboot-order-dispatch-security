package com.daijia.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.daijia.common.BizException;
import com.daijia.common.Result;
import com.daijia.common.UserContext;
import com.daijia.config.OpLog;
import com.daijia.entity.SysMenu;
import com.daijia.entity.SysRoleMenu;
import com.daijia.mapper.SysMenuMapper;
import com.daijia.mapper.SysRoleMenuMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

/** 菜单管理：目录 / 菜单 / 按钮三类节点的维护 */
@RestController
@RequestMapping("/api/menu")
public class MenuController {

    @Autowired private SysMenuMapper menuMapper;
    @Autowired private SysRoleMenuMapper roleMenuMapper;

    @GetMapping("/list")
    public Result<List<SysMenu>> list() {
        UserContext.requireRole("admin");
        return Result.ok(menuMapper.selectList(new QueryWrapper<SysMenu>().orderByAsc("sort")));
    }

    @PostMapping
    @OpLog(module = "菜单管理", action = "新增菜单")
    public Result<Void> create(@RequestBody Map<String, Object> body) {
        UserContext.requireRole("admin");
        SysMenu m = new SysMenu();
        m.setParentId(body.get("parentId") == null ? 0L : Long.parseLong(String.valueOf(body.get("parentId"))));
        m.setName(body.get("name") == null ? "" : String.valueOf(body.get("name")));
        if (m.getName().isBlank()) throw new BizException(400, "菜单名称不能为空");
        m.setType(body.get("type") == null ? 2 : Integer.parseInt(String.valueOf(body.get("type"))));
        m.setPath(body.get("path") == null ? null : String.valueOf(body.get("path")));
        m.setPerm(body.get("perm") == null ? null : String.valueOf(body.get("perm")));
        m.setSort(body.get("sort") == null ? 1 : Integer.parseInt(String.valueOf(body.get("sort"))));
        m.setVisible(body.get("visible") == null ? 1 : Integer.parseInt(String.valueOf(body.get("visible"))));
        m.setCreateTime(LocalDateTime.now());
        menuMapper.insert(m);
        return Result.ok();
    }

    @PutMapping("/{id}")
    @OpLog(module = "菜单管理", action = "编辑菜单")
    public Result<Void> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        UserContext.requireRole("admin");
        SysMenu upd = new SysMenu();
        upd.setId(id);
        if (body.get("name") != null) upd.setName(String.valueOf(body.get("name")));
        if (body.get("path") != null) upd.setPath(String.valueOf(body.get("path")));
        if (body.get("perm") != null) upd.setPerm(String.valueOf(body.get("perm")));
        if (body.get("sort") != null) upd.setSort(Integer.parseInt(String.valueOf(body.get("sort"))));
        if (body.get("visible") != null) upd.setVisible(Integer.parseInt(String.valueOf(body.get("visible"))));
        if (body.get("type") != null) upd.setType(Integer.parseInt(String.valueOf(body.get("type"))));
        menuMapper.updateById(upd);
        return Result.ok();
    }

    /** 删除菜单：有子节点时拒绝，同时清理角色关联 */
    @DeleteMapping("/{id}")
    @Transactional
    @OpLog(module = "菜单管理", action = "删除菜单")
    public Result<Void> delete(@PathVariable Long id) {
        UserContext.requireRole("admin");
        Long child = menuMapper.selectCount(new QueryWrapper<SysMenu>().eq("parent_id", id));
        if (child != null && child > 0) throw new BizException(400, "存在子节点，请先删除子节点");
        roleMenuMapper.delete(new QueryWrapper<SysRoleMenu>().eq("menu_id", id));
        menuMapper.deleteById(id);
        return Result.ok();
    }
}
