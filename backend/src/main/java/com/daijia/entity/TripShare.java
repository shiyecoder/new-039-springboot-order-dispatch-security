package com.daijia.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 行程分享：紧急联系人凭令牌查看实时信息，有效期至行程结束后 2 小时 */
@Data
@TableName("trip_share")
public class TripShare {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private String contactName;
    private String contactPhone;
    private String shareToken;
    private String lastLocation;
    private LocalDateTime expireTime;
    private LocalDateTime updateTime;
    private LocalDateTime createTime;
}
