package com.foodslot.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.foodslot.entity.Category;

public interface CategoryRepository extends JpaRepository<Category, Integer> {

    List<Category> findByRestaurantIdOrderByCategoryNameAsc(Integer restaurantId);

    Optional<Category> findByIdAndRestaurantId(Integer id, Integer restaurantId);

    boolean existsByRestaurantIdAndCategoryNameIgnoreCase(Integer restaurantId, String categoryName);

    boolean existsByRestaurantIdAndCategoryNameIgnoreCaseAndIdNot(Integer restaurantId, String categoryName, Integer id);
}
