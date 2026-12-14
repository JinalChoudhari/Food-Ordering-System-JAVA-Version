package com.foodslot.dto;

import jakarta.validation.constraints.Size;

/** Customer registration form. Detailed checks (original message order) are in RegistrationService. */
public class RegisterForm {

    @Size(max = 100, message = "Full name must be at most 100 characters.")
    private String fullName;

    @Size(max = 100, message = "Email must be at most 100 characters.")
    private String email;

    @Size(max = 15, message = "Phone number is too long.")
    private String phone;

    private Integer locationId;

    @Size(max = 72, message = "Password must be at most 72 characters.")
    private String password;

    private String confirmPassword;

        public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public Integer getLocationId() { return locationId; }
    public void setLocationId(Integer locationId) { this.locationId = locationId; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
}
