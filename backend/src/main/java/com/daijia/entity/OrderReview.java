package com.daijia.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 订单评价：行程结束后由客户提交，管理员可回复差评 */
@Data
@TableName("order_review")
public class OrderReview {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private Long customerId;
    private Long driverId;
    /** 1-5 星 */
    private Integer rating;
    private String content;
    /** 平台回复 */
    private String reply;
    private LocalDateTime replyTime;
    private LocalDateTime createTime;
}
