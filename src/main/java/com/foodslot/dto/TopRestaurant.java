package com.foodslot.dto;

import java.math.BigDecimal;

public class TopRestaurant {

    private String name;
    private long orders;
    private BigDecimal revenue;
    private int percent;

    public TopRestaurant(String name, long orders, BigDecimal revenue, int percent) {
        this.name = name;
        this.orders = orders;
        this.revenue = revenue;
        this.percent = percent;
    }

        public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public long getOrders() { return orders; }
    public void setOrders(long orders) { this.orders = orders; }
    public BigDecimal getRevenue() { return revenue; }
    public void setRevenue(BigDecimal revenue) { this.revenue = revenue; }
    public int getPercent() { return percent; }
    public void setPercent(int percent) { this.percent = percent; }
}
