package com.foodslot.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.foodslot.dto.MenuCategoryView;
import com.foodslot.dto.RestaurantCard;
import com.foodslot.entity.Category;
import com.foodslot.entity.MenuItem;
import com.foodslot.entity.Restaurant;
import com.foodslot.repository.CategoryRepository;
import com.foodslot.repository.MenuItemRepository;
import com.foodslot.repository.RestaurantRepository;

/** Customer-side catalogue: restaurants of a location and a restaurant's menu. */
@Service
@Transactional(readOnly = true)
public class MenuService {

    private static final String[] EMOJIS = {"🍛", "🍔", "☕", "🍕", "🥗", "🌮", "🍜", "🍣"};

    private final RestaurantRepository restaurants;
    private final CategoryRepository categories;
    private final MenuItemRepository menuItems;
    private final SlotService slotService;

    public MenuService(RestaurantRepository restaurants, CategoryRepository categories,
                       MenuItemRepository menuItems, SlotService slotService) {
        this.restaurants = restaurants;
        this.categories = categories;
        this.menuItems = menuItems;
        this.slotService = slotService;
    }

    public List<RestaurantCard> restaurantCards(Integer locationId) {
        List<RestaurantCard> cards = new ArrayList<>();
        List<Restaurant> list = restaurants.findByLocationIdAndActiveTrueOrderByNameAsc(locationId);
        for (int i = 0; i < list.size(); i++) {
            Restaurant r = list.get(i);
            cards.add(new RestaurantCard(r, slotService.countOpenSlots(r.getId()), EMOJIS[i % EMOJIS.length]));
        }
        return cards;
    }

    /** Categories (by name) with their available items; categories without items are hidden; uncategorised items go to "Menu". */
    public List<MenuCategoryView> menuFor(Integer restaurantId) {
        List<MenuCategoryView> result = new ArrayList<>();
        for (Category c : categories.findByRestaurantIdOrderByCategoryNameAsc(restaurantId)) {
            List<MenuItem> items = menuItems.findByCategoryIdAndAvailableTrueOrderByItemNameAsc(c.getId());
            if (!items.isEmpty()) result.add(new MenuCategoryView(c.getCategoryName(), items));
        }
        List<MenuItem> uncategorised =
                menuItems.findByRestaurantIdAndCategoryIsNullAndAvailableTrueOrderByItemNameAsc(restaurantId);
        if (!uncategorised.isEmpty()) result.add(new MenuCategoryView("Menu", uncategorised));
        return result;
    }
}
