package com.foodslot.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.foodslot.entity.SystemAdmin;
import com.foodslot.repository.SystemAdminRepository;

@Service
public class SystemAdminUserDetailsService implements UserDetailsService {

    private final SystemAdminRepository admins;

    public SystemAdminUserDetailsService(SystemAdminRepository admins) {
        this.admins = admins;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        SystemAdmin a = admins.findByEmailIgnoreCase(email == null ? "" : email.trim())
                .orElseThrow(() -> new UsernameNotFoundException("No system admin account"));
        return new FoodSlotPrincipal(a.getId(), a.getEmail(), a.getPassword(), a.getFullName(),
                null, null, FoodSlotPrincipal.Role.SYSTEM_ADMIN);
    }
}
