package com.foodslot.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.foodslot.config.AppProperties;
import com.foodslot.dto.OrderDetailView;
import com.foodslot.dto.OrderItemView;
import com.foodslot.dto.OrderRow;
import com.foodslot.dto.PlaceOrderRequest;
import com.foodslot.dto.PlacedOrder;
import com.foodslot.entity.Customer;
import com.foodslot.entity.FoodOrder;
import com.foodslot.entity.OrderItem;
import com.foodslot.entity.OrderStatus;
import com.foodslot.exception.BusinessException;
import com.foodslot.repository.CustomerRepository;
import com.foodslot.repository.FoodOrderRepository;
import com.foodslot.repository.OrderItemRepository;
import com.foodslot.validator.OrderValidator;
import com.foodslot.validator.OrderValidator.ValidatedItem;
import com.foodslot.validator.OrderValidator.ValidatedOrder;

/**
 * Customer-facing order operations: placement (the core of FoodSlot), cancellation, history and receipt.
 */
@Service
public class OrderService {

    private final CustomerRepository customers;
    private final FoodOrderRepository orders;
    private final OrderItemRepository orderItems;
    private final OrderValidator validator;
    private final RateLimiterService rateLimiter;
    private final AppProperties props;
    private final Clock clock;

    public OrderService(CustomerRepository customers, FoodOrderRepository orders, OrderItemRepository orderItems,
                        OrderValidator validator, RateLimiterService rateLimiter,
                        AppProperties props, Clock clock) {
        this.customers = customers;
        this.orders = orders;
        this.orderItems = orderItems;
        this.validator = validator;
        this.rateLimiter = rateLimiter;
        this.props = props;
        this.clock = clock;
    }

    /**
     * Places an order atomically.
     *
     * <ol>
     *   <li>lock the customer row (serialises that customer's own orders → exact rate limit + no double-submit)</li>
     *   <li>order rate limit (5 per 10 minutes)</li>
     *   <li>restaurant → slot (row lock + capacity) → items (DB prices) → duplicate check</li>
     *   <li>insert order and order items</li>
     * </ol>
     * Any {@link BusinessException} rolls the whole transaction back and releases the locks, so two
     * customers can never both take the last position of a slot.
     */
    @Transactional
    public PlacedOrder placeOrder(Integer userId, PlaceOrderRequest request) {
        if (request == null) {
            throw new BusinessException("Invalid request payload.");
        }
        Integer restaurantId = request.getRestaurantId();
        Integer locationId = request.getLocationId();
        Integer slotId = request.getSlotId();
        if (restaurantId == null || restaurantId <= 0 || locationId == null || locationId <= 0
                || slotId == null || slotId <= 0) {
            throw new BusinessException("Missing required fields.");
        }

        // 1. authenticated customer (locked: lock order is always customer → slot)
        Customer customer = customers.findByIdForUpdate(userId)
                .orElseThrow(() -> new BusinessException("Customer account not found. Please log in again."));

        // 2. order rate limit
        RateLimiterService.OrderRate rate = rateLimiter.checkOrderRate(userId);
        if (!rate.allowed()) {
            throw BusinessException.tooManyRequests("You have placed " + rate.count() + " orders in the last "
                    + rate.windowMinutes() + " minutes (limit " + rate.limit()
                    + "). Please wait a few minutes before placing another order.");
        }

        // 3-8. validation pipeline incl. slot row lock and capacity check
        ValidatedOrder v = validator.validateAll(userId, restaurantId, locationId, slotId, request.getItems());

        // 9-10. persist (total calculated on the server)
        FoodOrder order = new FoodOrder();
        order.setCustomer(customer);
        order.setRestaurant(v.restaurant());
        order.setSlot(v.slot());
        order.setLocation(v.restaurant().getLocation());
        order.setTotalAmount(v.total());
        order.setStatus(OrderStatus.PENDING);
        String notes = request.getNotes() == null ? "" : request.getNotes().trim();
        order.setSpecialNotes(notes.length() > 2000 ? notes.substring(0, 2000) : notes);
        order.setPlacedAt(LocalDateTime.now(clock));

        for (ValidatedItem vi : v.items()) {
            OrderItem line = new OrderItem();
            line.setItem(vi.item());
            line.setQuantity(vi.quantity());
            line.setUnitPrice(vi.unitPrice());
            order.addItem(line);
        }

        FoodOrder saved = orders.saveAndFlush(order);
        if (saved.getId() == null) {
            throw new BusinessException("Failed to create order. Please try again.");
        }
        return new PlacedOrder(saved.getId(), saved.getTotalAmount());
    }

    /**
     * Customer cancellation: own order, still pending, and not within the cut-off before the slot starts.
     * Cancelling frees the position in the slot (capacity counts non-cancelled orders only).
     */
    @Transactional
    public void cancelByCustomer(Integer userId, Integer orderId) {
        if (orderId == null || orderId <= 0) {
            throw new BusinessException("Missing order ID.");
        }
        FoodOrder order = orders.findByIdForUpdate(orderId)
                .filter(o -> o.getCustomer().getId().equals(userId))
                .orElseThrow(() -> BusinessException.notFound("Order not found."));

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new BusinessException("Only pending orders can be cancelled. Contact the restaurant for other statuses.");
        }
        LocalDateTime cutoff = order.getSlot().getStartDateTime().minusMinutes(props.getCancelCutoffMinutes());
        if (!LocalDateTime.now(clock).isBefore(cutoff)) {
            throw new BusinessException("Cancellation is not allowed within " + props.getCancelCutoffMinutes()
                    + " minutes of the time slot.");
        }
        order.setStatus(OrderStatus.CANCELLED);
        orders.save(order);
    }

    /** "My Orders" - newest first, with the cancel flag computed by the same rule as cancelByCustomer. */
    @Transactional(readOnly = true)
    public List<OrderRow> customerOrders(Integer userId) {
        List<FoodOrder> list = orders.findByCustomerWithDetails(userId);
        Map<Integer, Long> counts = itemCounts(list);
        LocalDateTime now = LocalDateTime.now(clock);
        List<OrderRow> rows = new ArrayList<>();
        for (FoodOrder o : list) {
            OrderRow row = OrderRow.of(o, counts.getOrDefault(o.getId(), 0L));
            LocalDateTime cutoff = o.getSlot().getStartDateTime().minusMinutes(props.getCancelCutoffMinutes());
            row.setCanCancel(o.getStatus() == OrderStatus.PENDING && now.isBefore(cutoff));
            rows.add(row);
        }
        return rows;
    }

    /** Receipt / confirmation page data; only the owner can see an order. */
    @Transactional(readOnly = true)
    public OrderDetailView receipt(Integer userId, Integer orderId) {
        FoodOrder order = orders.findForCustomer(orderId, userId)
                .orElseThrow(() -> BusinessException.notFound("Order not found."));
        return new OrderDetailView(order, lines(orderId));
    }

    List<OrderItemView> lines(Integer orderId) {
        return orderItems.findByOrderIdWithItem(orderId).stream()
                .map(oi -> new OrderItemView(oi.getItem().getItemName(), oi.getQuantity(),
                        oi.getUnitPrice(), oi.getSubtotal()))
                .collect(Collectors.toList());
    }

    private Map<Integer, Long> itemCounts(List<FoodOrder> list) {
        if (list.isEmpty()) return Map.of();
        List<Integer> ids = list.stream().map(FoodOrder::getId).collect(Collectors.toList());
        return orderItems.countByOrderIds(ids).stream()
                .collect(Collectors.toMap(r -> (Integer) r[0], r -> (Long) r[1]));
    }
}
