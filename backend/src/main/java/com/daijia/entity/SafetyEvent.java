package com.daijia.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 安全事件：1 偏航 2 异常停留 3 纠纷 4 事故；status 0 待处理 1 已处理 */
@Data
@TableName("safety_event")
public class SafetyEvent {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String eventNo;
    private Long orderId;
    private Integer type;
    private String description;
    private Long handlerId;
    private String result;
    private Integer status;
    private LocalDateTime handleTime;
    private LocalDateTime createTime;
}
