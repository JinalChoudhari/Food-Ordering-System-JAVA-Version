package com.foodslot.repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.foodslot.entity.TimeSlot;

import jakarta.persistence.LockModeType;

public interface TimeSlotRepository extends JpaRepository<TimeSlot, Integer> {

    /**
     * SELECT ... FOR UPDATE on the slot row. Every order for this slot serialises here,
     * so the capacity check that follows can never be raced.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from TimeSlot s where s.id = :slotId and s.restaurant.id = :restaurantId")
    Optional<TimeSlot> findForUpdate(@Param("slotId") Integer slotId, @Param("restaurantId") Integer restaurantId);

    Optional<TimeSlot> findByIdAndRestaurantId(Integer id, Integer restaurantId);

    List<TimeSlot> findByRestaurantIdAndSlotDateGreaterThanEqualOrderBySlotDateAscStartTimeAsc(
            Integer restaurantId, LocalDate from);

    List<TimeSlot> findByRestaurantIdAndSlotDateGreaterThanEqualAndAvailableTrueOrderBySlotDateAscStartTimeAsc(
            Integer restaurantId, LocalDate from);

    long countByRestaurantIdAndSlotDateGreaterThanEqualAndAvailableTrue(Integer restaurantId, LocalDate from);

    /** Counts slots of the same restaurant/date that overlap the given range (open or closed). */
    @Query("select count(s) from TimeSlot s where s.restaurant.id = :rid and s.slotDate = :date "
            + "and not (s.endTime <= :start or s.startTime >= :end)")
    long countOverlapping(@Param("rid") Integer restaurantId, @Param("date") LocalDate date,
                          @Param("start") LocalTime start, @Param("end") LocalTime end);

    /** Candidates for the cleanup job (the exact end-time test is done in the service). */
    List<TimeSlot> findByAvailableTrueAndSlotDateLessThanEqual(LocalDate date);
}
