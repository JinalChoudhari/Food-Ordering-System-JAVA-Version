package com.foodslot.dto;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

/** JSON body of POST /user/place-order (same field names as the PHP version). Prices are never accepted. */
public class PlaceOrderRequest {

    @JsonProperty("restaurant_id")
    private Integer restaurantId;

    @JsonProperty("location_id")
    private Integer locationId;

    @JsonProperty("slot_id")
    private Integer slotId;

    private String notes;

    private List<OrderItemRequest> items = new ArrayList<>();

        public Integer getRestaurantId() { return restaurantId; }
    public void setRestaurantId(Integer restaurantId) { this.restaurantId = restaurantId; }
    public Integer getLocationId() { return locationId; }
    public void setLocationId(Integer locationId) { this.locationId = locationId; }
    public Integer getSlotId() { return slotId; }
    public void setSlotId(Integer slotId) { this.slotId = slotId; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public List<OrderItemRequest> getItems() { return items; }
    public void setItems(List<OrderItemRequest> items) { this.items = items; }
}
