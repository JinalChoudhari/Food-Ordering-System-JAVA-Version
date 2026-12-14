package com.foodslot.controller.user;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.foodslot.config.AppProperties;
import com.foodslot.controller.BaseController;
import com.foodslot.dto.RegisterForm;
import com.foodslot.exception.BusinessException;
import com.foodslot.repository.LocationRepository;
import com.foodslot.security.FoodSlotPrincipal;
import com.foodslot.service.RegistrationService;

import jakarta.validation.Valid;

/** Customer registration and login pages (the login POST itself is handled by Spring Security). */
@Controller
@RequestMapping("/user")
public class UserAuthController extends BaseController {

    private final RegistrationService registration;
    private final LocationRepository locations;
    private final AppProperties props;

    public UserAuthController(RegistrationService registration, LocationRepository locations, AppProperties props) {
        this.registration = registration;
        this.locations = locations;
        this.props = props;
    }

    @GetMapping("/login")
    public String loginPage(@AuthenticationPrincipal FoodSlotPrincipal me, Model model,
                            @RequestParam(required = false) String error,
                            @RequestParam(required = false) Integer left,
                            @RequestParam(required = false) String locked,
                            @RequestParam(required = false) String logout) {
        if (me != null) return "redirect:/user/dashboard";
        if (locked != null) {
            model.addAttribute("error", "Too many failed attempts. Please try again in "
                    + props.getLoginLockoutMinutes() + " minutes.");
        } else if (error != null) {
            String msg = "Invalid email or password.";
            if (left != null && left >= 0) {
                msg += " (" + left + " attempt" + (left == 1 ? "" : "s") + " remaining)";
            }
            model.addAttribute("error", msg);
        } else if (logout != null) {
            model.addAttribute("success", "You have been logged out.");
        }
        return "user/login";
    }

    @GetMapping("/register")
    public String registerPage(@AuthenticationPrincipal FoodSlotPrincipal me, Model model) {
        if (me != null) return "redirect:/user/dashboard";
        if (!model.containsAttribute("form")) model.addAttribute("form", new RegisterForm());
        model.addAttribute("locations", locations.findAllOrderByName());
        return "user/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegisterForm form, BindingResult binding,
                           Model model, RedirectAttributes ra) {
        String error = null;
        if (binding.hasErrors()) {
            error = firstError(binding);
        } else {
            try {
                registration.register(form);
                ra.addFlashAttribute("success", "Account created successfully! You can now log in.");
                return "redirect:/user/login";
            } catch (BusinessException ex) {
                error = ex.getMessage();
            }
        }
        model.addAttribute("error", error);
        model.addAttribute("locations", locations.findAllOrderByName());
        form.setPassword(null);
        form.setConfirmPassword(null);
        return "user/register";
    }
}
