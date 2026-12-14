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
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.foodslot.TestFixtures;
import com.foodslot.dto.CategoryForm;
import com.foodslot.dto.MenuItemForm;
import com.foodslot.dto.TimeSlotForm;
import com.foodslot.entity.Category;
import com.foodslot.entity.FoodOrder;
import com.foodslot.entity.MenuItem;
import com.foodslot.entity.OrderStatus;
import com.foodslot.entity.Restaurant;
import com.foodslot.entity.TimeSlot;
import com.foodslot.exception.BusinessException;
import com.foodslot.repository.CategoryRepository;
import com.foodslot.repository.FoodOrderRepository;
import com.foodslot.repository.MenuItemRepository;
import com.foodslot.repository.OrderItemRepository;
import com.foodslot.repository.RestaurantRepository;
import com.foodslot.repository.TimeSlotRepository;

@ExtendWith(MockitoExtension.class)
class RestaurantPortalServiceTest {

    @Mock RestaurantRepository restaurants;
    @Mock TimeSlotRepository slots;
    @Mock FoodOrderRepository orders;
    @Mock CategoryRepository categories;
    @Mock MenuItemRepository menuItems;
    @Mock OrderItemRepository orderItems;

    RestaurantPortalService service;
    Restaurant mine;
    Restaurant other;

    @BeforeEach
    void setUp() {
        service = new RestaurantPortalService(restaurants, slots, orders, categories, menuItems, orderItems,
                TestFixtures.clockAt(NOW));
        mine = TestFixtures.restaurant(10, TestFixtures.location(1), true);
        other = TestFixtures.restaurant(20, TestFixtures.location(1), true);
    }

    private TimeSlotForm slotForm(LocalDate date, String start, String end, int max) {
        TimeSlotForm f = new TimeSlotForm();
        f.setSlotDate(date);
        f.setStartTime(LocalTime.parse(start));
        f.setEndTime(LocalTime.parse(end));
        f.setMaxOrders(max);
        return f;
    }

    // ---------------------------------------------------------------- time slots

    @Test
    void endTimeMustBeAfterStartTime() {
        assertThatThrownBy(() -> service.addSlot(10, slotForm(NOW.toLocalDate().plusDays(1), "13:00", "12:00", 5)))
                .isInstanceOf(BusinessException.class).hasMessage("End time must be after start time.");
    }

    @Test
    void slotInThePastIsRejected() {
        assertThatThrownBy(() -> service.addSlot(10, slotForm(NOW.toLocalDate().minusDays(1), "12:00", "13:00", 5)))
                .isInstanceOf(BusinessException.class).hasMessage("Slot date cannot be in the past.");
    }

    @Test
    void slotThatAlreadyEndedTodayIsRejected() {
        assertThatThrownBy(() -> service.addSlot(10, slotForm(NOW.toLocalDate(), "08:00", "09:00", 5)))
                .isInstanceOf(BusinessException.class).hasMessageContaining("already ended");
    }

    @Test
    void capacityMustBeBetween1And100() {
        assertThatThrownBy(() -> service.addSlot(10, slotForm(NOW.toLocalDate().plusDays(1), "12:00", "13:00", 0)))
                .isInstanceOf(BusinessException.class).hasMessageContaining("between 1 and 100");
        assertThatThrownBy(() -> service.addSlot(10, slotForm(NOW.toLocalDate().plusDays(1), "12:00", "13:00", 101)))
                .isInstanceOf(BusinessException.class).hasMessageContaining("between 1 and 100");
    }

    @Test
    void overlappingSlotIsRejected() {
        LocalDate d = NOW.toLocalDate().plusDays(1);
        when(slots.countOverlapping(10, d, LocalTime.of(12, 30), LocalTime.of(13, 30))).thenReturn(1L);
        assertThatThrownBy(() -> service.addSlot(10, slotForm(d, "12:30", "13:30", 5)))
                .isInstanceOf(BusinessException.class).hasMessageContaining("overlaps");
        verify(slots, never()).save(any());
    }

    @Test
    void validSlotIsSaved() {
        LocalDate d = NOW.toLocalDate().plusDays(1);
        when(slots.countOverlapping(10, d, LocalTime.of(12, 0), LocalTime.of(13, 0))).thenReturn(0L);
        when(restaurants.getReferenceById(10)).thenReturn(mine);
        service.addSlot(10, slotForm(d, "12:00", "13:00", 8));
        verify(slots).save(any(TimeSlot.class));
    }

    @Test
    void slotWithActiveOrdersCannotBeDeleted() {
        TimeSlot s = TestFixtures.tomorrowSlot(5, mine, 10);
        when(slots.findByIdAndRestaurantId(5, 10)).thenReturn(Optional.of(s));
        when(orders.countBySlotIdAndStatusNot(5, OrderStatus.CANCELLED)).thenReturn(2L);
        assertThatThrownBy(() -> service.deleteSlot(10, 5))
                .isInstanceOf(BusinessException.class).hasMessage("Cannot delete a slot that has active orders.");
        verify(slots, never()).delete(any());
    }

    @Test
    void adminCannotTouchSlotOfAnotherRestaurant() {
        when(slots.findByIdAndRestaurantId(5, 10)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.toggleSlot(10, 5)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.deleteSlot(10, 5)).isInstanceOf(BusinessException.class);
    }

    @Test
    void toggleFlipsAvailability() {
        TimeSlot s = TestFixtures.tomorrowSlot(5, mine, 10);
        when(slots.findByIdAndRestaurantId(5, 10)).thenReturn(Optional.of(s));
        service.toggleSlot(10, 5);
        assertThat(s.isAvailable()).isFalse();
        service.toggleSlot(10, 5);
        assertThat(s.isAvailable()).isTrue();
    }

    // ---------------------------------------------------------------- order status

    private FoodOrder orderOf(Restaurant r, OrderStatus status) {
        TimeSlot s = TestFixtures.tomorrowSlot(5, r, 10);
        return TestFixtures.order(9, TestFixtures.customer(1), r, s, status);
    }

    @Test
    void adminCanAdvanceOwnOrder() {
        FoodOrder o = orderOf(mine, OrderStatus.PENDING);
        when(orders.findByIdForUpdate(9)).thenReturn(Optional.of(o));
        service.updateOrderStatus(10, 9, "confirmed");
        assertThat(o.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
    }

    @Test
    void adminCannotUpdateAnotherRestaurantsOrder() {
        FoodOrder o = orderOf(other, OrderStatus.PENDING);
        when(orders.findByIdForUpdate(9)).thenReturn(Optional.of(o));
        assertThatThrownBy(() -> service.updateOrderStatus(10, 9, "confirmed"))
                .isInstanceOf(BusinessException.class).hasMessage("Order not found.");
        assertThat(o.getStatus()).isEqualTo(OrderStatus.PENDING);
    }

    @Test
    void completedAndCancelledOrdersAreFrozen() {
        for (OrderStatus frozen : new OrderStatus[] {OrderStatus.COMPLETED, OrderStatus.CANCELLED}) {
            FoodOrder o = orderOf(mine, frozen);
            when(orders.findByIdForUpdate(9)).thenReturn(Optional.of(o));
            assertThatThrownBy(() -> service.updateOrderStatus(10, 9, "preparing"))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("Cannot update a completed or cancelled order.");
            assertThat(o.getStatus()).isEqualTo(frozen);
        }
    }

    @Test
    void invalidStatusIsRejected() {
        assertThatThrownBy(() -> service.updateOrderStatus(10, 9, "shipped"))
                .isInstanceOf(BusinessException.class).hasMessage("Invalid status.");
    }

    // ---------------------------------------------------------------- menu & categories

    private MenuItemForm itemForm(String name, String price, Integer categoryId) {
        MenuItemForm f = new MenuItemForm();
        f.setItemName(name);
        f.setPrice(price == null ? null : new BigDecimal(price));
        f.setCategoryId(categoryId);
        f.setAvailable(true);
        return f;
    }

    @Test
    void itemNeedsNameAndPositivePrice() {
        assertThatThrownBy(() -> service.addItem(10, itemForm(" ", "10", null)))
                .isInstanceOf(BusinessException.class).hasMessage("Item name and a valid price are required.");
        assertThatThrownBy(() -> service.addItem(10, itemForm("Tea", "0", null)))
                .isInstanceOf(BusinessException.class).hasMessage("Item name and a valid price are required.");
        assertThatThrownBy(() -> service.addItem(10, itemForm("Tea", null, null)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void itemCannotUseCategoryOfAnotherRestaurant() {
        when(restaurants.getReferenceById(10)).thenReturn(mine);
        when(categories.findByIdAndRestaurantId(77, 10)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.addItem(10, itemForm("Tea", "20", 77)))
                .isInstanceOf(BusinessException.class).hasMessageContaining("your own categories");
        verify(menuItems, never()).save(any());
    }

    @Test
    void itemUsedInPastOrdersCannotBeDeleted() {
        MenuItem m = TestFixtures.item(3, mine, "Tea", "20.00", true);
        when(menuItems.findByIdAndRestaurantId(3, 10)).thenReturn(Optional.of(m));
        when(orderItems.existsByItemId(3)).thenReturn(true);
        assertThatThrownBy(() -> service.deleteItem(10, 3))
                .isInstanceOf(BusinessException.class).hasMessageContaining("past orders");
        verify(menuItems, never()).delete(any());
    }

    @Test
    void itemCanBeEdited() {
        MenuItem m = TestFixtures.item(3, mine, "Tea", "20.00", true);
        when(menuItems.findByIdAndRestaurantId(3, 10)).thenReturn(Optional.of(m));
        service.updateItem(10, 3, itemForm("Masala Tea", "25.50", null));
        assertThat(m.getItemName()).isEqualTo("Masala Tea");
        assertThat(m.getPrice()).isEqualByComparingTo("25.50");
    }

    @Test
    void categoryWithItemsCannotBeDeleted() {
        Category c = new Category();
        c.setId(4);
        c.setRestaurant(mine);
        c.setCategoryName("Mains");
        when(categories.findByIdAndRestaurantId(4, 10)).thenReturn(Optional.of(c));
        when(menuItems.countByCategoryId(4)).thenReturn(3L);
        assertThatThrownBy(() -> service.deleteCategory(10, 4))
                .isInstanceOf(BusinessException.class).hasMessageContaining("3 menu items");
    }

    @Test
    void duplicateCategoryNameIsRejected() {
        when(categories.existsByRestaurantIdAndCategoryNameIgnoreCase(10, "Mains")).thenReturn(true);
        CategoryForm f = new CategoryForm();
        f.setCategoryName("Mains");
        assertThatThrownBy(() -> service.addCategory(10, f)).isInstanceOf(BusinessException.class)
                .hasMessageContaining("already exists");
    }
}
