package com.etu.expensemanagement.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Gelen her HTTP istegini terminale tek satir olarak basar.
 * Ornek: HTTP : GET /api/vendors  <- 192.168.1.45  => 200 (12 ms)
 * Client'in IP'sini gosterdigi icin uzak baglantilari dogrulamakta kullanilir.
 */
@Component
public class RequestLoggingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger("HTTP");

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        long start = System.currentTimeMillis();
        try {
            chain.doFilter(req, res);
        } finally {
            long ms = System.currentTimeMillis() - start;
            String q = req.getQueryString();
            log.info("{} {}{}  <- {}  => {} ({} ms)",
                    req.getMethod(),
                    req.getRequestURI(),
                    q != null ? "?" + q : "",
                    req.getRemoteAddr(),   // istek atan client'in IP'si
                    res.getStatus(),
                    ms);
        }
    }
}
