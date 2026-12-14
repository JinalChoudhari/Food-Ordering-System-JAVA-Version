package com.foodslot.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

import com.foodslot.security.CustomerUserDetailsService;
import com.foodslot.security.LoginFailureHandler;
import com.foodslot.security.LoginRateLimitFilter;
import com.foodslot.security.LoginSuccessHandler;
import com.foodslot.security.RestaurantAdminUserDetailsService;
import com.foodslot.security.SystemAdminUserDetailsService;
import com.foodslot.service.RateLimiterService;

import jakarta.servlet.http.HttpSession;

/**
 * Three independent security chains - one per portal - each with its own login page,
 * its own user table, its own role and its OWN session attribute for the security context.
 * That mirrors the PHP app (separate $_SESSION keys): a browser can be signed in to
 * several portals at once and a customer session can never open an admin page.
 *
 * CSRF protection is enabled on all chains with a separate token per portal (Thymeleaf forms get the token automatically,
 * the JavaScript fetch calls send it in the X-CSRF-TOKEN header).
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    public static final String CUSTOMER_CONTEXT = "FOODSLOT_CUSTOMER_CONTEXT";
    public static final String RESTAURANT_ADMIN_CONTEXT = "FOODSLOT_RESTAURANT_ADMIN_CONTEXT";
    public static final String SYSTEM_ADMIN_CONTEXT = "FOODSLOT_SYSTEM_ADMIN_CONTEXT";

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // ───────────────────────── Restaurant admin portal ─────────────────────────
    @Bean
    @Order(1)
    public SecurityFilterChain restaurantAdminChain(HttpSecurity http, RestaurantAdminUserDetailsService users,
                                                    RateLimiterService limiter, PasswordEncoder encoder) throws Exception {
        return portalChain(http, "/restaurant-admin", users, encoder, limiter, "RESTAURANT_ADMIN",
                RESTAURANT_ADMIN_CONTEXT, "/restaurant-admin/dashboard");
    }

    // ───────────────────────── System admin portal ─────────────────────────────
    @Bean
    @Order(2)
    public SecurityFilterChain systemAdminChain(HttpSecurity http, SystemAdminUserDetailsService users,
                                                RateLimiterService limiter, PasswordEncoder encoder) throws Exception {
        return portalChain(http, "/system-admin", users, encoder, limiter, "SYSTEM_ADMIN",
                SYSTEM_ADMIN_CONTEXT, "/system-admin/dashboard");
    }

    // ───────────────────────── Customer portal + public pages ──────────────────
    @Bean
    @Order(3)
    public SecurityFilterChain customerChain(HttpSecurity http, CustomerUserDetailsService users,
                                             RateLimiterService limiter, PasswordEncoder encoder) throws Exception {
        HttpSessionSecurityContextRepository repository = repository(CUSTOMER_CONTEXT);

        http
            .authenticationProvider(provider(users, encoder))
            .securityContext(sc -> sc.securityContextRepository(repository))
            .csrf(csrf -> csrf.csrfTokenRepository(csrfRepository(CUSTOMER_CONTEXT)))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/user/login", "/user/register", "/error", "/error/**",
                        "/css/**", "/js/**", "/images/**", "/favicon.ico").permitAll()
                .requestMatchers("/user/**").hasRole("CUSTOMER")
                .anyRequest().permitAll())
            .formLogin(form -> form
                .loginPage("/user/login")
                .loginProcessingUrl("/user/login")
                .usernameParameter("email")
                .passwordParameter("password")
                .successHandler(new LoginSuccessHandler("/user/dashboard?welcome", limiter))
                .failureHandler(new LoginFailureHandler("/user/login", limiter)))
            .logout(logout -> logout
                .logoutUrl("/user/logout")
                .logoutSuccessUrl("/user/login?logout")
                .invalidateHttpSession(false)
                .addLogoutHandler((request, response, authentication) -> removeContext(request.getSession(false), CUSTOMER_CONTEXT)))
            .addFilterBefore(new LoginRateLimitFilter("/user/login", limiter), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    // ───────────────────────── helpers ─────────────────────────────────────────
    private SecurityFilterChain portalChain(HttpSecurity http, String base, UserDetailsService users,
                                            PasswordEncoder encoder, RateLimiterService limiter,
                                            String role, String contextKey, String homeUrl) throws Exception {
        HttpSessionSecurityContextRepository repository = repository(contextKey);

        http
            .securityMatcher(base + "/**")
            .authenticationProvider(provider(users, encoder))
            .securityContext(sc -> sc.securityContextRepository(repository))
            .csrf(csrf -> csrf.csrfTokenRepository(csrfRepository(contextKey)))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(base + "/login").permitAll()
                .anyRequest().hasRole(role))
            .formLogin(form -> form
                .loginPage(base + "/login")
                .loginProcessingUrl(base + "/login")
                .usernameParameter("email")
                .passwordParameter("password")
                .successHandler(new LoginSuccessHandler(homeUrl, limiter))
                .failureHandler(new LoginFailureHandler(base + "/login", limiter)))
            .logout(logout -> logout
                .logoutUrl(base + "/logout")
                .logoutSuccessUrl(base + "/login?logout")
                .invalidateHttpSession(false)
                .addLogoutHandler((request, response, authentication) -> removeContext(request.getSession(false), contextKey)))
            .addFilterBefore(new LoginRateLimitFilter(base + "/login", limiter), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    private static HttpSessionSecurityContextRepository repository(String contextKey) {
        HttpSessionSecurityContextRepository repository = new HttpSessionSecurityContextRepository();
        repository.setSpringSecurityContextKey(contextKey);
        return repository;
    }

    /** Own CSRF token per portal, so logging in to one portal never invalidates forms open in another. */
    private static HttpSessionCsrfTokenRepository csrfRepository(String contextKey) {
        HttpSessionCsrfTokenRepository repository = new HttpSessionCsrfTokenRepository();
        repository.setSessionAttributeName(contextKey + "_CSRF_TOKEN");
        return repository;
    }

    private static void removeContext(HttpSession session, String contextKey) {
        if (session != null) {
            session.removeAttribute(contextKey);
        }
    }

    private static DaoAuthenticationProvider provider(UserDetailsService users, PasswordEncoder encoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(users);
        provider.setPasswordEncoder(encoder);
        return provider;
    }
}
