package com.foodslot.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.foodslot.entity.SystemAdmin;

public interface SystemAdminRepository extends JpaRepository<SystemAdmin, Integer> {

    Optional<SystemAdmin> findByEmailIgnoreCase(String email);
}
