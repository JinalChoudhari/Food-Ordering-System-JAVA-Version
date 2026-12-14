package com.foodslot.dto;

import com.foodslot.entity.Restaurant;

/** Restaurant tile of the customer dashboard. */
public class RestaurantCard {

    private Restaurant restaurant;
    private long availableSlots;
    private String emoji;

    public RestaurantCard(Restaurant restaurant, long availableSlots, String emoji) {
        this.restaurant = restaurant;
        this.availableSlots = availableSlots;
        this.emoji = emoji;
    }

        public Restaurant getRestaurant() { return restaurant; }
    public void setRestaurant(Restaurant restaurant) { this.restaurant = restaurant; }
    public long getAvailableSlots() { return availableSlots; }
    public void setAvailableSlots(long availableSlots) { this.availableSlots = availableSlots; }
    public String getEmoji() { return emoji; }
    public void setEmoji(String emoji) { this.emoji = emoji; }
}
