package com.daijia.common;

import java.io.Serializable;

/** 登录态（由 JWT 解析得到） */
public class LoginUser implements Serializable {
    private Long id;
    private String username;
    private String realName;
    private String roleCode;
    private Long driverId;

    public LoginUser() {}

    public LoginUser(Long id, String username, String realName, String roleCode, Long driverId) {
        this.id = id;
        this.username = username;
        this.realName = realName;
        this.roleCode = roleCode;
        this.driverId = driverId;
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getRealName() { return realName; }
    public String getRoleCode() { return roleCode; }
    public Long getDriverId() { return driverId; }
}
