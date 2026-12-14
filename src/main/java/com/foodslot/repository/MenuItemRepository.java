package com.foodslot.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.foodslot.entity.MenuItem;

public interface MenuItemRepository extends JpaRepository<MenuItem, Integer> {

    @Query("select m from MenuItem m left join fetch m.category c where m.restaurant.id = :rid "
            + "order by c.categoryName, m.itemName")
    List<MenuItem> findAllForRestaurant(@Param("rid") Integer restaurantId);

    List<MenuItem> findByCategoryIdAndAvailableTrueOrderByItemNameAsc(Integer categoryId);

    List<MenuItem> findByRestaurantIdAndCategoryIsNullAndAvailableTrueOrderByItemNameAsc(Integer restaurantId);

    Optional<MenuItem> findByIdAndRestaurantId(Integer id, Integer restaurantId);

    List<MenuItem> findByIdIn(Collection<Integer> ids);

    long countByCategoryId(Integer categoryId);
}
