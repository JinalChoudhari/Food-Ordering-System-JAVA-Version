package com.foodslot.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.foodslot.entity.FoodOrder;
import com.foodslot.entity.OrderStatus;

import jakarta.persistence.LockModeType;

public interface FoodOrderRepository extends JpaRepository<FoodOrder, Integer>, JpaSpecificationExecutor<FoodOrder> {

    // ---- slot capacity ------------------------------------------------------

    /** Orders that occupy a position in the slot (everything except cancelled). */
    @Query("select count(o) from FoodOrder o where o.slot.id = :slotId and o.status <> :cancelled")
    long countActiveBySlot(@Param("slotId") Integer slotId, @Param("cancelled") OrderStatus cancelled);

    /** [slotId, count] rows. */
    @Query("select o.slot.id, count(o) from FoodOrder o where o.slot.id in :ids and o.status <> :cancelled "
            + "group by o.slot.id")
    List<Object[]> countActiveBySlots(@Param("ids") Collection<Integer> slotIds,
                                      @Param("cancelled") OrderStatus cancelled);

    // ---- validation / rate limiting ----------------------------------------

    @Query("select o.id from FoodOrder o where o.customer.id = :userId and o.slot.id = :slotId "
            + "and o.restaurant.id = :restaurantId and o.status <> :cancelled order by o.id")
    List<Integer> findActiveDuplicateIds(@Param("userId") Integer userId, @Param("slotId") Integer slotId,
                                         @Param("restaurantId") Integer restaurantId,
                                         @Param("cancelled") OrderStatus cancelled);

    @Query("select count(o) from FoodOrder o where o.customer.id = :userId and o.placedAt >= :since "
            + "and o.status <> :cancelled")
    long countRecentByCustomer(@Param("userId") Integer userId, @Param("since") LocalDateTime since,
                               @Param("cancelled") OrderStatus cancelled);

    // ---- single order lookups ----------------------------------------------

    @Query("select o from FoodOrder o join fetch o.restaurant join fetch o.location join fetch o.slot "
            + "where o.id = :id and o.customer.id = :userId")
    Optional<FoodOrder> findForCustomer(@Param("id") Integer id, @Param("userId") Integer userId);

    @Query("select o from FoodOrder o join fetch o.restaurant join fetch o.location join fetch o.slot "
            + "join fetch o.customer where o.id = :id")
    Optional<FoodOrder> findDetailById(@Param("id") Integer id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from FoodOrder o where o.id = :id")
    Optional<FoodOrder> findByIdForUpdate(@Param("id") Integer id);

    @Query("select o from FoodOrder o join fetch o.restaurant join fetch o.location join fetch o.slot "
            + "where o.customer.id = :userId order by o.placedAt desc, o.id desc")
    List<FoodOrder> findByCustomerWithDetails(@Param("userId") Integer userId);

    // ---- restaurant dashboard ----------------------------------------------

    @Query("select count(o) from FoodOrder o where o.restaurant.id = :rid and o.slot.slotDate = :date "
            + "and o.status <> :cancelled")
    long countForRestaurantOnDate(@Param("rid") Integer restaurantId, @Param("date") LocalDate date,
                                  @Param("cancelled") OrderStatus cancelled);

    @Query("select sum(o.totalAmount) from FoodOrder o where o.restaurant.id = :rid "
            + "and o.slot.slotDate = :date and o.status <> :cancelled")
    BigDecimal sumForRestaurantOnDate(@Param("rid") Integer restaurantId, @Param("date") LocalDate date,
                                      @Param("cancelled") OrderStatus cancelled);

    long countByRestaurantIdAndStatus(Integer restaurantId, OrderStatus status);

    @Query("select o from FoodOrder o join fetch o.customer join fetch o.slot "
            + "where o.restaurant.id = :rid and o.slot.slotDate = :date")
    List<FoodOrder> findForRestaurantOnDate(@Param("rid") Integer restaurantId, @Param("date") LocalDate date);

    // ---- system dashboard ---------------------------------------------------

    @Query("select count(o) from FoodOrder o where o.status <> :cancelled")
    long countAllExcept(@Param("cancelled") OrderStatus cancelled);

    @Query("select sum(o.totalAmount) from FoodOrder o where o.status <> :cancelled")
    BigDecimal sumAllExcept(@Param("cancelled") OrderStatus cancelled);

    @Query("select count(o) from FoodOrder o where o.slot.slotDate = :date and o.status <> :cancelled")
    long countOnDateExcept(@Param("date") LocalDate date, @Param("cancelled") OrderStatus cancelled);

    long countByStatus(OrderStatus status);

    /** [OrderStatus, count] rows. */
    @Query("select o.status, count(o) from FoodOrder o group by o.status")
    List<Object[]> countGroupedByStatus();

    @Query("select o from FoodOrder o join fetch o.customer join fetch o.restaurant join fetch o.slot "
            + "order by o.placedAt desc, o.id desc")
    List<FoodOrder> findRecent(Pageable pageable);

    /** [restaurantName, orderCount, revenue] rows ordered by order count. */
    @Query("select r.name, count(o), sum(o.totalAmount) from Restaurant r "
            + "left join FoodOrder o on o.restaurant.id = r.id and o.status <> :cancelled "
            + "group by r.id, r.name order by count(o) desc, r.name")
    List<Object[]> topRestaurants(@Param("cancelled") OrderStatus cancelled, Pageable pageable);

    /** [customerId, orderCount, totalSpent] rows (cancelled orders excluded). */
    @Query("select o.customer.id, count(o), sum(o.totalAmount) from FoodOrder o where o.status <> :cancelled "
            + "group by o.customer.id")
    List<Object[]> customerStats(@Param("cancelled") OrderStatus cancelled);

    // ---- deletion guards ----------------------------------------------------

    long countBySlotIdAndStatusNot(Integer slotId, OrderStatus status);

    long countByRestaurantId(Integer restaurantId);

    // ---- cleanup job --------------------------------------------------------

    @Query("select o from FoodOrder o join fetch o.slot where o.status = :status and o.slot.slotDate <= :date")
    List<FoodOrder> findByStatusWithSlotOnOrBefore(@Param("status") OrderStatus status,
                                                  @Param("date") LocalDate date);
}
