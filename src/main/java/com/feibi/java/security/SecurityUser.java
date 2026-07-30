package com.feibi.java.security;

import com.feibi.java.entity.AdminUser;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.Collection;
import java.util.Collections;

/**
 * 自定义安全用户，扩展 Spring Security 的 User，携带管理员ID
 */
public class SecurityUser extends User {

    private final Long adminId;
    private final String realName;

    public SecurityUser(AdminUser admin) {
        super(admin.getUsername(),
              admin.getPassword(),
              admin.getStatus() != null && admin.getStatus() == 1,
              true, true, true,
              buildAuthorities());
        this.adminId = admin.getId();
        this.realName = admin.getRealName();
    }

    private static Collection<? extends GrantedAuthority> buildAuthorities() {
        return Collections.singletonList(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    public Long getAdminId() {
        return adminId;
    }

    public String getRealName() {
        return realName;
    }
}
