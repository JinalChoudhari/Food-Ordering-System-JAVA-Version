package com.foodslot.service;

import static com.foodslot.TestFixtures.NOW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import com.foodslot.TestFixtures;
import com.foodslot.config.AppProperties;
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
import com.foodslot.repository.CustomerRepository;
import com.foodslot.repository.FoodOrderRepository;
import com.foodslot.repository.OrderItemRepository;
import com.foodslot.validator.OrderValidator;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock CustomerRepository customers;
    @Mock FoodOrderRepository orders;
    @Mock OrderItemRepository orderItems;
    @Mock OrderValidator validator;
    @Mock RateLimiterService rateLimiter;

    OrderService service;
    Location location;
    Restaurant restaurant;
    Customer customer;

    @BeforeEach
    void setUp() {
        service = new OrderService(customers, orders, orderItems, validator, rateLimiter,
                new AppProperties(), TestFixtures.clockAt(NOW));
        location = TestFixtures.location(1);
        restaurant = TestFixtures.restaurant(10, location, true);
        customer = TestFixtures.customer(1);
    }

    private PlaceOrderRequest request() {
        PlaceOrderRequest r = new PlaceOrderRequest();
        r.setRestaurantId(10);
        r.setLocationId(1);
        r.setSlotId(5);
        r.setNotes("  no onions  ");
        r.setItems(List.of(new OrderItemRequest(1, 2)));
        return r;
    }

    // ---------------------------------------------------------------- placement

    @Test
    void missingFieldsAreRejectedBeforeAnyDatabaseAccess() {
        PlaceOrderRequest r = new PlaceOrderRequest();
        assertThatThrownBy(() -> service.placeOrder(1, r))
                .isInstanceOf(BusinessException.class).hasMessage("Missing required fields.");
        verify(customers, never()).findByIdForUpdate(any());
    }

    @Test
    void unknownCustomerIsRejected() {
        when(customers.findByIdForUpdate(1)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.placeOrder(1, request()))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Customer account not found");
    }

    @Test
    void orderRateLimitBlocksTheSixthOrderIn10Minutes() {
        when(customers.findByIdForUpdate(1)).thenReturn(Optional.of(customer));
        when(rateLimiter.checkOrderRate(1)).thenReturn(new RateLimiterService.OrderRate(false, 5, 0, 5, 10));

        assertThatThrownBy(() -> service.placeOrder(1, request()))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
                    assertThat(ex.getMessage()).contains("5 orders in the last 10 minutes");
                });
        verify(validator, never()).validateAll(any(), any(), any(), any(), any());
        verify(orders, never()).saveAndFlush(any());
    }

    @Test
    void successfulOrderIsPersistedWithServerCalculatedValues() {
        when(customers.findByIdForUpdate(1)).thenReturn(Optional.of(customer));
        when(rateLimiter.checkOrderRate(1)).thenReturn(new RateLimiterService.OrderRate(true, 0, 5, 5, 10));

        TimeSlot slot = TestFixtures.tomorrowSlot(5, restaurant, 10);
        MenuItem item = TestFixtures.item(1, restaurant, "Burger", "160.00", true);
        OrderValidator.ValidatedOrder validated = new OrderValidator.ValidatedOrder(restaurant, slot, 9,
                List.of(new OrderValidator.ValidatedItem(item, 2, new BigDecimal("160.00"), new BigDecimal("320.00"))),
                new BigDecimal("320.00"));
        PlaceOrderRequest req = request();
        when(validator.validateAll(1, 10, 1, 5, req.getItems())).thenReturn(validated);
        when(orders.saveAndFlush(any(FoodOrder.class))).thenAnswer(inv -> {
            FoodOrder o = inv.getArgument(0);
            o.setId(77);
            return o;
        });

        PlacedOrder placed = service.placeOrder(1, req);

        assertThat(placed.orderId()).isEqualTo(77);
        assertThat(placed.total()).isEqualByComparingTo("320.00");

        ArgumentCaptor<FoodOrder> captor = ArgumentCaptor.forClass(FoodOrder.class);
        verify(orders).saveAndFlush(captor.capture());
        FoodOrder saved = captor.getValue();
        assertThat(saved.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(saved.getSpecialNotes()).isEqualTo("no onions");
        assertThat(saved.getLocation()).isSameAs(location);
        assertThat(saved.getItems()).hasSize(1);
        assertThat(saved.getItems().get(0).getUnitPrice()).isEqualByComparingTo("160.00");
        assertThat(saved.getItems().get(0).getSubtotal()).isEqualByComparingTo("320.00");
        assertThat(saved.getItems().get(0).getOrder()).isSameAs(saved);
    }

    @Test
    void validationFailurePropagatesAndNothingIsSaved() {
        when(customers.findByIdForUpdate(1)).thenReturn(Optional.of(customer));
        when(rateLimiter.checkOrderRate(1)).thenReturn(new RateLimiterService.OrderRate(true, 0, 5, 5, 10));
        when(validator.validateAll(any(), any(), any(), any(), any()))
                .thenThrow(BusinessException.conflict("This time slot is fully booked. Please choose another slot."));

        assertThatThrownBy(() -> service.placeOrder(1, request()))
                .isInstanceOf(BusinessException.class).hasMessageContaining("fully booked");
        verify(orders, never()).saveAndFlush(any());
    }

    // ---------------------------------------------------------------- cancellation

    private FoodOrder pendingOrderStartingIn(int minutes, Customer owner) {
        LocalTime start = NOW.plusMinutes(minutes).toLocalTime();
        LocalDate date = NOW.plusMinutes(minutes).toLocalDate();
        TimeSlot slot = TestFixtures.slot(5, restaurant, date, start, start.plusHours(1), 10, true);
        return TestFixtures.order(9, owner, restaurant, slot, OrderStatus.PENDING);
    }

    @Test
    void customerCanCancelPendingOrderMoreThan30MinutesBeforeSlot() {
        FoodOrder o = pendingOrderStartingIn(120, customer);
        when(orders.findByIdForUpdate(9)).thenReturn(Optional.of(o));
        service.cancelByCustomer(1, 9);
        assertThat(o.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        verify(orders).save(o);
    }

    @Test
    void cancellationWithin30MinutesOfSlotIsRejected() {
        FoodOrder o = pendingOrderStartingIn(20, customer);
        when(orders.findByIdForUpdate(9)).thenReturn(Optional.of(o));
        assertThatThrownBy(() -> service.cancelByCustomer(1, 9))
                .isInstanceOf(BusinessException.class).hasMessageContaining("within 30 minutes");
        assertThat(o.getStatus()).isEqualTo(OrderStatus.PENDING);
    }

    @Test
    void cancellationExactlyAtTheCutoffIsRejected() {
        FoodOrder o = pendingOrderStartingIn(30, customer);
        when(orders.findByIdForUpdate(9)).thenReturn(Optional.of(o));
        assertThatThrownBy(() -> service.cancelByCustomer(1, 9)).isInstanceOf(BusinessException.class);
    }

    @Test
    void onlyPendingOrdersCanBeCancelled() {
        FoodOrder o = pendingOrderStartingIn(180, customer);
        o.setStatus(OrderStatus.CONFIRMED);
        when(orders.findByIdForUpdate(9)).thenReturn(Optional.of(o));
        assertThatThrownBy(() -> service.cancelByCustomer(1, 9))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Only pending orders");
    }

    @Test
    void customerCannotCancelSomeoneElsesOrder() {
        FoodOrder o = pendingOrderStartingIn(180, TestFixtures.customer(2));
        when(orders.findByIdForUpdate(9)).thenReturn(Optional.of(o));
        assertThatThrownBy(() -> service.cancelByCustomer(1, 9))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        assertThat(o.getStatus()).isEqualTo(OrderStatus.PENDING);
    }

    @Test
    void cancellingAnUnknownOrderIsNotFound() {
        when(orders.findByIdForUpdate(404)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.cancelByCustomer(1, 404))
                .isInstanceOf(BusinessException.class).hasMessage("Order not found.");
    }
}
