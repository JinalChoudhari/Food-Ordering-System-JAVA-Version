package com.foodslot.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.foodslot.dto.OrderDetailView;
import com.foodslot.dto.OrderItemView;
import com.foodslot.dto.OrderRow;
import com.foodslot.entity.FoodOrder;
import com.foodslot.entity.OrderStatus;
import com.foodslot.exception.BusinessException;
import com.foodslot.repository.FoodOrderRepository;
import com.foodslot.repository.OrderItemRepository;

import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;

/** Order lists and details for the restaurant admin and system admin portals. */
@Service
@Transactional(readOnly = true)
public class OrderQueryService {

    /** Same cap as the PHP system admin page (LIMIT 200). */
    public static final int SYSTEM_LIST_LIMIT = 200;

    private final FoodOrderRepository orders;
    private final OrderItemRepository orderItems;
    private final Clock clock;

    public OrderQueryService(FoodOrderRepository orders, OrderItemRepository orderItems, Clock clock) {
        this.orders = orders;
        this.orderItems = orderItems;
        this.clock = clock;
    }

    /** Restaurant dashboard: today's orders - by status order, then slot start, then placement time. */
    public List<OrderRow> todayForRestaurant(Integer restaurantId) {
        List<FoodOrder> list = new ArrayList<>(orders.findForRestaurantOnDate(restaurantId, LocalDate.now(clock)));
        list.sort(Comparator.<FoodOrder>comparingInt(o -> o.getStatus().ordinal())
                .thenComparing(o -> o.getSlot().getStartTime())
                .thenComparing(FoodOrder::getPlacedAt));
        return toRows(list);
    }

    /**
     * Restaurant "All Orders": optional status and date filter.
     * Without a date filter the last 7 days and everything after are shown (original behaviour).
     */
    public List<OrderRow> forRestaurant(Integer restaurantId, OrderStatus status, LocalDate date) {
        LocalDate from = date == null ? LocalDate.now(clock).minusDays(7) : null;
        List<FoodOrder> list = new ArrayList<>(orders.findAll(filter(restaurantId, status, date, from)));
        list.sort(Comparator.<FoodOrder, LocalDate>comparing(o -> o.getSlot().getSlotDate()).reversed()
                .thenComparing(o -> o.getSlot().getStartTime())
                .thenComparing(FoodOrder::getPlacedAt));
        return toRows(list);
    }

    /** System admin "All Orders": newest first, max 200 rows. */
    public List<OrderRow> forSystem(OrderStatus status, LocalDate date, Integer restaurantId) {
        List<FoodOrder> list = orders.findAll(filter(restaurantId, status, date, null),
                PageRequest.of(0, SYSTEM_LIST_LIMIT, Sort.by(Sort.Direction.DESC, "placedAt", "id"))).getContent();
        return toRows(list);
    }

    /** Order with its lines; restaurantId restricts access for restaurant admins (null = system admin). */
    public OrderDetailView detail(Integer orderId, Integer restaurantIdOrNull) {
        FoodOrder order = orders.findDetailById(orderId)
                .filter(o -> restaurantIdOrNull == null || o.getRestaurant().getId().equals(restaurantIdOrNull))
                .orElseThrow(() -> BusinessException.notFound("Order not found."));
        return new OrderDetailView(order, lines(orderId));
    }

    /** Items of one order (AJAX expand row); restricted to the admin's own restaurant. */
    public List<OrderItemView> itemsForRestaurant(Integer orderId, Integer restaurantId) {
        return detail(orderId, restaurantId).getItems();
    }

    private List<OrderItemView> lines(Integer orderId) {
        return orderItems.findByOrderIdWithItem(orderId).stream()
                .map(oi -> new OrderItemView(oi.getItem().getItemName(), oi.getQuantity(),
                        oi.getUnitPrice(), oi.getSubtotal()))
                .collect(Collectors.toList());
    }

    private List<OrderRow> toRows(List<FoodOrder> list) {
        Map<Integer, Long> counts = Map.of();
        if (!list.isEmpty()) {
            List<Integer> ids = list.stream().map(FoodOrder::getId).collect(Collectors.toList());
            counts = orderItems.countByOrderIds(ids).stream()
                    .collect(Collectors.toMap(r -> (Integer) r[0], r -> (Long) r[1]));
        }
        List<OrderRow> rows = new ArrayList<>();
        for (FoodOrder o : list) {
            rows.add(OrderRow.of(o, counts.getOrDefault(o.getId(), 0L)));
        }
        return rows;
    }

    private static Specification<FoodOrder> filter(Integer restaurantId, OrderStatus status,
                                                   LocalDate date, LocalDate from) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (restaurantId != null) p.add(cb.equal(root.get("restaurant").get("id"), restaurantId));
            if (status != null) p.add(cb.equal(root.get("status"), status));
            Path<LocalDate> slotDate = root.get("slot").get("slotDate");
            if (date != null) p.add(cb.equal(slotDate, date));
            if (from != null) p.add(cb.greaterThanOrEqualTo(slotDate, from));
            return cb.and(p.toArray(new Predicate[0]));
        };
    }
}
