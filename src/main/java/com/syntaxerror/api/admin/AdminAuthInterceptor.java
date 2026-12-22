package com.syntaxerror.api.admin;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

/** /api/admin/** 요청에 유효한 로그인 토큰이 있는지 검사한다. */
public class AdminAuthInterceptor implements HandlerInterceptor {

    private static final String PREFIX = "Bearer ";

    private final JwtService jwtService;

    public AdminAuthInterceptor(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equals(request.getMethod())) {
            return true;
        }
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith(PREFIX)) {
            throw new UnauthorizedException("로그인이 필요해요.");
        }
        try {
            jwtService.verify(header.substring(PREFIX.length()));
        } catch (RuntimeException e) {
            throw new UnauthorizedException("로그인이 만료되었거나 올바르지 않아요.");
        }
        return true;
    }
}
