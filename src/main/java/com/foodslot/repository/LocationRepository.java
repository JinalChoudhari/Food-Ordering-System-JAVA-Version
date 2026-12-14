package com.foodslot.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.foodslot.entity.Location;

public interface LocationRepository extends JpaRepository<Location, Integer> {

    @Query("select l from Location l order by l.locationName")
    List<Location> findAllOrderByName();

    @Query("select l from Location l order by l.city, l.locationName")
    List<Location> findAllOrderByCityAndName();
}
