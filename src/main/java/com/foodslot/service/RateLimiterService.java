package com.foodslot.service;

import java.time.Clock;
import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.foodslot.config.AppProperties;
import com.foodslot.entity.LoginAttempt;
import com.foodslot.entity.OrderStatus;
import com.foodslot.repository.FoodOrderRepository;
import com.foodslot.repository.LoginAttemptRepository;

/**
 * Database-backed rate limiter (port of includes/rate_limiter.php).
 * <ul>
 *   <li>Orders: max {@code foodslot.order-max-per-window} non-cancelled orders per customer per window.</li>
 *   <li>Logins: max {@code foodslot.login-max-attempts} failed attempts per IP within the lockout window.</li>
 * </ul>
 */
@Service
public class RateLimiterService {

    public record OrderRate(boolean allowed, long count, long remaining, int limit, int windowMinutes) { }

    public record LoginRate(boolean allowed, long attempts, int limit, int lockoutMinutes) {
        public long remaining() { return Math.max(0, limit - attempts); }
    }

    private final FoodOrderRepository orders;
    private final LoginAttemptRepository attempts;
    private final AppProperties props;
    private final Clock clock;

    public RateLimiterService(FoodOrderRepository orders, LoginAttemptRepository attempts,
                              AppProperties props, Clock clock) {
        this.orders = orders;
        this.attempts = attempts;
        this.props = props;
        this.clock = clock;
    }

    // ---- orders -------------------------------------------------------------

    @Transactional(readOnly = true)
    public OrderRate checkOrderRate(Integer userId) {
        int max = props.getOrderMaxPerWindow();
        int window = props.getOrderWindowMinutes();
        LocalDateTime since = LocalDateTime.now(clock).minusMinutes(window);
        long count = orders.countRecentByCustomer(userId, since, OrderStatus.CANCELLED);
        return new OrderRate(count < max, count, Math.max(0, max - count), max, window);
    }

    // ---- logins -------------------------------------------------------------

    @Transactional(readOnly = true)
    public LoginRate checkLoginRate(String ip) {
        LocalDateTime since = LocalDateTime.now(clock).minusMinutes(props.getLoginLockoutMinutes());
        long count = attempts.countByIpAddressAndAttemptedAtGreaterThanEqual(ip, since);
        return new LoginRate(count < props.getLoginMaxAttempts(), count,
                props.getLoginMaxAttempts(), props.getLoginLockoutMinutes());
    }

    @Transactional
    public void recordLoginAttempt(String ip) {
        LocalDateTime now = LocalDateTime.now(clock);
        attempts.save(new LoginAttempt(ip, now));
        // housekeeping: attempts older than one hour are never needed again
        attempts.deleteOlderThan(now.minusHours(1));
    }

    @Transactional
    public void clearLoginAttempts(String ip) {
        attempts.deleteByIp(ip);
    }
}
