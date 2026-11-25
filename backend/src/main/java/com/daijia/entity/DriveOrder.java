package com.daijia.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 代驾订单。
 * 状态机：0 待接单 → 1 已接单 → 2 行程中 → 3 已完成；0/1 可取消为 4。
 */
@Data
@TableName("drive_order")
public class DriveOrder {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private Long customerId;
    private Long driverId;
    private String startAddress;
    private String endAddress;
    private String carType;
    /** 车型配图（本地图片，列表展示用） */
    private String carImage;
    /** 里程 km */
    private BigDecimal distance;
    /** 行程时长（分钟） */
    private Integer duration;
    /** 费用 */
    private BigDecimal amount;
    /** 上车身份码，4 位数字，开始行程前必须核对 */
    private String verifyCode;
    /** 起点、终点坐标：用于就近派单与偏航判断 */
    private BigDecimal startLng;
    private BigDecimal startLat;
    private BigDecimal endLng;
    private BigDecimal endLat;
    private Integer status;
    /** 1 系统自动派单 2 调度手动派单 */
    private Integer dispatchType;
    private String dispatchNote;
    private LocalDateTime startTime;
    private LocalDateTime finishTime;
    private String cancelReason;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;
}
