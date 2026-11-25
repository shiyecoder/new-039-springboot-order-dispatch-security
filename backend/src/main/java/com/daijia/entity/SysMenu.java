package com.daijia.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 菜单表：1 目录 2 菜单 3 按钮 */
@Data
@TableName("sys_menu")
public class SysMenu {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long parentId;
    private String name;
    private Integer type;
    private String path;
    private String perm;
    private Integer sort;
    /** 1 显示 0 隐藏 */
    private Integer visible;
    private LocalDateTime createTime;
}
