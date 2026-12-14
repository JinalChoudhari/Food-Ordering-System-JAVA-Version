package com.foodslot.controller.restaurantadmin;

import java.time.Clock;
import java.time.LocalDate;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.foodslot.controller.BaseController;
import com.foodslot.dto.TimeSlotForm;
import com.foodslot.security.FoodSlotPrincipal;
import com.foodslot.service.RestaurantPortalService;
import com.foodslot.service.SlotService;

import jakarta.validation.Valid;

/** Time-slot management: add, open/close, delete. */
@Controller
@RequestMapping("/restaurant-admin/timeslots")
public class RestaurantAdminSlotController extends BaseController {

    private static final String PAGE = "/restaurant-admin/timeslots";

    private final RestaurantPortalService portal;
    private final SlotService slotService;
    private final Clock clock;

    public RestaurantAdminSlotController(RestaurantPortalService portal, SlotService slotService, Clock clock) {
        this.portal = portal;
        this.slotService = slotService;
        this.clock = clock;
    }

    @GetMapping
    public String page(@AuthenticationPrincipal FoodSlotPrincipal me, Model model) {
        LocalDate today = LocalDate.now(clock);
        TimeSlotForm form = new TimeSlotForm();
        form.setSlotDate(today);
        model.addAttribute("form", form);
        model.addAttribute("today", today);
        model.addAttribute("slots", slotService.upcomingSlots(me.getRestaurantId()));
        return "restaurant-admin/timeslots";
    }

    @PostMapping
    public String add(@AuthenticationPrincipal FoodSlotPrincipal me, @Valid @ModelAttribute("form") TimeSlotForm form,
                      BindingResult binding, RedirectAttributes ra) {
        return perform(ra, binding, PAGE, () -> portal.addSlot(me.getRestaurantId(), form));
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@AuthenticationPrincipal FoodSlotPrincipal me, @PathVariable Integer id, RedirectAttributes ra) {
        return perform(ra, null, PAGE, () -> portal.toggleSlot(me.getRestaurantId(), id));
    }

    @PostMapping("/{id}/delete")
    public String delete(@AuthenticationPrincipal FoodSlotPrincipal me, @PathVariable Integer id, RedirectAttributes ra) {
        return perform(ra, null, PAGE, () -> portal.deleteSlot(me.getRestaurantId(), id));
    }
}
