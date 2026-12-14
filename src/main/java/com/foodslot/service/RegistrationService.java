package com.foodslot.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.foodslot.dto.RegisterForm;
import com.foodslot.entity.Customer;
import com.foodslot.entity.Location;
import com.foodslot.exception.BusinessException;
import com.foodslot.repository.CustomerRepository;
import com.foodslot.repository.LocationRepository;
import com.foodslot.util.Validators;

/** Customer registration (port of user/register.php). */
@Service
public class RegistrationService {

    private final CustomerRepository customers;
    private final LocationRepository locations;
    private final PasswordEncoder encoder;

    public RegistrationService(CustomerRepository customers, LocationRepository locations, PasswordEncoder encoder) {
        this.customers = customers;
        this.locations = locations;
        this.encoder = encoder;
    }

    /** Validates in the same order and with the same messages as the PHP version. */
    @Transactional
    public Customer register(RegisterForm f) {
        String fullName = f.getFullName() == null ? "" : f.getFullName().trim();
        String email = f.getEmail() == null ? "" : f.getEmail().trim().toLowerCase();
        String password = f.getPassword() == null ? "" : f.getPassword();
        String phone = Validators.trimToNull(f.getPhone());

        if (fullName.isEmpty() || email.isEmpty() || password.isEmpty()) {
            throw new BusinessException("Please fill in all required fields.");
        }
        if (!password.equals(f.getConfirmPassword())) {
            throw new BusinessException("Passwords do not match.");
        }
        if (!Validators.isStrongPassword(password)) {
            throw new BusinessException("Password must be at least 6 characters.");
        }
        if (!Validators.isEmail(email)) {
            throw new BusinessException("Please enter a valid email address.");
        }
        if (phone != null) {
            if (!Validators.isPhone(phone)) {
                throw new BusinessException("Please enter a valid 10-digit Indian mobile number.");
            }
            phone = phone.replaceAll("\\s+", "");
        }
        if (customers.existsByEmailIgnoreCase(email)) {
            throw BusinessException.conflict("An account with this email already exists.");
        }

        Location location = null;
        if (f.getLocationId() != null && f.getLocationId() > 0) {
            location = locations.findById(f.getLocationId())
                    .orElseThrow(() -> new BusinessException("Please select a valid location."));
        }

        Customer c = new Customer();
        c.setFullName(fullName);
        c.setEmail(email);
        c.setPhone(phone);
        c.setLocation(location);
        c.setPassword(encoder.encode(password));
        try {
            return customers.saveAndFlush(c);
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            // two simultaneous registrations with the same email - the unique index decides
            throw BusinessException.conflict("An account with this email already exists.");
        }
    }
}
