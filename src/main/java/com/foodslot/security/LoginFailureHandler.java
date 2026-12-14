package com.foodslot.security;

import java.io.IOException;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;

import com.foodslot.service.RateLimiterService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Records the failed attempt for the client IP and redirects back with the number of attempts left. */
public class LoginFailureHandler implements AuthenticationFailureHandler {

    private final String loginUrl;
    private final RateLimiterService limiter;

    public LoginFailureHandler(String loginUrl, RateLimiterService limiter) {
        this.loginUrl = loginUrl;
        this.limiter = limiter;
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException exception) throws IOException {
        String ip = request.getRemoteAddr();
        limiter.recordLoginAttempt(ip);
        RateLimiterService.LoginRate rate = limiter.checkLoginRate(ip);
        String target = rate.allowed() ? loginUrl + "?error&left=" + rate.remaining() : loginUrl + "?locked";
        response.sendRedirect(request.getContextPath() + target);
    }
}
