package com.foodslot.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.foodslot.entity.OrderItem;

public interface OrderItemRepository extends JpaRepository<OrderItem, Integer> {

    @Query("select oi from OrderItem oi join fetch oi.item where oi.order.id = :orderId order by oi.id")
    List<OrderItem> findByOrderIdWithItem(@Param("orderId") Integer orderId);

    boolean existsByItemId(Integer itemId);

    /** [orderId, count] rows - used to show item counts in order lists. */
    @Query("select oi.order.id, count(oi) from OrderItem oi where oi.order.id in :ids group by oi.order.id")
    List<Object[]> countByOrderIds(@Param("ids") Collection<Integer> ids);
}
