package com.shopeasy.security;

import com.shopeasy.common.BizException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 从 SecurityContext 中读取当前登录用户。
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static LoginUser get() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof LoginUser user)) {
            throw new BizException("未登录或登录已过期");
        }
        return user;
    }

    public static boolean isAdmin() {
        return get().isAdmin();
    }

    /**
     * 非管理员返回其所属门店，管理员返回 null。
     */
    public static Long storeId() {
        return get().storeId();
    }
}
