package com.foodslot.service;

import static com.foodslot.TestFixtures.NOW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.foodslot.TestFixtures;
import com.foodslot.config.AppProperties;
import com.foodslot.entity.LoginAttempt;
import com.foodslot.entity.OrderStatus;
import com.foodslot.repository.FoodOrderRepository;
import com.foodslot.repository.LoginAttemptRepository;

@ExtendWith(MockitoExtension.class)
class RateLimiterServiceTest {

    @Mock FoodOrderRepository orders;
    @Mock LoginAttemptRepository attempts;

    RateLimiterService limiter;

    @BeforeEach
    void setUp() {
        limiter = new RateLimiterService(orders, attempts, new AppProperties(), TestFixtures.clockAt(NOW));
    }

    @Test
    void fourOrdersInTenMinutesAreStillAllowed() {
        when(orders.countRecentByCustomer(eq(1), eq(NOW.minusMinutes(10)), eq(OrderStatus.CANCELLED))).thenReturn(4L);
        RateLimiterService.OrderRate r = limiter.checkOrderRate(1);
        assertThat(r.allowed()).isTrue();
        assertThat(r.remaining()).isEqualTo(1);
    }

    @Test
    void fiveOrdersInTenMinutesBlockTheNext() {
        when(orders.countRecentByCustomer(eq(1), eq(NOW.minusMinutes(10)), eq(OrderStatus.CANCELLED))).thenReturn(5L);
        RateLimiterService.OrderRate r = limiter.checkOrderRate(1);
        assertThat(r.allowed()).isFalse();
        assertThat(r.limit()).isEqualTo(5);
        assertThat(r.windowMinutes()).isEqualTo(10);
    }

    @Test
    void fourFailedLoginsAreStillAllowed() {
        when(attempts.countByIpAddressAndAttemptedAtGreaterThanEqual("1.2.3.4", NOW.minusMinutes(15))).thenReturn(4L);
        RateLimiterService.LoginRate r = limiter.checkLoginRate("1.2.3.4");
        assertThat(r.allowed()).isTrue();
        assertThat(r.remaining()).isEqualTo(1);
    }

    @Test
    void fiveFailedLoginsInFifteenMinutesLockTheIp() {
        when(attempts.countByIpAddressAndAttemptedAtGreaterThanEqual("1.2.3.4", NOW.minusMinutes(15))).thenReturn(5L);
        RateLimiterService.LoginRate r = limiter.checkLoginRate("1.2.3.4");
        assertThat(r.allowed()).isFalse();
        assertThat(r.remaining()).isZero();
        assertThat(r.lockoutMinutes()).isEqualTo(15);
    }

    @Test
    void recordingAnAttemptStoresItAndPurgesOldRows() {
        limiter.recordLoginAttempt("9.9.9.9");
        verify(attempts).save(any(LoginAttempt.class));
        verify(attempts).deleteOlderThan(NOW.minusHours(1));
    }

    @Test
    void successfulLoginClearsTheCounter() {
        limiter.clearLoginAttempts("9.9.9.9");
        verify(attempts).deleteByIp("9.9.9.9");
    }
}
