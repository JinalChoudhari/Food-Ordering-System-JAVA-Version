package com.foodslot.dto;

import com.foodslot.entity.Restaurant;

public class RestaurantRow {

    private Restaurant restaurant;
    private long totalOrders;
    private long adminCount;

    public RestaurantRow(Restaurant restaurant, long totalOrders, long adminCount) {
        this.restaurant = restaurant;
        this.totalOrders = totalOrders;
        this.adminCount = adminCount;
    }

        public Restaurant getRestaurant() { return restaurant; }
    public void setRestaurant(Restaurant restaurant) { this.restaurant = restaurant; }
    public long getTotalOrders() { return totalOrders; }
    public void setTotalOrders(long totalOrders) { this.totalOrders = totalOrders; }
    public long getAdminCount() { return adminCount; }
    public void setAdminCount(long adminCount) { this.adminCount = adminCount; }
}
