package com.foodslot.security;

import java.io.IOException;

import org.springframework.web.filter.OncePerRequestFilter;

import com.foodslot.service.RateLimiterService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Blocks login POSTs from an IP that already failed too many times
 * (5 failures inside the 15 minute window) BEFORE the credentials are even checked.
 */
public class LoginRateLimitFilter extends OncePerRequestFilter {

    private final String loginUrl;
    private final RateLimiterService limiter;

    public LoginRateLimitFilter(String loginUrl, RateLimiterService limiter) {
        this.loginUrl = loginUrl;
        this.limiter = limiter;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        boolean isLoginPost = "POST".equalsIgnoreCase(request.getMethod())
                && request.getRequestURI().equals(request.getContextPath() + loginUrl);
        if (isLoginPost && !limiter.checkLoginRate(request.getRemoteAddr()).allowed()) {
            response.sendRedirect(request.getContextPath() + loginUrl + "?locked");
            return;
        }
        chain.doFilter(request, response);
    }
}
