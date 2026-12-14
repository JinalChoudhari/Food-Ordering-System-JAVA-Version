package com.foodslot.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.foodslot.dto.CategoryForm;
import com.foodslot.dto.CategoryRow;
import com.foodslot.dto.MenuItemForm;
import com.foodslot.dto.TimeSlotForm;
import com.foodslot.entity.Category;
import com.foodslot.entity.FoodOrder;
import com.foodslot.entity.MenuItem;
import com.foodslot.entity.OrderStatus;
import com.foodslot.entity.Restaurant;
import com.foodslot.entity.TimeSlot;
import com.foodslot.exception.BusinessException;
import com.foodslot.repository.CategoryRepository;
import com.foodslot.repository.FoodOrderRepository;
import com.foodslot.repository.MenuItemRepository;
import com.foodslot.repository.OrderItemRepository;
import com.foodslot.repository.RestaurantRepository;
import com.foodslot.repository.TimeSlotRepository;
import com.foodslot.util.Validators;

/**
 * Everything a restaurant admin can change. EVERY method takes the restaurantId of the logged-in admin
 * and only ever touches rows of that restaurant (a foreign id behaves like "not found").
 */
@Service
public class RestaurantPortalService {

    private final RestaurantRepository restaurants;
    private final TimeSlotRepository slots;
    private final FoodOrderRepository orders;
    private final CategoryRepository categories;
    private final MenuItemRepository menuItems;
    private final OrderItemRepository orderItems;
    private final Clock clock;

    public RestaurantPortalService(RestaurantRepository restaurants, TimeSlotRepository slots,
                                   FoodOrderRepository orders, CategoryRepository categories,
                                   MenuItemRepository menuItems, OrderItemRepository orderItems, Clock clock) {
        this.restaurants = restaurants;
        this.slots = slots;
        this.orders = orders;
        this.categories = categories;
        this.menuItems = menuItems;
        this.orderItems = orderItems;
        this.clock = clock;
    }

    // ═══════════════════════ ORDER STATUS ═══════════════════════

    /** Port of update_order_status.php. */
    @Transactional
    public void updateOrderStatus(Integer restaurantId, Integer orderId, String status) {
        OrderStatus newStatus = OrderStatus.fromDb(status);
        if (newStatus == null) {
            throw new BusinessException("Invalid status.");
        }
        FoodOrder order = (orderId == null ? java.util.Optional.<FoodOrder>empty() : orders.findByIdForUpdate(orderId))
                .filter(o -> o.getRestaurant().getId().equals(restaurantId))
                .orElseThrow(() -> BusinessException.notFound("Order not found."));
        if (order.getStatus().isFinal()) {
            throw new BusinessException("Cannot update a completed or cancelled order.");
        }
        order.setStatus(newStatus);
        orders.save(order);
    }

    // ═══════════════════════ TIME SLOTS ═══════════════════════

    @Transactional
    public String addSlot(Integer restaurantId, TimeSlotForm f) {
        if (f.getSlotDate() == null || f.getStartTime() == null || f.getEndTime() == null) {
            throw new BusinessException("Please fill in all fields.");
        }
        if (!f.getEndTime().isAfter(f.getStartTime())) {
            throw new BusinessException("End time must be after start time.");
        }
        LocalDate today = LocalDate.now(clock);
        if (f.getSlotDate().isBefore(today)) {
            throw new BusinessException("Slot date cannot be in the past.");
        }
        if (f.getSlotDate().equals(today) && !f.getEndTime().isAfter(LocalTime.now(clock))) {
            throw new BusinessException("This slot has already ended today. Please choose a later time.");
        }
        Integer max = f.getMaxOrders();
        if (max == null || max < 1 || max > 100) {
            throw new BusinessException("Max orders must be between 1 and 100.");
        }
        if (slots.countOverlapping(restaurantId, f.getSlotDate(), f.getStartTime(), f.getEndTime()) > 0) {
            throw new BusinessException("This time slot overlaps with an existing slot on that date.");
        }
        TimeSlot slot = new TimeSlot();
        slot.setRestaurant(restaurants.getReferenceById(restaurantId));
        slot.setSlotDate(f.getSlotDate());
        slot.setStartTime(f.getStartTime());
        slot.setEndTime(f.getEndTime());
        slot.setMaxOrders(max);
        slot.setAvailable(true);
        slots.save(slot);
        return "Time slot added successfully.";
    }

    @Transactional
    public String toggleSlot(Integer restaurantId, Integer slotId) {
        TimeSlot slot = slots.findByIdAndRestaurantId(slotId, restaurantId)
                .orElseThrow(() -> BusinessException.notFound("Time slot not found."));
        slot.setAvailable(!slot.isAvailable());
        return "Slot availability updated.";
    }

    @Transactional
    public String deleteSlot(Integer restaurantId, Integer slotId) {
        TimeSlot slot = slots.findByIdAndRestaurantId(slotId, restaurantId)
                .orElseThrow(() -> BusinessException.notFound("Time slot not found."));
        if (orders.countBySlotIdAndStatusNot(slot.getId(), OrderStatus.CANCELLED) > 0) {
            throw new BusinessException("Cannot delete a slot that has active orders.");
        }
        slots.delete(slot);
        return "Time slot deleted.";
    }

    // ═══════════════════════ CATEGORIES ═══════════════════════

    @Transactional(readOnly = true)
    public List<CategoryRow> categoryRows(Integer restaurantId) {
        List<CategoryRow> rows = new ArrayList<>();
        for (Category c : categories.findByRestaurantIdOrderByCategoryNameAsc(restaurantId)) {
            rows.add(new CategoryRow(c, menuItems.countByCategoryId(c.getId())));
        }
        return rows;
    }

    @Transactional(readOnly = true)
    public Category findCategory(Integer restaurantId, Integer categoryId) {
        return categories.findByIdAndRestaurantId(categoryId, restaurantId)
                .orElseThrow(() -> BusinessException.notFound("Category not found."));
    }

    @Transactional
    public String addCategory(Integer restaurantId, CategoryForm f) {
        String name = cleanCategoryName(f);
        if (categories.existsByRestaurantIdAndCategoryNameIgnoreCase(restaurantId, name)) {
            throw BusinessException.conflict("A category named \"" + name + "\" already exists.");
        }
        Category c = new Category();
        c.setRestaurant(restaurants.getReferenceById(restaurantId));
        c.setCategoryName(name);
        categories.save(c);
        return "Category \"" + name + "\" added.";
    }

    @Transactional
    public String renameCategory(Integer restaurantId, Integer categoryId, CategoryForm f) {
        Category c = findCategory(restaurantId, categoryId);
        String name = cleanCategoryName(f);
        if (categories.existsByRestaurantIdAndCategoryNameIgnoreCaseAndIdNot(restaurantId, name, categoryId)) {
            throw BusinessException.conflict("A category named \"" + name + "\" already exists.");
        }
        c.setCategoryName(name);
        return "Category updated.";
    }

    @Transactional
    public String deleteCategory(Integer restaurantId, Integer categoryId) {
        Category c = findCategory(restaurantId, categoryId);
        long count = menuItems.countByCategoryId(categoryId);
        if (count > 0) {
            throw new BusinessException("Cannot delete: " + count + " menu items are in this category. Reassign them first.");
        }
        categories.delete(c);
        return "Category deleted.";
    }

    private String cleanCategoryName(CategoryForm f) {
        String name = f.getCategoryName() == null ? "" : f.getCategoryName().trim();
        if (name.isEmpty()) throw new BusinessException("Category name is required.");
        return name;
    }

    // ═══════════════════════ MENU ITEMS ═══════════════════════

    @Transactional(readOnly = true)
    public List<MenuItem> menuItems(Integer restaurantId) {
        return menuItems.findAllForRestaurant(restaurantId);
    }

    @Transactional(readOnly = true)
    public MenuItem findItem(Integer restaurantId, Integer itemId) {
        return menuItems.findByIdAndRestaurantId(itemId, restaurantId)
                .orElseThrow(() -> BusinessException.notFound("Menu item not found."));
    }

    @Transactional
    public String addItem(Integer restaurantId, MenuItemForm f) {
        MenuItem item = new MenuItem();
        item.setRestaurant(restaurants.getReferenceById(restaurantId));
        apply(item, restaurantId, f);
        menuItems.save(item);
        return "\"" + item.getItemName() + "\" added to the menu.";
    }

    @Transactional
    public String updateItem(Integer restaurantId, Integer itemId, MenuItemForm f) {
        MenuItem item = findItem(restaurantId, itemId);
        apply(item, restaurantId, f);
        return "\"" + item.getItemName() + "\" updated.";
    }

    @Transactional
    public String toggleItem(Integer restaurantId, Integer itemId) {
        MenuItem item = findItem(restaurantId, itemId);
        item.setAvailable(!item.isAvailable());
        return "Item availability updated.";
    }

    @Transactional
    public String deleteItem(Integer restaurantId, Integer itemId) {
        MenuItem item = findItem(restaurantId, itemId);
        if (orderItems.existsByItemId(itemId)) {
            throw new BusinessException("This item appears in past orders and cannot be removed. Hide it instead.");
        }
        menuItems.delete(item);
        return "Item removed from menu.";
    }

    private void apply(MenuItem item, Integer restaurantId, MenuItemForm f) {
        String name = f.getItemName() == null ? "" : f.getItemName().trim();
        BigDecimal price = f.getPrice();
        if (name.isEmpty() || price == null || price.signum() <= 0) {
            throw new BusinessException("Item name and a valid price are required.");
        }
        Category category = null;
        if (f.getCategoryId() != null && f.getCategoryId() > 0) {
            category = categories.findByIdAndRestaurantId(f.getCategoryId(), restaurantId)
                    .orElseThrow(() -> new BusinessException("Please choose one of your own categories."));
        }
        item.setItemName(name);
        item.setDescription(Validators.trimToNull(f.getDescription()));
        item.setPrice(price.setScale(2, java.math.RoundingMode.HALF_UP));
        item.setCategory(category);
        item.setAvailable(f.isAvailable());
    }

    /** Restaurant details for the sidebar. */
    @Transactional(readOnly = true)
    public Restaurant restaurant(Integer restaurantId) {
        return restaurants.findById(restaurantId)
                .orElseThrow(() -> BusinessException.notFound("Restaurant not found."));
    }
}
