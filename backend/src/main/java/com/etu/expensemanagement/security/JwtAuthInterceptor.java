package com.etu.expensemanagement.security;

import com.etu.expensemanagement.exception.UnauthorizedException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Real identity check: every /api request (except login) must carry "Authorization: Bearer <token>".
 * It stores the employee id in the same request attribute the old dev interceptor used, so
 * CurrentUser and all services work unchanged.
 */
public class JwtAuthInterceptor implements HandlerInterceptor {

    private static final String PREFIX = "Bearer ";

    private final JwtService jwtService;

    public JwtAuthInterceptor(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true; // CORS preflight carries no Authorization header
        }
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.regionMatches(true, 0, PREFIX, 0, PREFIX.length())) {
            throw new UnauthorizedException("Missing or invalid Authorization header (expected: Bearer <token>)");
        }
        long employeeId = jwtService.parseEmployeeId(header.substring(PREFIX.length()).trim());
        request.setAttribute(RequestAttributeCurrentUser.ATTRIBUTE, employeeId);
        return true;
    }
}