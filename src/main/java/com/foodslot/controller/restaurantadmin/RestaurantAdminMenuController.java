package com.foodslot.controller.restaurantadmin;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.foodslot.controller.BaseController;
import com.foodslot.dto.MenuItemForm;
import com.foodslot.entity.MenuItem;
import com.foodslot.exception.BusinessException;
import com.foodslot.security.FoodSlotPrincipal;
import com.foodslot.service.RestaurantPortalService;

import jakarta.validation.Valid;

/** Menu item management: add, edit, show/hide, delete. */
@Controller
@RequestMapping("/restaurant-admin/menu-items")
public class RestaurantAdminMenuController extends BaseController {

    private static final String PAGE = "/restaurant-admin/menu-items";

    private final RestaurantPortalService portal;

    public RestaurantAdminMenuController(RestaurantPortalService portal) {
        this.portal = portal;
    }

    @GetMapping
    public String page(@AuthenticationPrincipal FoodSlotPrincipal me, Model model,
                       @RequestParam(required = false) Integer edit) {
        Integer rid = me.getRestaurantId();
        MenuItemForm form = new MenuItemForm();
        Integer editingId = null;
        if (edit != null) {
            try {
                MenuItem item = portal.findItem(rid, edit);
                form.setItemName(item.getItemName());
                form.setDescription(item.getDescription());
                form.setPrice(item.getPrice());
                form.setCategoryId(item.getCategory() == null ? null : item.getCategory().getId());
                form.setAvailable(item.isAvailable());
                editingId = item.getId();
            } catch (BusinessException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        model.addAttribute("form", form);
        model.addAttribute("editingId", editingId);
        model.addAttribute("items", portal.menuItems(rid));
        model.addAttribute("categories", portal.categoryRows(rid));
        return "restaurant-admin/menu-items";
    }

    @PostMapping
    public String add(@AuthenticationPrincipal FoodSlotPrincipal me, @Valid @ModelAttribute("form") MenuItemForm form,
                      BindingResult binding, RedirectAttributes ra) {
        return perform(ra, binding, PAGE, () -> portal.addItem(me.getRestaurantId(), form));
    }

    @PostMapping("/{id}/edit")
    public String update(@AuthenticationPrincipal FoodSlotPrincipal me, @PathVariable Integer id,
                         @Valid @ModelAttribute("form") MenuItemForm form, BindingResult binding, RedirectAttributes ra) {
        String back = binding.hasErrors() ? PAGE + "?edit=" + id : PAGE;
        return perform(ra, binding, back, () -> portal.updateItem(me.getRestaurantId(), id, form));
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@AuthenticationPrincipal FoodSlotPrincipal me, @PathVariable Integer id, RedirectAttributes ra) {
        return perform(ra, null, PAGE, () -> portal.toggleItem(me.getRestaurantId(), id));
    }

    @PostMapping("/{id}/delete")
    public String delete(@AuthenticationPrincipal FoodSlotPrincipal me, @PathVariable Integer id, RedirectAttributes ra) {
        return perform(ra, null, PAGE, () -> portal.deleteItem(me.getRestaurantId(), id));
    }
}
