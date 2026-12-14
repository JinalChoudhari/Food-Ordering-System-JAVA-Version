package com.foodslot.dto;

import java.util.List;

import com.foodslot.entity.FoodOrder;

/** An order with its line items (receipt / order details pages). */
public class OrderDetailView {

    private FoodOrder order;
    private List<OrderItemView> items;

    public OrderDetailView(FoodOrder order, List<OrderItemView> items) {
        this.order = order;
        this.items = items;
    }

        public FoodOrder getOrder() { return order; }
    public void setOrder(FoodOrder order) { this.order = order; }
    public List<OrderItemView> getItems() { return items; }
    public void setItems(List<OrderItemView> items) { this.items = items; }
}
