package com.foodslot.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/** JSON body of cancel-order: {"order_id": 12}. */
public class IdRequest {

    @JsonProperty("order_id")
    private Integer orderId;

        public Integer getOrderId() { return orderId; }
    public void setOrderId(Integer orderId) { this.orderId = orderId; }
}
