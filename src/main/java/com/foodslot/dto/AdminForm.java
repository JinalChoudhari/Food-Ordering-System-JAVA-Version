package com.foodslot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Restaurant admin account form (password is optional when editing). */
public class AdminForm {

    @NotBlank(message = "All fields are required.")
    @Size(max = 100, message = "Full name must be at most 100 characters.")
    private String fullName;

    @NotBlank(message = "All fields are required.")
    @Size(max = 100, message = "Email must be at most 100 characters.")
    private String email;

    @Size(max = 72, message = "Password must be at most 72 characters.")
    private String password;

    @NotNull(message = "All fields are required.")
    private Integer restaurantId;

        public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public Integer getRestaurantId() { return restaurantId; }
    public void setRestaurantId(Integer restaurantId) { this.restaurantId = restaurantId; }
}
