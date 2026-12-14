package com.foodslot.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** Business rules and scheduler settings (prefix foodslot.*). Defaults are the original PHP values. */
@Component
@ConfigurationProperties(prefix = "foodslot")
public class AppProperties {

    private String timezone = "Asia/Kolkata";
    private int loginMaxAttempts = 5;
    private int loginLockoutMinutes = 15;
    private int orderMaxPerWindow = 5;
    private int orderWindowMinutes = 10;
    private int maxDistinctItems = 20;
    private int maxItemQuantity = 50;
    private int cancelCutoffMinutes = 30;
    private boolean cleanupEnabled = true;
    private String cleanupCron = "0 0 * * * *";
    private int staleOrderHours = 2;

        public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }
    public int getLoginMaxAttempts() { return loginMaxAttempts; }
    public void setLoginMaxAttempts(int loginMaxAttempts) { this.loginMaxAttempts = loginMaxAttempts; }
    public int getLoginLockoutMinutes() { return loginLockoutMinutes; }
    public void setLoginLockoutMinutes(int loginLockoutMinutes) { this.loginLockoutMinutes = loginLockoutMinutes; }
    public int getOrderMaxPerWindow() { return orderMaxPerWindow; }
    public void setOrderMaxPerWindow(int orderMaxPerWindow) { this.orderMaxPerWindow = orderMaxPerWindow; }
    public int getOrderWindowMinutes() { return orderWindowMinutes; }
    public void setOrderWindowMinutes(int orderWindowMinutes) { this.orderWindowMinutes = orderWindowMinutes; }
    public int getMaxDistinctItems() { return maxDistinctItems; }
    public void setMaxDistinctItems(int maxDistinctItems) { this.maxDistinctItems = maxDistinctItems; }
    public int getMaxItemQuantity() { return maxItemQuantity; }
    public void setMaxItemQuantity(int maxItemQuantity) { this.maxItemQuantity = maxItemQuantity; }
    public int getCancelCutoffMinutes() { return cancelCutoffMinutes; }
    public void setCancelCutoffMinutes(int cancelCutoffMinutes) { this.cancelCutoffMinutes = cancelCutoffMinutes; }
    public boolean isCleanupEnabled() { return cleanupEnabled; }
    public void setCleanupEnabled(boolean cleanupEnabled) { this.cleanupEnabled = cleanupEnabled; }
    public String getCleanupCron() { return cleanupCron; }
    public void setCleanupCron(String cleanupCron) { this.cleanupCron = cleanupCron; }
    public int getStaleOrderHours() { return staleOrderHours; }
    public void setStaleOrderHours(int staleOrderHours) { this.staleOrderHours = staleOrderHours; }
}
