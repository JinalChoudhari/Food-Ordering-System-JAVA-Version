package com.foodslot.security;

import java.io.IOException;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import com.foodslot.service.RateLimiterService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Clears the failed-attempt counter of the IP and sends the user to the portal home page. */
public class LoginSuccessHandler implements AuthenticationSuccessHandler {

    private final String targetUrl;
    private final RateLimiterService limiter;

    public LoginSuccessHandler(String targetUrl, RateLimiterService limiter) {
        this.targetUrl = targetUrl;
        this.limiter = limiter;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        limiter.clearLoginAttempts(request.getRemoteAddr());
        response.sendRedirect(request.getContextPath() + targetUrl);
    }
}
