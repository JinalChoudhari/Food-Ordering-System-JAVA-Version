package com.foodslot.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import com.foodslot.entity.FoodOrder;
import com.foodslot.entity.OrderStatus;

/** Flat view of an order used by all order tables. */
public class OrderRow {

    private Integer orderId;
    private String reference;
    private String customerName;
    private String customerPhone;
    private String restaurantName;
    private String locationName;
    private LocalDate slotDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private long itemCount;
    private BigDecimal totalAmount;
    private OrderStatus status;
    private LocalDateTime placedAt;
    private String specialNotes;
    private boolean canCancel;

    public static OrderRow of(FoodOrder o, long itemCount) {
        OrderRow r = new OrderRow();
        r.orderId = o.getId();
        r.reference = o.getReference();
        r.customerName = o.getCustomer().getFullName();
        r.customerPhone = o.getCustomer().getPhone();
        r.restaurantName = o.getRestaurant().getName();
        r.locationName = o.getLocation().getLocationName();
        r.slotDate = o.getSlot().getSlotDate();
        r.startTime = o.getSlot().getStartTime();
        r.endTime = o.getSlot().getEndTime();
        r.itemCount = itemCount;
        r.totalAmount = o.getTotalAmount();
        r.status = o.getStatus();
        r.placedAt = o.getPlacedAt();
        r.specialNotes = o.getSpecialNotes();
        return r;
    }

        public Integer getOrderId() { return orderId; }
    public void setOrderId(Integer orderId) { this.orderId = orderId; }
    public String getReference() { return reference; }
    public void setReference(String reference) { this.reference = reference; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getCustomerPhone() { return customerPhone; }
    public void setCustomerPhone(String customerPhone) { this.customerPhone = customerPhone; }
    public String getRestaurantName() { return restaurantName; }
    public void setRestaurantName(String restaurantName) { this.restaurantName = restaurantName; }
    public String getLocationName() { return locationName; }
    public void setLocationName(String locationName) { this.locationName = locationName; }
    public LocalDate getSlotDate() { return slotDate; }
    public void setSlotDate(LocalDate slotDate) { this.slotDate = slotDate; }
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
    public long getItemCount() { return itemCount; }
    public void setItemCount(long itemCount) { this.itemCount = itemCount; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public LocalDateTime getPlacedAt() { return placedAt; }
    public void setPlacedAt(LocalDateTime placedAt) { this.placedAt = placedAt; }
    public String getSpecialNotes() { return specialNotes; }
    public void setSpecialNotes(String specialNotes) { this.specialNotes = specialNotes; }
    public boolean isCanCancel() { return canCancel; }
    public void setCanCancel(boolean canCancel) { this.canCancel = canCancel; }
}
