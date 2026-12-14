package com.foodslot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class RestaurantForm {

    @NotBlank(message = "Restaurant name and location are required.")
    @Size(max = 150, message = "Restaurant name must be at most 150 characters.")
    private String name;

    @Size(max = 2000, message = "Description must be at most 2000 characters.")
    private String description;

    @NotNull(message = "Restaurant name and location are required.")
    private Integer locationId;

    @Size(max = 15, message = "Phone number is too long.")
    private String contactPhone;

    @Size(max = 100, message = "Email must be at most 100 characters.")
    private String email;

        public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getLocationId() { return locationId; }
    public void setLocationId(Integer locationId) { this.locationId = locationId; }
    public String getContactPhone() { return contactPhone; }
    public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}
