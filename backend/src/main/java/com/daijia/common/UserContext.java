package com.daijia.common;

/** 当前请求的登录用户上下文（ThreadLocal） */
public class UserContext {
    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    public static void set(LoginUser u) { HOLDER.set(u); }
    public static LoginUser get() { return HOLDER.get(); }
    public static Long id() { LoginUser u = HOLDER.get(); return u == null ? null : u.getId(); }
    public static String role() { LoginUser u = HOLDER.get(); return u == null ? null : u.getRoleCode(); }
    public static Long driverId() { LoginUser u = HOLDER.get(); return u == null ? null : u.getDriverId(); }
    public static void clear() { HOLDER.remove(); }

    /** 角色校验，不匹配抛 403 */
    public static void requireRole(String... roles) {
        String r = role();
        for (String x : roles) {
            if (x.equals(r)) return;
        }
        throw new BizException(403, "无权访问该资源");
    }

    public static boolean isAdmin() { return "admin".equals(role()); }
}
