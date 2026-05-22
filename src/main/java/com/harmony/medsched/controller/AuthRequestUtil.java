package com.harmony.medsched.controller;

import com.harmony.medsched.config.AuthInterceptor;
import com.harmony.medsched.service.AuthPrincipal;
import jakarta.servlet.http.HttpServletRequest;

public final class AuthRequestUtil {

    private AuthRequestUtil() {
    }

    public static AuthPrincipal principal(HttpServletRequest request) {
        return (AuthPrincipal) request.getAttribute(AuthInterceptor.AUTH_USER);
    }
}
