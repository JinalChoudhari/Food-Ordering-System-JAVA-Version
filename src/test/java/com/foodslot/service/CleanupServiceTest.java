package com.foodslot.service;

import static com.foodslot.TestFixtures.NOW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.foodslot.TestFixtures;
import com.foodslot.config.AppProperties;
import com.foodslot.entity.FoodOrder;
import com.foodslot.entity.OrderStatus;
import com.foodslot.entity.Restaurant;
import com.foodslot.entity.TimeSlot;
import com.foodslot.repository.FoodOrderRepository;
import com.foodslot.repository.TimeSlotRepository;

@ExtendWith(MockitoExtension.class)
class CleanupServiceTest {

    @Mock FoodOrderRepository orders;
    @Mock TimeSlotRepository slots;

    CleanupService service;
    Restaurant restaurant;

    @BeforeEach
    void setUp() {
        service = new CleanupService(orders, slots, new AppProperties(), TestFixtures.clockAt(NOW));  // now = 10:00
        restaurant = TestFixtures.restaurant(10, TestFixtures.location(1), true);
    }

    private TimeSlot slotToday(int id, int startHour, int endHour, boolean open) {
        return TestFixtures.slot(id, restaurant, NOW.toLocalDate(), LocalTime.of(startHour, 0),
                LocalTime.of(endHour, 0), 10, open);
    }

    @Test
    void pendingOrdersOfSlotsEndedMoreThanTwoHoursAgoAreCancelled() {
        TimeSlot old = TestFixtures.slot(1, restaurant, NOW.toLocalDate().minusDays(1), LocalTime.of(12, 0), LocalTime.of(13, 0), 10, true);
        FoodOrder stale = TestFixtures.order(1, TestFixtures.customer(1), restaurant, old, OrderStatus.PENDING);
        when(orders.findByStatusWithSlotOnOrBefore(OrderStatus.PENDING, NOW.toLocalDate())).thenReturn(List.of(stale));
        when(slots.findByAvailableTrueAndSlotDateLessThanEqual(NOW.toLocalDate())).thenReturn(List.of());

        CleanupService.Result r = service.cleanup();

        assertThat(stale.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(r.cancelledOrders()).isEqualTo(1);
    }

    @Test
    void pendingOrdersOfARecentlyEndedSlotAreKept() {
        // slot ended 08:00, now 10:00 -> exactly 2h: not older than 2 hours
        TimeSlot recent = slotToday(2, 7, 8, true);
        FoodOrder o = TestFixtures.order(2, TestFixtures.customer(1), restaurant, recent, OrderStatus.PENDING);
        when(orders.findByStatusWithSlotOnOrBefore(OrderStatus.PENDING, NOW.toLocalDate())).thenReturn(List.of(o));
        when(slots.findByAvailableTrueAndSlotDateLessThanEqual(NOW.toLocalDate())).thenReturn(List.of());

        assertThat(service.cleanup().cancelledOrders()).isZero();
        assertThat(o.getStatus()).isEqualTo(OrderStatus.PENDING);
    }

    @Test
    void onlySlotsWhoseEndTimeHasPassedAreDisabled() {
        TimeSlot ended = slotToday(3, 7, 9, true);       // ended 09:00 < now
        TimeSlot running = slotToday(4, 9, 11, true);    // still running
        TimeSlot later = slotToday(5, 12, 13, true);     // upcoming
        when(orders.findByStatusWithSlotOnOrBefore(OrderStatus.PENDING, NOW.toLocalDate())).thenReturn(List.of());
        when(slots.findByAvailableTrueAndSlotDateLessThanEqual(NOW.toLocalDate())).thenReturn(List.of(ended, running, later));

        CleanupService.Result r = service.cleanup();

        assertThat(r.disabledSlots()).isEqualTo(1);
        assertThat(ended.isAvailable()).isFalse();
        assertThat(running.isAvailable()).isTrue();
        assertThat(later.isAvailable()).isTrue();
    }
}
