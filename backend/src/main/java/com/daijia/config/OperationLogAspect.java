package com.daijia.config;

import com.daijia.common.UserContext;
import com.daijia.entity.SysOperationLog;
import com.daijia.mapper.SysOperationLogMapper;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;

/**
 * 操作日志切面：拦截标注 @OpLog 的方法，记录操作人、模块、动作、URI、耗时、IP。
 * 入参只记录参数个数与类型名，避免把密码、身份证类明文写入日志。
 */
@Aspect
@Component
public class OperationLogAspect {

    private static final Logger log = LoggerFactory.getLogger(OperationLogAspect.class);

    @Autowired
    private SysOperationLogMapper logMapper;

    @Around("@annotation(opLog)")
    public Object around(ProceedingJoinPoint pjp, OpLog opLog) throws Throwable {
        long start = System.currentTimeMillis();
        try {
            return pjp.proceed();
        } finally {
            try {
                save(pjp, opLog, (int) (System.currentTimeMillis() - start));
            } catch (Exception e) {
                // 日志失败不影响主流程
                log.warn("操作日志写入失败: {}", e.getMessage());
            }
        }
    }

    private void save(ProceedingJoinPoint pjp, OpLog opLog, int cost) {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) return;
        HttpServletRequest req = attrs.getRequest();

        SysOperationLog entity = new SysOperationLog();
        entity.setOperatorId(UserContext.id());
        entity.setModule(opLog.module());
        entity.setAction(opLog.action());
        entity.setRequestUri(req.getRequestURI());
        entity.setRequestMethod(req.getMethod());
        entity.setParams(describeArgs(pjp.getArgs()));
        entity.setIp(clientIp(req));
        entity.setCostMs(cost);
        entity.setCreateTime(LocalDateTime.now());
        logMapper.insert(entity);
    }

    /** 入参描述：只留个数与类型，敏感字段（密码/身份证）不入库 */
    private String describeArgs(Object[] args) {
        StringBuilder sb = new StringBuilder("共 ").append(args.length).append(" 项");
        for (Object a : args) {
            if (a == null) continue;
            String n = a.getClass().getSimpleName();
            if (n.contains("Map") || n.contains("Request")) {
                sb.append("；").append(n);
            }
        }
        return sb.toString();
    }

    private String clientIp(HttpServletRequest req) {
        String ip = req.getHeader("X-Forwarded-For");
        if (ip != null && !ip.isEmpty()) return ip.split(",")[0].trim();
        return req.getRemoteAddr();
    }
}
