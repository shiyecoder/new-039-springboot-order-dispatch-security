package com.daijia.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 司机培训与考试记录（安全与服务规范） */
@Data
@TableName("driver_training")
public class DriverTraining {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long driverId;
    private String course;
    private Integer score;
    /** 1 通过 0 未通过 */
    private Integer passed;
    private LocalDateTime trainDate;
    private String remark;
    private LocalDateTime createTime;
}
