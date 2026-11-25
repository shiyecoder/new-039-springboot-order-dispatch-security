package com.daijia.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.daijia.entity.DriveOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Map;

/** 订单数据访问：列表/详情需要跨表取名，写 XML；单表操作走 BaseMapper */
@Mapper
public interface DriveOrderMapper extends BaseMapper<DriveOrder> {

    /** 订单分页（联客户、司机、事件数） */
    IPage<Map<String, Object>> selectOrderPage(IPage<Map<String, Object>> page, @Param("q") Map<String, Object> q);

    /** 订单详情（含客户手机号、司机信息、分享信息） */
    Map<String, Object> selectOrderDetail(@Param("id") Long id);
}
