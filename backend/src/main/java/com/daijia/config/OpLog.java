package com.daijia.config;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** 操作日志注解：标注在 Controller 写方法上，由 AOP 统一入库 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface OpLog {
    /** 模块名 */
    String module();

    /** 操作描述 */
    String action();
}
