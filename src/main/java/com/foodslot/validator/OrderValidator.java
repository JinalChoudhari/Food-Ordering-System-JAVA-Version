package com.foodslot.validator;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.foodslot.config.AppProperties;
import com.foodslot.dto.OrderItemRequest;
import com.foodslot.entity.MenuItem;
import com.foodslot.entity.OrderStatus;
import com.foodslot.entity.Restaurant;
import com.foodslot.entity.TimeSlot;
import com.foodslot.exception.BusinessException;
import com.foodslot.repository.FoodOrderRepository;
import com.foodslot.repository.MenuItemRepository;
import com.foodslot.repository.RestaurantRepository;
import com.foodslot.repository.TimeSlotRepository;

/**
 * The order validation pipeline (port of includes/order_validator.php).
 *
 * <p>Every method throws {@link BusinessException} with the original user-facing message when a rule fails.
 * {@link #validateSlot} takes a database row lock and therefore MUST run inside the order transaction.</p>
 */
@Component
public class OrderValidator {

    public record ValidatedItem(MenuItem item, int quantity, BigDecimal unitPrice, BigDecimal subtotal) { }

    public record ValidatedItems(List<ValidatedItem> items, BigDecimal total) { }

    public record ValidatedSlot(TimeSlot slot, int remaining) { }

    public record ValidatedOrder(Restaurant restaurant, TimeSlot slot, int remaining,
                                 List<ValidatedItem> items, BigDecimal total) { }

    private final RestaurantRepository restaurants;
    private final TimeSlotRepository slots;
    private final FoodOrderRepository orders;
    private final MenuItemRepository menuItems;
    private final AppProperties props;
    private final Clock clock;

    public OrderValidator(RestaurantRepository restaurants, TimeSlotRepository slots,
                          FoodOrderRepository orders, MenuItemRepository menuItems,
                          AppProperties props, Clock clock) {
        this.restaurants = restaurants;
        this.slots = slots;
        this.orders = orders;
        this.menuItems = menuItems;
        this.props = props;
        this.clock = clock;
    }

    // ── 1. Restaurant exists, is active and serves the selected location ───────────
    public Restaurant validateRestaurant(Integer restaurantId, Integer locationId) {
        Restaurant restaurant = restaurants.findById(restaurantId)
                .orElseThrow(() -> new BusinessException("Restaurant not found."));
        if (!restaurant.isActive()) {
            throw new BusinessException("This restaurant is currently inactive and cannot accept orders.");
        }
        if (!restaurant.getLocation().getId().equals(locationId)) {
            throw new BusinessException("Restaurant does not serve the selected location.");
        }
        return restaurant;
    }

    // ── 2. Slot belongs to restaurant, is open, in the future and has capacity ─────
    //       The slot row is locked (SELECT ... FOR UPDATE) BEFORE the capacity is counted.
    public ValidatedSlot validateSlot(Integer slotId, Integer restaurantId) {
        TimeSlot slot = slots.findForUpdate(slotId, restaurantId)
                .orElseThrow(() -> new BusinessException("The selected time slot does not exist for this restaurant."));

        if (!slot.isAvailable()) {
            throw new BusinessException("This time slot has been closed by the restaurant. Please choose another.");
        }

        LocalDateTime now = LocalDateTime.now(clock);

        if (slot.getEndDateTime().isBefore(now)) {
            throw new BusinessException("This time slot has already passed. Please select a future slot.");
        }

        // Same-day check - ordering closes when the slot starts
        LocalDate today = now.toLocalDate();
        if (slot.getSlotDate().equals(today) && !now.isBefore(slot.getStartDateTime())) {
            throw new BusinessException("Ordering for this time slot has closed as it has already started.");
        }

        long booked = orders.countActiveBySlot(slot.getId(), OrderStatus.CANCELLED);
        int remaining = (slot.getMaxOrders() == null ? 0 : slot.getMaxOrders()) - (int) booked;
        if (remaining <= 0) {
            throw BusinessException.conflict("This time slot is fully booked. Please choose another slot.");
        }
        return new ValidatedSlot(slot, remaining);
    }

    // ── 3. Cart items exist, belong to the restaurant, are available; price comes from the DB ──
    public ValidatedItems validateItems(List<OrderItemRequest> requested, Integer restaurantId) {
        if (requested == null || requested.isEmpty()) {
            throw new BusinessException("Your cart is empty.");
        }

        // Merge repeated lines of the same item (the PHP version would have inserted duplicates).
        Map<Integer, Integer> quantities = new LinkedHashMap<>();
        for (OrderItemRequest line : requested) {
            Integer itemId = line == null ? null : line.getItemId();
            Integer qty = line == null ? null : line.getQuantity();
            if (itemId == null || itemId <= 0) {
                throw new BusinessException("Invalid item in cart.");
            }
            if (qty == null || qty <= 0 || qty > props.getMaxItemQuantity()) {
                throw new BusinessException("Item quantity must be between 1 and " + props.getMaxItemQuantity() + ".");
            }
            quantities.merge(itemId, qty, Integer::sum);
        }

        if (quantities.size() > props.getMaxDistinctItems()) {
            throw new BusinessException("You cannot order more than " + props.getMaxDistinctItems()
                    + " different items at once.");
        }

        Map<Integer, MenuItem> found = new LinkedHashMap<>();
        for (MenuItem m : menuItems.findByIdIn(quantities.keySet())) {
            found.put(m.getId(), m);
        }

        List<ValidatedItem> validated = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (Map.Entry<Integer, Integer> e : quantities.entrySet()) {
            int itemId = e.getKey();
            int qty = e.getValue();
            if (qty > props.getMaxItemQuantity()) {
                throw new BusinessException("Item quantity must be between 1 and " + props.getMaxItemQuantity() + ".");
            }

            MenuItem item = found.get(itemId);
            if (item == null) {
                throw new BusinessException("A cart item (ID " + itemId + ") no longer exists.");
            }
            if (!item.getRestaurant().getId().equals(restaurantId)) {
                throw new BusinessException("Cart contains items from a different restaurant. Please start a new order.");
            }
            if (!item.isAvailable()) {
                throw new BusinessException("\"" + item.getItemName()
                        + "\" is currently unavailable. Please remove it from your cart.");
            }

            // Server-side price - never trust the client
            BigDecimal unitPrice = item.getPrice().setScale(2, RoundingMode.HALF_UP);
            BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(qty));
            total = total.add(subtotal);
            validated.add(new ValidatedItem(item, qty, unitPrice, subtotal));
        }

        if (total.compareTo(BigDecimal.ONE) < 0) {
            throw new BusinessException("Order total must be at least ₹1.");
        }
        return new ValidatedItems(validated, total.setScale(2, RoundingMode.HALF_UP));
    }

    // ── 4. Same customer, same slot, same restaurant, not cancelled → duplicate ────
    public void checkDuplicateOrder(Integer userId, Integer slotId, Integer restaurantId) {
        List<Integer> dup = orders.findActiveDuplicateIds(userId, slotId, restaurantId, OrderStatus.CANCELLED);
        if (!dup.isEmpty()) {
            throw BusinessException.conflict("You already have an active order (#" + dup.get(0)
                    + ") for this slot at this restaurant.");
        }
    }

    // ── 5. Full pipeline (same order of checks as the PHP version) ─────────────────
    public ValidatedOrder validateAll(Integer userId, Integer restaurantId, Integer locationId,
                                      Integer slotId, List<OrderItemRequest> items) {
        Restaurant restaurant = validateRestaurant(restaurantId, locationId);
        ValidatedSlot slot = validateSlot(slotId, restaurantId);
        ValidatedItems validatedItems = validateItems(items, restaurantId);
        checkDuplicateOrder(userId, slotId, restaurantId);
        return new ValidatedOrder(restaurant, slot.slot(), slot.remaining(),
                validatedItems.items(), validatedItems.total());
    }
}
