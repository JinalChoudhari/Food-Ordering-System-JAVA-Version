package com.foodslot.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.foodslot.entity.Restaurant;

public interface RestaurantRepository extends JpaRepository<Restaurant, Integer> {

    List<Restaurant> findByLocationIdAndActiveTrueOrderByNameAsc(Integer locationId);

    List<Restaurant> findByActiveTrueOrderByNameAsc();

    List<Restaurant> findAllByOrderByNameAsc();

    @Query("select r from Restaurant r join fetch r.location order by r.name")
    List<Restaurant> findAllWithLocation();

    long countByLocationId(Integer locationId);
}
