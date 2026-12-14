package com.foodslot.dto;

import com.foodslot.entity.OrderStatus;

public class StatusCount {

    private OrderStatus status;
    private long count;

    public StatusCount(OrderStatus status, long count) {
        this.status = status;
        this.count = count;
    }

        public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public long getCount() { return count; }
    public void setCount(long count) { this.count = count; }
}
