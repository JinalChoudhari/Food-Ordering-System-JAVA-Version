package com.foodslot.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.foodslot.entity.RestaurantAdmin;
import com.foodslot.repository.RestaurantAdminRepository;

/** Restaurant admins are bound to exactly one restaurant; its id is part of the principal. */
@Service
public class RestaurantAdminUserDetailsService implements UserDetailsService {

    private final RestaurantAdminRepository admins;

    public RestaurantAdminUserDetailsService(RestaurantAdminRepository admins) {
        this.admins = admins;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        RestaurantAdmin a = admins.findByEmailWithRestaurant(email == null ? "" : email.trim())
                .orElseThrow(() -> new UsernameNotFoundException("No restaurant admin account"));
        return new FoodSlotPrincipal(a.getId(), a.getEmail(), a.getPassword(), a.getFullName(),
                a.getRestaurant().getId(), a.getRestaurant().getName(), FoodSlotPrincipal.Role.RESTAURANT_ADMIN);
    }
}
