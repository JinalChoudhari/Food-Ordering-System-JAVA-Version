package com.foodslot.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Today's overview for a restaurant admin. */
public class RestaurantDashboard {

    private LocalDate today;
    private long ordersToday;
    private long pending;
    private long inProgress;
    private BigDecimal revenueToday;
    private List<OrderRow> orders;

        public LocalDate getToday() { return today; }
    public void setToday(LocalDate today) { this.today = today; }
    public long getOrdersToday() { return ordersToday; }
    public void setOrdersToday(long ordersToday) { this.ordersToday = ordersToday; }
    public long getPending() { return pending; }
    public void setPending(long pending) { this.pending = pending; }
    public long getInProgress() { return inProgress; }
    public void setInProgress(long inProgress) { this.inProgress = inProgress; }
    public BigDecimal getRevenueToday() { return revenueToday; }
    public void setRevenueToday(BigDecimal revenueToday) { this.revenueToday = revenueToday; }
    public List<OrderRow> getOrders() { return orders; }
    public void setOrders(List<OrderRow> orders) { this.orders = orders; }
}
