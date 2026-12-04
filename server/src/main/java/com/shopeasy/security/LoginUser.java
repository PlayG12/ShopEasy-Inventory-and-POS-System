package com.shopeasy.security;

/**
 * 当前登录用户，作为 Spring Security 的 principal。
 */
public record LoginUser(
        Long id,
        String name,
        String username,
        String roleCode,
        String roleName,
        String roleCategory,
        Long storeId
) {

    public boolean isAdmin() {
        return "ADMIN".equals(roleCategory);
    }
}
