package com.foodslot.controller.restaurantadmin;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.foodslot.config.AppProperties;
import com.foodslot.security.FoodSlotPrincipal;

@Controller
@RequestMapping("/restaurant-admin")
public class RestaurantAdminAuthController {

    private final AppProperties props;

    public RestaurantAdminAuthController(AppProperties props) {
        this.props = props;
    }

    @GetMapping({"", "/"})
    public String root() {
        return "redirect:/restaurant-admin/dashboard";
    }

    @GetMapping("/login")
    public String login(@AuthenticationPrincipal FoodSlotPrincipal me, Model model,
                        @RequestParam(required = false) String error,
                        @RequestParam(required = false) Integer left,
                        @RequestParam(required = false) String locked,
                        @RequestParam(required = false) String logout) {
        if (me != null) return "redirect:/restaurant-admin/dashboard";
        if (locked != null) {
            model.addAttribute("error", "Too many failed attempts. Please try again in "
                    + props.getLoginLockoutMinutes() + " minutes.");
        } else if (error != null) {
            String msg = "Invalid email or password.";
            if (left != null && left >= 0) msg += " (" + left + " attempt" + (left == 1 ? "" : "s") + " remaining)";
            model.addAttribute("error", msg);
        } else if (logout != null) {
            model.addAttribute("success", "You have been logged out.");
        }
        return "restaurant-admin/login";
    }
}
