package com.harmony.medsched.config;

import com.harmony.medsched.entity.Role;
import com.harmony.medsched.exception.BusinessException;
import com.harmony.medsched.service.AuthPrincipal;
import com.harmony.medsched.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String AUTH_USER = "AUTH_USER";

    private final AuthService authService;

    public AuthInterceptor(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String path = request.getRequestURI();
        // Only protect API endpoints. Static pages/files are publicly accessible.
        if (!path.startsWith("/api")) {
            return true;
        }
        if (path.startsWith("/api/auth") || path.startsWith("/h2-console")) {
            return true;
        }

        AuthPrincipal principal = authService.requireValidToken(request.getHeader("Authorization"));
        Role requiredRole = requiredRole(path);
        if (requiredRole != null && principal.role() != requiredRole) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "无权限访问该接口");
        }

        request.setAttribute(AUTH_USER, principal);
        return true;
    }

    private Role requiredRole(String path) {
        if (path.startsWith("/api/patient")) {
            return Role.PATIENT;
        }
        if (path.startsWith("/api/doctor")) {
            return Role.DOCTOR;
        }
        if (path.startsWith("/api/admin")) {
            return Role.ADMIN;
        }
        return null;
    }
}
