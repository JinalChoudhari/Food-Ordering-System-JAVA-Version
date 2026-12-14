package com.foodslot.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/** JSON body of the restaurant admin status update: {"order_id": 12, "status": "confirmed"}. */
public class StatusUpdateRequest {

    @JsonProperty("order_id")
    private Integer orderId;

    private String status;

        public Integer getOrderId() { return orderId; }
    public void setOrderId(Integer orderId) { this.orderId = orderId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
