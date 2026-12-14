package com.foodslot.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class MenuItemForm {

    @NotBlank(message = "Item name and a valid price are required.")
    @Size(max = 150, message = "Item name must be at most 150 characters.")
    private String itemName;

    @Size(max = 2000, message = "Description must be at most 2000 characters.")
    private String description;

    @NotNull(message = "Item name and a valid price are required.")
    @DecimalMin(value = "0.01", message = "Item name and a valid price are required.")
    @DecimalMax(value = "999999.99", message = "Price must be below ₹10,00,000.")
    private BigDecimal price;

    private Integer categoryId;

    private boolean available = true;

        public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public Integer getCategoryId() { return categoryId; }
    public void setCategoryId(Integer categoryId) { this.categoryId = categoryId; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
}
