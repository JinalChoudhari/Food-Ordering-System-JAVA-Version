package com.foodslot.controller.user;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.foodslot.entity.Restaurant;
import com.foodslot.repository.RestaurantRepository;
import com.foodslot.service.MenuService;
import com.foodslot.service.SlotService;

/** Restaurant menu with time-slot selection and the cart. */
@Controller
@RequestMapping("/user")
public class UserMenuController {

    private final RestaurantRepository restaurants;
    private final MenuService menuService;
    private final SlotService slotService;

    public UserMenuController(RestaurantRepository restaurants, MenuService menuService, SlotService slotService) {
        this.restaurants = restaurants;
        this.menuService = menuService;
        this.slotService = slotService;
    }

    @GetMapping("/menu")
    public String menu(@RequestParam(name = "restaurant_id", required = false) Integer restaurantId,
                       @RequestParam(name = "location_id", required = false) Integer locationId, Model model) {
        Restaurant restaurant = restaurantId == null ? null : restaurants.findById(restaurantId).orElse(null);
        if (restaurant == null || !restaurant.isActive()) {
            return "redirect:/user/dashboard";
        }
        // location of the restaurant is authoritative (a missing/wrong location_id in the URL must not break ordering)
        Integer effectiveLocation = restaurant.getLocation().getId();
        model.addAttribute("restaurant", restaurant);
        model.addAttribute("locationId", effectiveLocation);
        model.addAttribute("slots", slotService.bookableSlots(restaurant.getId()));
        model.addAttribute("menu", menuService.menuFor(restaurant.getId()));
        return "user/menu";
    }
}
