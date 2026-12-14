package com.foodslot.entity;

/**
 * Order lifecycle. DB values are the lowercase ENUM values of orders.status.
 */
public enum OrderStatus {
    PENDING("pending", "Pending", "⏳", "Waiting for restaurant confirmation"),
    CONFIRMED("confirmed", "Confirmed", "✅", "Restaurant has confirmed your order"),
    PREPARING("preparing", "Preparing", "👨‍🍳", "Your food is being prepared"),
    READY("ready", "Ready", "🔔", "Your order is ready for pickup"),
    COMPLETED("completed", "Completed", "🎉", "Order completed — enjoy your meal!"),
    CANCELLED("cancelled", "Cancelled", "❌", "This order was cancelled");

    private final String dbValue;
    private final String label;
    private final String icon;
    private final String description;

    OrderStatus(String dbValue, String label, String icon, String description) {
        this.dbValue = dbValue;
        this.label = label;
        this.icon = icon;
        this.description = description;
    }

    public String getDbValue() { return dbValue; }
    public String getLabel() { return label; }
    public String getIcon() { return icon; }
    public String getDescription() { return description; }

    /** CSS class used by all portals, e.g. status-pending. */
    public String getCssClass() { return "status-" + dbValue; }

    /** Completed and cancelled orders can no longer be changed. */
    public boolean isFinal() { return this == COMPLETED || this == CANCELLED; }

    /** Same as isFinal(); template-friendly name (${status.closed}). */
    public boolean isClosed() { return isFinal(); }

    public static OrderStatus fromDb(String value) {
        if (value == null) return null;
        for (OrderStatus s : values()) {
            if (s.dbValue.equalsIgnoreCase(value.trim())) return s;
        }
        return null;
    }
}
