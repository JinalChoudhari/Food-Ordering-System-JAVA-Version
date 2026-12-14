package com.foodslot.controller.systemadmin;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.foodslot.config.AppProperties;
import com.foodslot.security.FoodSlotPrincipal;
import com.foodslot.service.DashboardService;

@Controller
@RequestMapping("/system-admin")
public class SystemAdminAuthController {

    private final AppProperties props;
    private final DashboardService dashboard;

    public SystemAdminAuthController(AppProperties props, DashboardService dashboard) {
        this.props = props;
        this.dashboard = dashboard;
    }

    @GetMapping({"", "/"})
    public String root() {
        return "redirect:/system-admin/dashboard";
    }

    @GetMapping("/login")
    public String login(@AuthenticationPrincipal FoodSlotPrincipal me, Model model,
                        @RequestParam(required = false) String error,
                        @RequestParam(required = false) Integer left,
                        @RequestParam(required = false) String locked,
                        @RequestParam(required = false) String logout) {
        if (me != null) return "redirect:/system-admin/dashboard";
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
        return "system-admin/login";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("d", dashboard.forSystem());
        return "system-admin/dashboard";
    }
}
