package com.daijia;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** 代驾订单调度与司机安全管理系统 · 启动类 */
@SpringBootApplication
@MapperScan("com.daijia.mapper")
public class DaijiaApplication {
    public static void main(String[] args) {
        SpringApplication.run(DaijiaApplication.class, args);
    }
}
