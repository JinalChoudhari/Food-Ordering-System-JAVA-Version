package com.foodslot.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;

import com.foodslot.dto.OrderItemRequest;
import com.foodslot.dto.PlaceOrderRequest;
import com.foodslot.dto.PlacedOrder;
import com.foodslot.entity.Customer;
import com.foodslot.entity.FoodOrder;
import com.foodslot.entity.Location;
import com.foodslot.entity.MenuItem;
import com.foodslot.entity.OrderStatus;
import com.foodslot.entity.Restaurant;
import com.foodslot.entity.TimeSlot;
import com.foodslot.exception.BusinessException;
import com.foodslot.repository.FoodOrderRepository;
import com.foodslot.service.CleanupService;
import com.foodslot.service.OrderService;
import com.foodslot.service.SlotService;

/**
 * End-to-end tests of the order pipeline against a REAL MySQL schema (see application-test.properties).
 * They exercise row locking, capacity, duplicates, rate limiting, cancellation and the cleanup job.
 */
@SpringBootTest
@ActiveProfiles("test")
class OrderPlacementIntegrationTest {

    @Autowired TestData data;
    @Autowired OrderService orderService;
    @Autowired SlotService slotService;
    @Autowired CleanupService cleanupService;
    @Autowired FoodOrderRepository orders;

    Location location;
    Restaurant restaurant;
    MenuItem burger;

    @BeforeEach
    void setUp() {
        data.wipe();
        location = data.location("Baner");
        restaurant = data.restaurant("Burger House", location);
        burger = data.item(restaurant, data.category(restaurant, "Burgers"), "Burger", "160.00");
    }

    private PlaceOrderRequest request(TimeSlot slot, int quantity) {
        PlaceOrderRequest r = new PlaceOrderRequest();
        r.setRestaurantId(restaurant.getId());
        r.setLocationId(location.getId());
        r.setSlotId(slot.getId());
        r.setNotes("extra sauce");
        r.setItems(List.of(new OrderItemRequest(burger.getId(), quantity)));
        return r;
    }

    private void assertRejected(Customer c, PlaceOrderRequest r, HttpStatus status, String messagePart) {
        assertThatThrownBy(() -> orderService.placeOrder(c.getId(), r))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(status);
                    assertThat(ex.getMessage()).contains(messagePart);
                });
    }

    @Test
    void orderIsStoredWithServerCalculatedTotal() {
        Customer c = data.customer("a@test.com");
        TimeSlot slot = data.tomorrowSlot(restaurant, 5);

        PlacedOrder placed = orderService.placeOrder(c.getId(), request(slot, 3));

        assertThat(placed.total()).isEqualByComparingTo(new BigDecimal("480.00"));   // 3 x 160
        FoodOrder saved = orders.findDetailById(placed.orderId()).orElseThrow();
        assertThat(saved.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(saved.getTotalAmount()).isEqualByComparingTo("480.00");
        assertThat(saved.getLocation().getId()).isEqualTo(location.getId());
        assertThat(orderService.receipt(c.getId(), placed.orderId()).getItems()).hasSize(1);
    }

    @Test
    void duplicateOrderForSameSlotIsRejectedButAllowedAfterCancellation() {
        Customer c = data.customer("dup@test.com");
        TimeSlot slot = data.tomorrowSlot(restaurant, 5);

        PlacedOrder first = orderService.placeOrder(c.getId(), request(slot, 1));
        assertRejected(c, request(slot, 1), HttpStatus.CONFLICT, "already have an active order");

        orderService.cancelByCustomer(c.getId(), first.orderId());
        PlacedOrder second = orderService.placeOrder(c.getId(), request(slot, 1));
        assertThat(second.orderId()).isNotEqualTo(first.orderId());
    }

    @Test
    void fullSlotRejectsFurtherOrdersAndCancellationFreesAPosition() {
        TimeSlot slot = data.tomorrowSlot(restaurant, 2);
        Customer a = data.customer("a@test.com");
        Customer b = data.customer("b@test.com");
        Customer c = data.customer("c@test.com");

        PlacedOrder first = orderService.placeOrder(a.getId(), request(slot, 1));
        orderService.placeOrder(b.getId(), request(slot, 1));
        assertRejected(c, request(slot, 1), HttpStatus.CONFLICT, "fully booked");
        assertThat(slotService.bookableSlots(restaurant.getId())).isEmpty();      // full slots are hidden

        orderService.cancelByCustomer(a.getId(), first.orderId());
        assertThat(slotService.bookableSlots(restaurant.getId())).hasSize(1);
        assertThat(slotService.bookableSlots(restaurant.getId()).get(0).getRemaining()).isEqualTo(1);
        orderService.placeOrder(c.getId(), request(slot, 1));                       // the freed position is usable
    }

    @Test
    void expiredAndClosedSlotsCannotBeBooked() {
        Customer c = data.customer("late@test.com");
        TimeSlot past = data.slot(restaurant, LocalDate.now().minusDays(1), LocalTime.of(12, 0), LocalTime.of(13, 0), 5);
        assertRejected(c, request(past, 1), HttpStatus.BAD_REQUEST, "already passed");

        TimeSlot closed = data.tomorrowSlot(restaurant, 5);
        closed.setAvailable(false);
        data.slotRepository().save(closed);
        assertRejected(c, request(closed, 1), HttpStatus.BAD_REQUEST, "closed by the restaurant");
    }

    @Test
    void slotOfAnotherRestaurantIsRejected() {
        Restaurant other = data.restaurant("Other", location);
        TimeSlot otherSlot = data.tomorrowSlot(other, 5);
        Customer c = data.customer("x@test.com");
        assertRejected(c, request(otherSlot, 1), HttpStatus.BAD_REQUEST, "does not exist for this restaurant");
    }

    @Test
    void sixthOrderWithinTenMinutesIsRateLimited() {
        Customer c = data.customer("fast@test.com");
        for (int i = 0; i < 5; i++) {
            TimeSlot slot = data.slot(restaurant, LocalDate.now().plusDays(1 + i), LocalTime.of(12, 0), LocalTime.of(13, 0), 5);
            orderService.placeOrder(c.getId(), request(slot, 1));
        }
        TimeSlot sixth = data.slot(restaurant, LocalDate.now().plusDays(10), LocalTime.of(12, 0), LocalTime.of(13, 0), 5);
        assertRejected(c, request(sixth, 1), HttpStatus.TOO_MANY_REQUESTS, "Please wait a few minutes");
    }

    @Test
    void lastPositionCanOnlyBeTakenByOneOfManyConcurrentCustomers() throws Exception {
        runConcurrentBooking(1, 12);
        runConcurrentBooking(3, 12);
    }

    private void runConcurrentBooking(int capacity, int contenders) throws Exception {
        data.wipe();
        location = data.location("Baner");
        restaurant = data.restaurant("Burger House", location);
        burger = data.item(restaurant, data.category(restaurant, "Burgers"), "Burger", "160.00");
        TimeSlot slot = data.tomorrowSlot(restaurant, capacity);

        List<Customer> customers = new ArrayList<>();
        for (int i = 0; i < contenders; i++) customers.add(data.customer("race" + i + "@test.com"));

        ExecutorService pool = Executors.newFixedThreadPool(contenders);
        CountDownLatch ready = new CountDownLatch(contenders);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger accepted = new AtomicInteger();
        AtomicInteger full = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();

        for (Customer c : customers) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                try {
                    go.await();
                    orderService.placeOrder(c.getId(), request(slot, 1));
                    accepted.incrementAndGet();
                } catch (BusinessException ex) {
                    if (ex.getMessage().contains("fully booked")) full.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return null;
            }));
        }
        ready.await();
        go.countDown();
        for (Future<?> f : futures) f.get(60, TimeUnit.SECONDS);
        pool.shutdown();

        assertThat(accepted.get()).as("accepted orders").isEqualTo(capacity);
        assertThat(full.get()).as("rejected as fully booked").isEqualTo(contenders - capacity);
        assertThat(orders.countActiveBySlot(slot.getId(), OrderStatus.CANCELLED)).isEqualTo(capacity);
    }

    @Test
    void cleanupCancelsStalePendingOrdersAndClosesExpiredSlotsOnly() {
        Customer c = data.customer("old@test.com");
        TimeSlot oldSlot = data.slot(restaurant, LocalDate.now().minusDays(1), LocalTime.of(12, 0), LocalTime.of(13, 0), 5);
        TimeSlot futureSlot = data.tomorrowSlot(restaurant, 5);

        FoodOrder stalePending = data.rawOrder(c, restaurant, oldSlot, OrderStatus.PENDING);
        FoodOrder oldConfirmed = data.rawOrder(c, restaurant, oldSlot, OrderStatus.CONFIRMED);
        FoodOrder futurePending = data.rawOrder(c, restaurant, futureSlot, OrderStatus.PENDING);

        CleanupService.Result result = cleanupService.cleanup();

        assertThat(result.cancelledOrders()).isEqualTo(1);
        assertThat(orders.findById(stalePending.getId()).orElseThrow().getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(orders.findById(oldConfirmed.getId()).orElseThrow().getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(orders.findById(futurePending.getId()).orElseThrow().getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(result.disabledSlots()).isEqualTo(1);
    }
}
