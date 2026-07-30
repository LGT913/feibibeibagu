package com.feibi.java.security;

import com.feibi.java.exception.BusinessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 安全上下文工具：获取当前登录管理员ID
 */
public final class SecurityUtils {

    private SecurityUtils() {}

    /**
     * 获取当前登录管理员ID，未登录抛业务异常
     */
    public static Long getCurrentAdminId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new BusinessException(401, "未登录");
        }
        Object principal = auth.getPrincipal();
        if (principal instanceof SecurityUser securityUser) {
            return securityUser.getAdminId();
        }
        throw new BusinessException(401, "非管理员身份");
    }

    /**
     * 判断当前是否已登录管理员
     */
    public static boolean isAdminLoggedIn() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.isAuthenticated()
                && auth.getPrincipal() instanceof SecurityUser;
    }
}
