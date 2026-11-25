package com.daijia.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 行程轨迹点：偏航与异常停留检测依据（abnormal：0 正常 1 偏航 2 异常停留） */
@Data
@TableName("trip_track")
public class TripTrack {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private BigDecimal lng;
    private BigDecimal lat;
    private LocalDateTime recordTime;
    private Integer abnormal;
    private String remark;
}
