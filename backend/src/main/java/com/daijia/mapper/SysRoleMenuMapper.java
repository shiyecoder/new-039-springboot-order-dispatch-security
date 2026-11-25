package com.daijia.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.daijia.entity.SysRoleMenu;
import org.apache.ibatis.annotations.Mapper;

/** SysRoleMenu 数据访问：单表 CRUD 由 MyBatis-Plus 提供，复杂查询写 XML */
@Mapper
public interface SysRoleMenuMapper extends BaseMapper<SysRoleMenu> {
}
