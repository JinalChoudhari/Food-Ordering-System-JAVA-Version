package com.foodslot.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.foodslot.dto.RegisterForm;
import com.foodslot.entity.Customer;
import com.foodslot.exception.BusinessException;
import com.foodslot.repository.CustomerRepository;
import com.foodslot.repository.LocationRepository;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceTest {

    @Mock CustomerRepository customers;
    @Mock LocationRepository locations;

    PasswordEncoder encoder = new BCryptPasswordEncoder();
    RegistrationService service;

    @BeforeEach
    void setUp() {
        service = new RegistrationService(customers, locations, encoder);
    }

    private RegisterForm form() {
        RegisterForm f = new RegisterForm();
        f.setFullName("Asha Patil");
        f.setEmail("Asha@Example.com");
        f.setPhone("98765 43210");
        f.setPassword("secret1");
        f.setConfirmPassword("secret1");
        return f;
    }

    @Test
    void passwordIsHashedWithBcryptAndEmailNormalised() {
        when(customers.existsByEmailIgnoreCase("asha@example.com")).thenReturn(false);
        when(customers.saveAndFlush(any(Customer.class))).thenAnswer(inv -> inv.getArgument(0));

        Customer c = service.register(form());

        assertThat(c.getEmail()).isEqualTo("asha@example.com");
        assertThat(c.getPhone()).isEqualTo("9876543210");
        assertThat(c.getPassword()).isNotEqualTo("secret1").startsWith("$2");
        assertThat(encoder.matches("secret1", c.getPassword())).isTrue();
    }

    @Test
    void requiredFieldsAreChecked() {
        RegisterForm f = form();
        f.setFullName(" ");
        assertThatThrownBy(() -> service.register(f))
                .isInstanceOf(BusinessException.class).hasMessage("Please fill in all required fields.");
    }

    @Test
    void passwordsMustMatch() {
        RegisterForm f = form();
        f.setConfirmPassword("different");
        assertThatThrownBy(() -> service.register(f))
                .isInstanceOf(BusinessException.class).hasMessage("Passwords do not match.");
    }

    @Test
    void passwordMustHaveSixCharacters() {
        RegisterForm f = form();
        f.setPassword("12345");
        f.setConfirmPassword("12345");
        assertThatThrownBy(() -> service.register(f))
                .isInstanceOf(BusinessException.class).hasMessage("Password must be at least 6 characters.");
    }

    @Test
    void invalidEmailAndPhoneAreRejected() {
        RegisterForm badEmail = form();
        badEmail.setEmail("not-an-email");
        assertThatThrownBy(() -> service.register(badEmail)).isInstanceOf(BusinessException.class)
                .hasMessageContaining("valid email");

        RegisterForm badPhone = form();
        badPhone.setPhone("12345");
        assertThatThrownBy(() -> service.register(badPhone)).isInstanceOf(BusinessException.class)
                .hasMessageContaining("10-digit");
    }

    @Test
    void duplicateEmailIsRejected() {
        when(customers.existsByEmailIgnoreCase("asha@example.com")).thenReturn(true);
        assertThatThrownBy(() -> service.register(form()))
                .isInstanceOf(BusinessException.class).hasMessage("An account with this email already exists.");
        verify(customers, never()).saveAndFlush(any());
    }
}
