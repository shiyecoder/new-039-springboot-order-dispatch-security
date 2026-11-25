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
import com.daijia.mapper.DriverMapper;
import com.daijia.mapper.DriverTrainingMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 培训考核：课程记录、成绩录入、通过率统计 */
@RestController
@RequestMapping("/api/training")
public class TrainingController {

    @Autowired private DriverTrainingMapper trainingMapper;
    @Autowired private DriverMapper driverMapper;

    @GetMapping("/page")
    public Result<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long page,
                                                       @RequestParam(defaultValue = "10") long size,
                                                       @RequestParam(required = false) String keyword,
                                                       @RequestParam(required = false) String passed) {
        QueryWrapper<DriverTraining> w = new QueryWrapper<>();
        if (passed != null && !passed.isBlank()) w.eq("passed", passed);
        if (keyword != null && !keyword.isBlank()) w.like("course", keyword);
        w.orderByDesc("train_date");
        IPage<DriverTraining> p = trainingMapper.selectPage(new Page<>(page, size > 100 ? 100 : size), w);

        List<Map<String, Object>> rows = new java.util.ArrayList<>();
        for (DriverTraining t : p.getRecords()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.getId());
            m.put("driverId", t.getDriverId());
            Driver d = driverMapper.selectById(t.getDriverId());
            m.put("driverName", d == null ? "—" : d.getName());
            m.put("course", t.getCourse());
            m.put("score", t.getScore());
            m.put("passed", t.getPassed());
            m.put("trainDate", t.getTrainDate());
            m.put("remark", t.getRemark());
            rows.add(m);
        }
        return Result.ok(PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize()));
    }

    /** 课程汇总：按课程统计参考人数与通过率 */
    @GetMapping("/summary")
    public Result<List<Map<String, Object>>> summary() {
        return Result.ok(trainingMapper.selectByCourse());
    }

    /** 录入考试成绩：通过则回写司机 training_passed = 1 */
    @PostMapping
    @OpLog(module = "培训考核", action = "录入考试成绩")
    public Result<Void> create(@RequestBody Map<String, Object> body) {
        UserContext.requireRole("admin");
        Long driverId = Long.parseLong(String.valueOf(body.get("driverId")));
        Driver d = driverMapper.selectById(driverId);
        if (d == null) throw new BizException(404, "司机不存在");
        int score = body.get("score") == null ? 0 : Integer.parseInt(String.valueOf(body.get("score")));
        DriverTraining t = new DriverTraining();
        t.setDriverId(driverId);
        t.setCourse(body.get("course") == null ? "安全驾驶与服务规范" : String.valueOf(body.get("course")));
        t.setScore(score);
        t.setPassed(score >= 60 ? 1 : 0);
        t.setTrainDate(LocalDateTime.now());
        t.setRemark(body.get("remark") == null ? null : String.valueOf(body.get("remark")));
        t.setCreateTime(LocalDateTime.now());
        trainingMapper.insert(t);

        if (score >= 60) {
            Driver upd = new Driver();
            upd.setId(driverId);
            upd.setTrainingPassed(1);
            driverMapper.updateById(upd);
        }
        return Result.ok();
    }
}
