package com.foodslot.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/** One cart line. Any unit_price sent by the browser is ignored - the server reads the price from the database. */
public class OrderItemRequest {

    @JsonProperty("item_id")
    private Integer itemId;

    private Integer quantity;

    public OrderItemRequest() { }

    public OrderItemRequest(Integer itemId, Integer quantity) {
        this.itemId = itemId;
        this.quantity = quantity;
    }

        public Integer getItemId() { return itemId; }
    public void setItemId(Integer itemId) { this.itemId = itemId; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
}
