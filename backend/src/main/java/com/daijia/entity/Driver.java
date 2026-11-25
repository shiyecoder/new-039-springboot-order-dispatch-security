package com.daijia.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 代驾司机：资质、背景与在线状态 */
@Data
@TableName("driver")
public class Driver {
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 关联登录账号 sys_user.id */
    private Long userId;
    private String name;
    private String phone;
    private String licenseNo;
    /** 驾驶证有效期，用于年审到期前 30 天提醒 */
    private LocalDate licenseExpire;
    /** 0 未审 1 通过 2 驳回 */
    private Integer backgroundCheck;
    /** 培训是否通过 */
    private Integer trainingPassed;
    /** 是否在线听单 */
    private Integer online;
    private BigDecimal rating;
    /** 司机当前经度、纬度：就近派单依据 */
    private BigDecimal lng;
    private BigDecimal lat;
    private String avatar;
    private Integer totalOrders;
    /** 1 正常 0 停用 */
    private Integer status;
    private String auditRemark;
    private LocalDateTime auditTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;
}
