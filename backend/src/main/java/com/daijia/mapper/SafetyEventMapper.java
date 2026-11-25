package com.daijia.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.daijia.entity.SafetyEvent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Map;

/** 安全事件数据访问：列表需带订单号与司机姓名 */
@Mapper
public interface SafetyEventMapper extends BaseMapper<SafetyEvent> {

    IPage<Map<String, Object>> selectEventPage(IPage<Map<String, Object>> page, @Param("q") Map<String, Object> q);

    Map<String, Object> selectEventDetail(@Param("id") Long id);
}
