package com.foodslot.dto;

import java.math.BigDecimal;

import com.foodslot.entity.Customer;

public class CustomerRow {

    private Customer customer;
    private long totalOrders;
    private BigDecimal totalSpent;

    public CustomerRow(Customer customer, long totalOrders, BigDecimal totalSpent) {
        this.customer = customer;
        this.totalOrders = totalOrders;
        this.totalSpent = totalSpent == null ? BigDecimal.ZERO : totalSpent;
    }

        public Customer getCustomer() { return customer; }
    public void setCustomer(Customer customer) { this.customer = customer; }
    public long getTotalOrders() { return totalOrders; }
    public void setTotalOrders(long totalOrders) { this.totalOrders = totalOrders; }
    public BigDecimal getTotalSpent() { return totalSpent; }
    public void setTotalSpent(BigDecimal totalSpent) { this.totalSpent = totalSpent; }
}
