package com.foodslot.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.foodslot.entity.RestaurantAdmin;

public interface RestaurantAdminRepository extends JpaRepository<RestaurantAdmin, Integer> {

    @Query("select a from RestaurantAdmin a join fetch a.restaurant where lower(a.email) = lower(?1)")
    Optional<RestaurantAdmin> findByEmailWithRestaurant(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Integer id);

    @Query("select a from RestaurantAdmin a join fetch a.restaurant r order by r.name, a.fullName")
    List<RestaurantAdmin> findAllWithRestaurant();

    long countByRestaurantId(Integer restaurantId);
}
