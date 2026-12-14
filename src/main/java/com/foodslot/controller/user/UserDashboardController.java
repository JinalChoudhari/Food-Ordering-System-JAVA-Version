package com.foodslot.controller.user;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.foodslot.entity.Location;
import com.foodslot.repository.LocationRepository;
import com.foodslot.service.MenuService;

/** Location picker + restaurant listing. */
@Controller
@RequestMapping("/user")
public class UserDashboardController {

    private final LocationRepository locations;
    private final MenuService menuService;

    public UserDashboardController(LocationRepository locations, MenuService menuService) {
        this.locations = locations;
        this.menuService = menuService;
    }

    @GetMapping("/dashboard")
    public String dashboard(@RequestParam(name = "location_id", required = false) Integer locationId,
                            @RequestParam(required = false) String welcome, Model model) {
        model.addAttribute("locations", locations.findAllOrderByName());
        model.addAttribute("welcome", welcome != null);
        Location selected = locationId == null ? null : locations.findById(locationId).orElse(null);
        model.addAttribute("selectedLocation", selected);
        if (selected != null) {
            model.addAttribute("cards", menuService.restaurantCards(selected.getId()));
        }
        return "user/dashboard";
    }
}
