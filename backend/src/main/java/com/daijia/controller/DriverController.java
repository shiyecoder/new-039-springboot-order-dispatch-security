package com.daijia.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.daijia.common.BizException;
import com.daijia.common.PageResult;
import com.daijia.common.Result;
import com.daijia.common.UserContext;
import com.daijia.config.OpLog;
import com.daijia.entity.Driver;
import com.daijia.entity.DriverTraining;
import com.daijia.entity.SysUser;
import com.daijia.mapper.DriverMapper;
import com.daijia.mapper.DriverTrainingMapper;
import com.daijia.mapper.SysUserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/** 司机档案、背景审核、培训与年审 */
@RestController
@RequestMapping("/api/driver")
public class DriverController {

    @Autowired private DriverMapper driverMapper;
    @Autowired private DriverTrainingMapper trainingMapper;
    @Autowired private SysUserMapper userMapper;
    @Autowired private PasswordEncoder encoder;

    /** 司机分页：姓名/手机/驾驶证号模糊查，审核状态与在线状态筛选 */
    @GetMapping("/page")
    public Result<PageResult<Driver>> page(@RequestParam(defaultValue = "1") long page,
                                           @RequestParam(defaultValue = "10") long size,
                                           @RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) String backgroundCheck,
                                           @RequestParam(required = false) String online) {
        QueryWrapper<Driver> w = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            w.and(q -> q.like("name", keyword).or().like("phone", keyword).or().like("license_no", keyword));
        }
        if (backgroundCheck != null && !backgroundCheck.isBlank()) w.eq("background_check", backgroundCheck);
        if (online != null && !online.isBlank()) w.eq("online", online);
        w.orderByDesc("create_time");
        IPage<Driver> p = driverMapper.selectPage(new Page<>(page, size > 100 ? 100 : size), w);
        return Result.ok(PageResult.of(p));
    }

    /** 可派单司机（在线 + 审核通过 + 培训通过），供调度下拉 */
    @GetMapping("/options")
    public Result<List<Driver>> options() {
        List<Driver> list = driverMapper.selectList(new QueryWrapper<Driver>()
                .eq("background_check", 1).eq("training_passed", 1).eq("status", 1)
                .orderByDesc("rating"));
        return Result.ok(list);
    }

    /** 30 天内年审到期的司机（需求 3.3 年审提醒） */
    @GetMapping("/expiring")
    public Result<List<Driver>> expiring() {
        LocalDate today = LocalDate.now();
        List<Driver> list = driverMapper.selectList(new QueryWrapper<Driver>()
                .isNotNull("license_expire")
                .between("license_expire", today, today.plusDays(30))
                .orderByAsc("license_expire"));
        return Result.ok(list);
    }

    /** 当前登录司机自己的档案（含培训记录） */
    @GetMapping("/me")
    public Result<Map<String, Object>> me() {
        UserContext.requireRole("driver");
        Driver d = driverMapper.selectById(UserContext.driverId());
        if (d == null) throw new BizException(404, "司机档案不存在");
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("driver", d);
        m.put("trainings", trainingMapper.selectList(new QueryWrapper<DriverTraining>()
                .eq("driver_id", d.getId()).orderByDesc("train_date")));
        Long days = d.getLicenseExpire() == null ? null : java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), d.getLicenseExpire());
        m.put("licenseDaysLeft", days);
        return Result.ok(m);
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        Driver d = driverMapper.selectById(id);
        if (d == null) throw new BizException(404, "司机不存在");
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("driver", d);
        m.put("trainings", trainingMapper.selectList(new QueryWrapper<DriverTraining>()
                .eq("driver_id", id).orderByDesc("train_date")));
        return Result.ok(m);
    }

    /** 背景审核：通过/驳回，驳回必须填原因 */
    @PutMapping("/{id}/audit")
    @OpLog(module = "司机审核", action = "审核司机背景")
    public Result<Void> audit(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        UserContext.requireRole("admin");
        Driver d = driverMapper.selectById(id);
        if (d == null) throw new BizException(404, "司机不存在");
        boolean pass = body.get("pass") != null && Boolean.parseBoolean(String.valueOf(body.get("pass")));
        String reason = body.get("reason") == null ? "" : String.valueOf(body.get("reason"));
        if (!pass && reason.isBlank()) throw new BizException(400, "驳回必须填写原因");

        Driver upd = new Driver();
        upd.setId(id);
        upd.setBackgroundCheck(pass ? 1 : 2);
        upd.setAuditRemark(reason);
        upd.setAuditTime(LocalDateTime.now());
        if (!pass) upd.setOnline(0);
        driverMapper.updateById(upd);
        return Result.ok();
    }

    /** 司机上下线（听单开关） */
    @PutMapping("/{id}/online")
    @OpLog(module = "司机", action = "切换听单状态")
    public Result<Void> online(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Driver d = driverMapper.selectById(id);
        if (d == null) throw new BizException(404, "司机不存在");
        boolean on = body.get("online") != null && Boolean.parseBoolean(String.valueOf(body.get("online")));
        if (on && (d.getBackgroundCheck() == null || d.getBackgroundCheck() != 1)) {
            throw new BizException(403, "背景审核未通过，不能开启听单");
        }
        Driver upd = new Driver();
        upd.setId(id);
        upd.setOnline(on ? 1 : 0);
        driverMapper.updateById(upd);
        return Result.ok();
    }

    /** 新增司机：同时创建登录账号（默认密码 123456） */
    @PostMapping
    @OpLog(module = "司机档案", action = "新增司机")
    public Result<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        UserContext.requireRole("admin");
        String name = str(body.get("name"));
        String phone = str(body.get("phone"));
        String licenseNo = str(body.get("licenseNo"));
        if (name.isEmpty() || phone.isEmpty() || licenseNo.isEmpty()) throw new BizException(400, "姓名、手机号、驾驶证号必填");
        Long exist = driverMapper.selectCount(new QueryWrapper<Driver>().eq("phone", phone));
        if (exist != null && exist > 0) throw new BizException(400, "该手机号已存在司机档案");

        Driver d = new Driver();
        d.setName(name);
        d.setPhone(phone);
        d.setLicenseNo(licenseNo);
        d.setLicenseExpire(body.get("licenseExpire") == null ? LocalDate.now().plusYears(3)
                : LocalDate.parse(String.valueOf(body.get("licenseExpire"))));
        d.setBackgroundCheck(0);
        d.setTrainingPassed(0);
        d.setOnline(0);
        d.setRating(new BigDecimal("5.00"));
        d.setLng(new BigDecimal("120.155070"));
        d.setLat(new BigDecimal("30.274085"));
        d.setAvatar("/uploads/seed/driver/" + String.format("%02d", (new Random().nextInt(6)) + 1) + ".jpg");
        d.setTotalOrders(0);
        d.setStatus(1);
        d.setCreateTime(LocalDateTime.now());
        d.setUpdateTime(LocalDateTime.now());
        driverMapper.insert(d);

        // 同步建账号，账号名 driver + 手机号后四位
        String username = "driver" + phone.substring(Math.max(0, phone.length() - 4));
        SysUser u = new SysUser();
        u.setUsername(username);
        u.setPassword(encoder.encode("123456"));
        u.setRealName(name);
        u.setPhone(phone);
        u.setAvatar(d.getAvatar());
        u.setRoleCode("driver");
        u.setStatus(1);
        u.setCreateTime(LocalDateTime.now());
        u.setUpdateTime(LocalDateTime.now());
        userMapper.insert(u);

        Driver upd = new Driver();
        upd.setId(d.getId());
        upd.setUserId(u.getId());
        driverMapper.updateById(upd);

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", d.getId());
        r.put("username", username);
        return Result.ok(r);
    }

    /** 编辑司机基础资料 */
    @PutMapping("/{id}")
    @OpLog(module = "司机档案", action = "编辑司机资料")
    public Result<Void> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        UserContext.requireRole("admin", "driver");
        Driver upd = new Driver();
        upd.setId(id);
        if (body.get("name") != null) upd.setName(str(body.get("name")));
        if (body.get("phone") != null) upd.setPhone(str(body.get("phone")));
        if (body.get("licenseNo") != null) upd.setLicenseNo(str(body.get("licenseNo")));
        if (body.get("licenseExpire") != null && !str(body.get("licenseExpire")).isEmpty()) {
            upd.setLicenseExpire(LocalDate.parse(str(body.get("licenseExpire"))));
        }
        if (body.get("avatar") != null) upd.setAvatar(str(body.get("avatar")));
        if (body.get("status") != null) upd.setStatus(Integer.parseInt(str(body.get("status"))));
        driverMapper.updateById(upd);
        return Result.ok();
    }

    private static String str(Object o) { return o == null ? "" : String.valueOf(o).trim(); }
}
