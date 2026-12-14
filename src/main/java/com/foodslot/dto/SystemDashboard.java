package com.foodslot.dto;

import java.math.BigDecimal;
import java.util.List;

/** Platform-wide statistics for the system admin dashboard. */
public class SystemDashboard {

    private long totalRestaurants;
    private long totalCustomers;
    private long totalOrders;
    private long totalLocations;
    private BigDecimal totalRevenue;
    private long ordersToday;
    private long pendingOrders;
    private List<StatusCount> statusCounts;
    private List<TopRestaurant> topRestaurants;
    private List<OrderRow> recentOrders;

        public long getTotalRestaurants() { return totalRestaurants; }
    public void setTotalRestaurants(long totalRestaurants) { this.totalRestaurants = totalRestaurants; }
    public long getTotalCustomers() { return totalCustomers; }
    public void setTotalCustomers(long totalCustomers) { this.totalCustomers = totalCustomers; }
    public long getTotalOrders() { return totalOrders; }
    public void setTotalOrders(long totalOrders) { this.totalOrders = totalOrders; }
    public long getTotalLocations() { return totalLocations; }
    public void setTotalLocations(long totalLocations) { this.totalLocations = totalLocations; }
    public BigDecimal getTotalRevenue() { return totalRevenue; }
    public void setTotalRevenue(BigDecimal totalRevenue) { this.totalRevenue = totalRevenue; }
    public long getOrdersToday() { return ordersToday; }
    public void setOrdersToday(long ordersToday) { this.ordersToday = ordersToday; }
    public long getPendingOrders() { return pendingOrders; }
    public void setPendingOrders(long pendingOrders) { this.pendingOrders = pendingOrders; }
    public List<StatusCount> getStatusCounts() { return statusCounts; }
    public void setStatusCounts(List<StatusCount> statusCounts) { this.statusCounts = statusCounts; }
    public List<TopRestaurant> getTopRestaurants() { return topRestaurants; }
    public void setTopRestaurants(List<TopRestaurant> topRestaurants) { this.topRestaurants = topRestaurants; }
    public List<OrderRow> getRecentOrders() { return recentOrders; }
    public void setRecentOrders(List<OrderRow> recentOrders) { this.recentOrders = recentOrders; }
}
