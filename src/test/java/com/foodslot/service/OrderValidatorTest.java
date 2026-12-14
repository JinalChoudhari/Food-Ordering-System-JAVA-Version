package com.foodslot.service;

import static com.foodslot.TestFixtures.NOW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import com.foodslot.TestFixtures;
import com.foodslot.config.AppProperties;
import com.foodslot.dto.OrderItemRequest;
import com.foodslot.entity.Location;
import com.foodslot.entity.MenuItem;
import com.foodslot.entity.OrderStatus;
import com.foodslot.entity.Restaurant;
import com.foodslot.entity.TimeSlot;
import com.foodslot.exception.BusinessException;
import com.foodslot.repository.FoodOrderRepository;
import com.foodslot.repository.MenuItemRepository;
import com.foodslot.repository.RestaurantRepository;
import com.foodslot.repository.TimeSlotRepository;
import com.foodslot.validator.OrderValidator;

@ExtendWith(MockitoExtension.class)
class OrderValidatorTest {

    @Mock RestaurantRepository restaurants;
    @Mock TimeSlotRepository slots;
    @Mock FoodOrderRepository orders;
    @Mock MenuItemRepository menuItems;

    OrderValidator validator;
    Location location;
    Restaurant restaurant;

    @BeforeEach
    void setUp() {
        validator = new OrderValidator(restaurants, slots, orders, menuItems, new AppProperties(),
                TestFixtures.clockAt(NOW));
        location = TestFixtures.location(1);
        restaurant = TestFixtures.restaurant(10, location, true);
    }

    // ---------------------------------------------------------------- restaurant

    @Test
    void restaurantMustExist() {
        when(restaurants.findById(99)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> validator.validateRestaurant(99, 1))
                .isInstanceOf(BusinessException.class).hasMessage("Restaurant not found.");
    }

    @Test
    void inactiveRestaurantIsRejected() {
        Restaurant inactive = TestFixtures.restaurant(11, location, false);
        when(restaurants.findById(11)).thenReturn(Optional.of(inactive));
        assertThatThrownBy(() -> validator.validateRestaurant(11, 1))
                .isInstanceOf(BusinessException.class).hasMessageContaining("inactive");
    }

    @Test
    void restaurantMustServeTheSelectedLocation() {
        when(restaurants.findById(10)).thenReturn(Optional.of(restaurant));
        assertThatThrownBy(() -> validator.validateRestaurant(10, 2))
                .isInstanceOf(BusinessException.class).hasMessage("Restaurant does not serve the selected location.");
    }

    @Test
    void validRestaurantPasses() {
        when(restaurants.findById(10)).thenReturn(Optional.of(restaurant));
        assertThat(validator.validateRestaurant(10, 1)).isSameAs(restaurant);
    }

    // ---------------------------------------------------------------- slot

    @Test
    void slotOfAnotherRestaurantIsNotFound() {
        when(slots.findForUpdate(5, 10)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> validator.validateSlot(5, 10))
                .isInstanceOf(BusinessException.class).hasMessageContaining("does not exist for this restaurant");
    }

    @Test
    void closedSlotIsRejected() {
        TimeSlot s = TestFixtures.tomorrowSlot(5, restaurant, 10);
        s.setAvailable(false);
        when(slots.findForUpdate(5, 10)).thenReturn(Optional.of(s));
        assertThatThrownBy(() -> validator.validateSlot(5, 10))
                .isInstanceOf(BusinessException.class).hasMessageContaining("closed by the restaurant");
    }

    @Test
    void expiredSlotIsRejected() {
        TimeSlot s = TestFixtures.slot(5, restaurant, NOW.toLocalDate().minusDays(1),
                LocalTime.of(12, 0), LocalTime.of(13, 0), 10, true);
        when(slots.findForUpdate(5, 10)).thenReturn(Optional.of(s));
        assertThatThrownBy(() -> validator.validateSlot(5, 10))
                .isInstanceOf(BusinessException.class).hasMessageContaining("already passed");
    }

    @Test
    void slotThatAlreadyStartedTodayIsClosedForOrdering() {
        // now = 10:00, slot 09:30-11:00 started 30 minutes ago but has not ended
        TimeSlot s = TestFixtures.slot(5, restaurant, NOW.toLocalDate(),
                LocalTime.of(9, 30), LocalTime.of(11, 0), 10, true);
        when(slots.findForUpdate(5, 10)).thenReturn(Optional.of(s));
        assertThatThrownBy(() -> validator.validateSlot(5, 10))
                .isInstanceOf(BusinessException.class).hasMessageContaining("has closed as it has already started");
    }

    @Test
    void slotLaterTodayIsBookable() {
        TimeSlot s = TestFixtures.slot(5, restaurant, NOW.toLocalDate(),
                LocalTime.of(12, 0), LocalTime.of(13, 0), 10, true);
        when(slots.findForUpdate(5, 10)).thenReturn(Optional.of(s));
        when(orders.countActiveBySlot(5, OrderStatus.CANCELLED)).thenReturn(3L);
        OrderValidator.ValidatedSlot v = validator.validateSlot(5, 10);
        assertThat(v.remaining()).isEqualTo(7);
    }

    @Test
    void fullSlotIsRejectedWithConflict() {
        TimeSlot s = TestFixtures.tomorrowSlot(5, restaurant, 2);
        when(slots.findForUpdate(5, 10)).thenReturn(Optional.of(s));
        when(orders.countActiveBySlot(5, OrderStatus.CANCELLED)).thenReturn(2L);
        assertThatThrownBy(() -> validator.validateSlot(5, 10))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getMessage()).contains("fully booked");
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                });
    }

    @Test
    void lastFreePositionIsStillBookable() {
        TimeSlot s = TestFixtures.tomorrowSlot(5, restaurant, 2);
        when(slots.findForUpdate(5, 10)).thenReturn(Optional.of(s));
        when(orders.countActiveBySlot(5, OrderStatus.CANCELLED)).thenReturn(1L);
        assertThat(validator.validateSlot(5, 10).remaining()).isEqualTo(1);
    }

    // ---------------------------------------------------------------- items

    private List<OrderItemRequest> cart(Object... pairs) {
        List<OrderItemRequest> list = new ArrayList<>();
        for (int i = 0; i < pairs.length; i += 2) {
            list.add(new OrderItemRequest((Integer) pairs[i], (Integer) pairs[i + 1]));
        }
        return list;
    }

    @Test
    void emptyCartIsRejected() {
        assertThatThrownBy(() -> validator.validateItems(List.of(), 10))
                .isInstanceOf(BusinessException.class).hasMessage("Your cart is empty.");
        assertThatThrownBy(() -> validator.validateItems(null, 10))
                .isInstanceOf(BusinessException.class).hasMessage("Your cart is empty.");
    }

    @Test
    void quantityMustBeBetween1And50() {
        assertThatThrownBy(() -> validator.validateItems(cart(1, 0), 10))
                .isInstanceOf(BusinessException.class).hasMessageContaining("between 1 and 50");
        assertThatThrownBy(() -> validator.validateItems(cart(1, 51), 10))
                .isInstanceOf(BusinessException.class).hasMessageContaining("between 1 and 50");
        assertThatThrownBy(() -> validator.validateItems(cart(1, -3), 10))
                .isInstanceOf(BusinessException.class).hasMessageContaining("between 1 and 50");
    }

    @Test
    void repeatedLinesOfTheSameItemAreMergedAndStillLimited() {
        assertThatThrownBy(() -> validator.validateItems(cart(1, 30, 1, 30), 10))
                .isInstanceOf(BusinessException.class).hasMessageContaining("between 1 and 50");
    }

    @Test
    void moreThan20DistinctItemsAreRejected() {
        List<OrderItemRequest> big = new ArrayList<>();
        for (int i = 1; i <= 21; i++) big.add(new OrderItemRequest(i, 1));
        assertThatThrownBy(() -> validator.validateItems(big, 10))
                .isInstanceOf(BusinessException.class).hasMessageContaining("more than 20 different items");
    }

    @Test
    void unknownItemIsRejected() {
        when(menuItems.findByIdIn(any())).thenReturn(List.of());
        assertThatThrownBy(() -> validator.validateItems(cart(7, 1), 10))
                .isInstanceOf(BusinessException.class).hasMessageContaining("no longer exists");
    }

    @Test
    void itemOfAnotherRestaurantIsRejected() {
        Restaurant other = TestFixtures.restaurant(20, location, true);
        when(menuItems.findByIdIn(any())).thenReturn(List.of(TestFixtures.item(7, other, "Pizza", "100.00", true)));
        assertThatThrownBy(() -> validator.validateItems(cart(7, 1), 10))
                .isInstanceOf(BusinessException.class).hasMessageContaining("different restaurant");
    }

    @Test
    void unavailableItemIsRejected() {
        when(menuItems.findByIdIn(any())).thenReturn(List.of(TestFixtures.item(7, restaurant, "Pizza", "100.00", false)));
        assertThatThrownBy(() -> validator.validateItems(cart(7, 1), 10))
                .isInstanceOf(BusinessException.class).hasMessageContaining("currently unavailable");
    }

    @Test
    void totalIsCalculatedFromDatabasePrices() {
        MenuItem a = TestFixtures.item(1, restaurant, "Burger", "160.00", true);
        MenuItem b = TestFixtures.item(2, restaurant, "Fries", "99.50", true);
        when(menuItems.findByIdIn(any())).thenReturn(List.of(a, b));

        OrderValidator.ValidatedItems v = validator.validateItems(cart(1, 2, 2, 3), 10);

        // 2 x 160.00 + 3 x 99.50 = 618.50  (the request carries no prices at all)
        assertThat(v.total()).isEqualByComparingTo(new BigDecimal("618.50"));
        assertThat(v.items()).hasSize(2);
        assertThat(v.items().get(0).unitPrice()).isEqualByComparingTo("160.00");
        assertThat(v.items().get(1).subtotal()).isEqualByComparingTo("298.50");
    }

    @Test
    void totalBelowOneRupeeIsRejected() {
        when(menuItems.findByIdIn(any())).thenReturn(List.of(TestFixtures.item(1, restaurant, "Sample", "0.50", true)));
        assertThatThrownBy(() -> validator.validateItems(cart(1, 1), 10))
                .isInstanceOf(BusinessException.class).hasMessageContaining("at least ₹1");
    }

    // ---------------------------------------------------------------- duplicates

    @Test
    void duplicateActiveOrderForSameSlotIsRejected() {
        when(orders.findActiveDuplicateIds(1, 5, 10, OrderStatus.CANCELLED)).thenReturn(List.of(42));
        assertThatThrownBy(() -> validator.checkDuplicateOrder(1, 5, 10))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getMessage()).contains("#42");
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                });
    }

    @Test
    void noDuplicateWhenOnlyCancelledOrdersExist() {
        when(orders.findActiveDuplicateIds(eq(1), eq(5), eq(10), eq(OrderStatus.CANCELLED))).thenReturn(List.of());
        validator.checkDuplicateOrder(1, 5, 10);   // must not throw
    }
}
