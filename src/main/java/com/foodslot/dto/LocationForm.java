package com.foodslot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class LocationForm {

    @NotBlank(message = "Both fields are required.")
    @Size(max = 100, message = "Area name must be at most 100 characters.")
    private String locationName;

    @NotBlank(message = "Both fields are required.")
    @Size(max = 100, message = "City must be at most 100 characters.")
    private String city;

        public String getLocationName() { return locationName; }
    public void setLocationName(String locationName) { this.locationName = locationName; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
}
