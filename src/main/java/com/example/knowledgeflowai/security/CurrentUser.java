package com.example.knowledgeflowai.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class CurrentUser {

    private CurrentUser() {
    }

    /**
     * 获取当前登录用户的数据库 ID
     */
    public static Long getId() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof Long userId)) {

            throw new IllegalStateException("当前用户未登录或身份信息无效");
        }

        return userId;
    }
}