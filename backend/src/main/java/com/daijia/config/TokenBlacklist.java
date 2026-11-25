package com.daijia.config;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 令牌黑名单。
 * 需求文档要求「Redis 做登录态与黑名单」，本机未部署 Redis 服务，
 * 这里用进程内 ConcurrentHashMap 实现同等语义（退出登录即失效），
 * 接口形态与 Redis 版一致，后续接 Redis 只需替换本类实现。
 */
@Component
public class TokenBlacklist {

    private final Map<String, Long> store = new ConcurrentHashMap<>();

    public void add(String token, long expireSeconds) {
        long until = System.currentTimeMillis() + expireSeconds * 1000;
        store.put(token, until);
        // 顺手清理过期项，避免长期运行内存增长
        if (store.size() > 5000) {
            long now = System.currentTimeMillis();
            store.entrySet().removeIf(e -> e.getValue() < now);
        }
    }

    public boolean contains(String token) {
        Long until = store.get(token);
        if (until == null) return false;
        if (until < System.currentTimeMillis()) {
            store.remove(token);
            return false;
        }
        return true;
    }
}
