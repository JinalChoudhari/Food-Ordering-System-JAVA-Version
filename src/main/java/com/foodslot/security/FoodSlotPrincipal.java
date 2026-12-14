package com.foodslot.security;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/** Logged-in user of any of the three portals. */
public class FoodSlotPrincipal implements UserDetails, CredentialsContainer {

    private static final long serialVersionUID = 1L;

    public enum Role { CUSTOMER, RESTAURANT_ADMIN, SYSTEM_ADMIN }

    private final Integer id;
    private final String email;
    private String password;
    private final String displayName;
    private final Integer restaurantId;      // restaurant admins only
    private final String restaurantName;     // restaurant admins only
    private final Role role;

    public FoodSlotPrincipal(Integer id, String email, String password, String displayName,
                             Integer restaurantId, String restaurantName, Role role) {
        this.id = id;
        this.email = email;
        this.password = password;
        this.displayName = displayName;
        this.restaurantId = restaurantId;
        this.restaurantName = restaurantName;
        this.role = role;
    }

    public Integer getId() { return id; }
    public String getDisplayName() { return displayName; }
    public Integer getRestaurantId() { return restaurantId; }
    public String getRestaurantName() { return restaurantName; }
    public Role getRole() { return role; }

    @Override public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }
    @Override public String getPassword() { return password; }
    @Override public String getUsername() { return email; }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return true; }

    /** The password hash is not kept in the session after a successful login. */
    @Override public void eraseCredentials() { this.password = null; }
}
