package com.daijia.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.daijia.common.BizException;
import com.daijia.common.PageResult;
import com.daijia.common.Result;
import com.daijia.common.UserContext;
import com.daijia.config.OpLog;
import com.daijia.entity.SysNotice;
import com.daijia.mapper.SysNoticeMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 公告：管理端 CRUD，客户端/司机端按角色读取已发布公告 */
@RestController
@RequestMapping("/api/notice")
public class NoticeController {

    @Autowired private SysNoticeMapper noticeMapper;

    @GetMapping("/list")
    public Result<PageResult<SysNotice>> list(@RequestParam(defaultValue = "1") long page,
                                              @RequestParam(defaultValue = "10") long size,
                                              @RequestParam(required = false) String status,
                                              @RequestParam(required = false) String targetRole) {
        QueryWrapper<SysNotice> w = new QueryWrapper<>();
        String role = UserContext.role();
        if ("admin".equals(role) || "dispatcher".equals(role)) {
            if (status != null && !status.isBlank()) w.eq("publish_status", status);
            if (targetRole != null && !targetRole.isBlank()) w.eq("target_role", targetRole);
        } else {
            // 非管理端只看已发布且面向自己或全体的
            w.eq("publish_status", 1)
                    .and(q -> q.isNull("target_role").or().eq("target_role", "").or().eq("target_role", role));
        }
        w.orderByDesc("create_time");
        IPage<SysNotice> p = noticeMapper.selectPage(new Page<>(page, size > 100 ? 100 : size), w);
        return Result.ok(PageResult.of(p));
    }

    @GetMapping("/{id}")
    public Result<SysNotice> detail(@PathVariable Long id) {
        SysNotice n = noticeMapper.selectById(id);
        if (n == null) throw new BizException(404, "公告不存在");
        return Result.ok(n);
    }

    @PostMapping
    @OpLog(module = "公告管理", action = "新建公告")
    public Result<Void> create(@RequestBody Map<String, Object> body) {
        UserContext.requireRole("admin");
        SysNotice n = new SysNotice();
        n.setTitle(req(body, "title"));
        n.setContent(req(body, "content"));
        n.setTargetRole(body.get("targetRole") == null ? null : String.valueOf(body.get("targetRole")));
        boolean publish = body.get("publish") != null && Boolean.parseBoolean(String.valueOf(body.get("publish")));
        n.setPublishStatus(publish ? 1 : 0);
        n.setPublishAt(publish ? LocalDateTime.now() : null);
        n.setCreateBy(UserContext.id());
        n.setCreateTime(LocalDateTime.now());
        noticeMapper.insert(n);
        return Result.ok();
    }

    @PutMapping("/{id}")
    @OpLog(module = "公告管理", action = "编辑公告")
    public Result<Void> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        UserContext.requireRole("admin");
        SysNotice n = noticeMapper.selectById(id);
        if (n == null) throw new BizException(404, "公告不存在");
        SysNotice upd = new SysNotice();
        upd.setId(id);
        if (body.get("title") != null) upd.setTitle(req(body, "title"));
        if (body.get("content") != null) upd.setContent(req(body, "content"));
        if (body.get("targetRole") != null) upd.setTargetRole(String.valueOf(body.get("targetRole")));
        if (body.get("publishStatus") != null) {
            int st = Integer.parseInt(String.valueOf(body.get("publishStatus")));
            upd.setPublishStatus(st);
            if (st == 1) upd.setPublishAt(LocalDateTime.now());
        }
        noticeMapper.updateById(upd);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @OpLog(module = "公告管理", action = "删除公告")
    public Result<Void> delete(@PathVariable Long id) {
        UserContext.requireRole("admin");
        noticeMapper.deleteById(id);
        return Result.ok();
    }

    private static String req(Map<String, Object> b, String k) {
        String v = b.get(k) == null ? "" : String.valueOf(b.get(k)).trim();
        if (v.isEmpty()) throw new BizException(400, "标题与正文不能为空");
        return v;
    }
}
