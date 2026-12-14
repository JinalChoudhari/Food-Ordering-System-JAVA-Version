package com.foodslot.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.foodslot.dto.OrderRow;
import com.foodslot.dto.RestaurantDashboard;
import com.foodslot.dto.StatusCount;
import com.foodslot.dto.SystemDashboard;
import com.foodslot.dto.TopRestaurant;
import com.foodslot.entity.FoodOrder;
import com.foodslot.entity.OrderStatus;
import com.foodslot.repository.CustomerRepository;
import com.foodslot.repository.FoodOrderRepository;
import com.foodslot.repository.LocationRepository;
import com.foodslot.repository.OrderItemRepository;
import com.foodslot.repository.RestaurantRepository;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final FoodOrderRepository orders;
    private final OrderItemRepository orderItems;
    private final RestaurantRepository restaurants;
    private final CustomerRepository customers;
    private final LocationRepository locations;
    private final OrderQueryService orderQuery;
    private final Clock clock;

    public DashboardService(FoodOrderRepository orders, OrderItemRepository orderItems,
                            RestaurantRepository restaurants, CustomerRepository customers,
                            LocationRepository locations, OrderQueryService orderQuery, Clock clock) {
        this.orders = orders;
        this.orderItems = orderItems;
        this.restaurants = restaurants;
        this.customers = customers;
        this.locations = locations;
        this.orderQuery = orderQuery;
        this.clock = clock;
    }

    public RestaurantDashboard forRestaurant(Integer restaurantId) {
        LocalDate today = LocalDate.now(clock);
        RestaurantDashboard d = new RestaurantDashboard();
        d.setToday(today);
        d.setOrdersToday(orders.countForRestaurantOnDate(restaurantId, today, OrderStatus.CANCELLED));
        d.setPending(orders.countByRestaurantIdAndStatus(restaurantId, OrderStatus.PENDING));
        d.setInProgress(orders.countByRestaurantIdAndStatus(restaurantId, OrderStatus.CONFIRMED)
                + orders.countByRestaurantIdAndStatus(restaurantId, OrderStatus.PREPARING));
        BigDecimal revenue = orders.sumForRestaurantOnDate(restaurantId, today, OrderStatus.CANCELLED);
        d.setRevenueToday(revenue == null ? BigDecimal.ZERO : revenue);
        d.setOrders(orderQuery.todayForRestaurant(restaurantId));
        return d;
    }

    public SystemDashboard forSystem() {
        LocalDate today = LocalDate.now(clock);
        SystemDashboard d = new SystemDashboard();
        d.setTotalRestaurants(restaurants.count());
        d.setTotalCustomers(customers.count());
        d.setTotalLocations(locations.count());
        d.setTotalOrders(orders.countAllExcept(OrderStatus.CANCELLED));
        BigDecimal revenue = orders.sumAllExcept(OrderStatus.CANCELLED);
        d.setTotalRevenue(revenue == null ? BigDecimal.ZERO : revenue);
        d.setOrdersToday(orders.countOnDateExcept(today, OrderStatus.CANCELLED));
        d.setPendingOrders(orders.countByStatus(OrderStatus.PENDING));

        // orders by status (every status is shown, even with 0)
        Map<OrderStatus, Long> byStatus = new EnumMap<>(OrderStatus.class);
        for (Object[] row : orders.countGroupedByStatus()) {
            byStatus.put((OrderStatus) row[0], (Long) row[1]);
        }
        List<StatusCount> counts = new ArrayList<>();
        for (OrderStatus s : OrderStatus.values()) counts.add(new StatusCount(s, byStatus.getOrDefault(s, 0L)));
        d.setStatusCounts(counts);

        // top restaurants by order count (bar widths relative to the best one)
        List<Object[]> top = orders.topRestaurants(OrderStatus.CANCELLED, PageRequest.of(0, 5));
        long max = top.stream().mapToLong(r -> (Long) r[1]).max().orElse(0L);
        List<TopRestaurant> topList = new ArrayList<>();
        for (Object[] r : top) {
            long count = (Long) r[1];
            BigDecimal rev = r[2] == null ? BigDecimal.ZERO : (BigDecimal) r[2];
            topList.add(new TopRestaurant((String) r[0], count, rev, max > 0 ? (int) (count * 100 / max) : 0));
        }
        d.setTopRestaurants(topList);

        // last 10 orders
        List<FoodOrder> recent = orders.findRecent(PageRequest.of(0, 10));
        List<OrderRow> rows = new ArrayList<>();
        for (FoodOrder o : recent) rows.add(OrderRow.of(o, 0));
        d.setRecentOrders(rows);
        return d;
    }
}
