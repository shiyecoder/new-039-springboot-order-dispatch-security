package com.daijia.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.daijia.entity.DriverTraining;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/** 培训记录：按课程汇总参考人数与通过率 */
@Mapper
public interface DriverTrainingMapper extends BaseMapper<DriverTraining> {

    @Select("SELECT course AS course, COUNT(1) AS total, " +
            "SUM(CASE WHEN passed = 1 THEN 1 ELSE 0 END) AS passedCount, " +
            "ROUND(SUM(CASE WHEN passed = 1 THEN 1 ELSE 0 END) * 100 / COUNT(1), 1) AS passRate, " +
            "ROUND(AVG(score), 1) AS avgScore " +
            "FROM driver_training GROUP BY course ORDER BY total DESC")
    List<Map<String, Object>> selectByCourse();
}
