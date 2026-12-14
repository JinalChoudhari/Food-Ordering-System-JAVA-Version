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
import com.foodslot.dto.CategoryForm;
import com.foodslot.entity.Category;
import com.foodslot.exception.BusinessException;
import com.foodslot.security.FoodSlotPrincipal;
import com.foodslot.service.RestaurantPortalService;

import jakarta.validation.Valid;

/** Category management: add, rename, delete. */
@Controller
@RequestMapping("/restaurant-admin/categories")
public class RestaurantAdminCategoryController extends BaseController {

    private static final String PAGE = "/restaurant-admin/categories";

    private final RestaurantPortalService portal;

    public RestaurantAdminCategoryController(RestaurantPortalService portal) {
        this.portal = portal;
    }

    @GetMapping
    public String page(@AuthenticationPrincipal FoodSlotPrincipal me, Model model,
                       @RequestParam(required = false) Integer edit) {
        CategoryForm form = new CategoryForm();
        Integer editingId = null;
        if (edit != null) {
            try {
                Category c = portal.findCategory(me.getRestaurantId(), edit);
                form.setCategoryName(c.getCategoryName());
                editingId = c.getId();
            } catch (BusinessException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        model.addAttribute("form", form);
        model.addAttribute("editingId", editingId);
        model.addAttribute("rows", portal.categoryRows(me.getRestaurantId()));
        return "restaurant-admin/categories";
    }

    @PostMapping
    public String add(@AuthenticationPrincipal FoodSlotPrincipal me, @Valid @ModelAttribute("form") CategoryForm form,
                      BindingResult binding, RedirectAttributes ra) {
        return perform(ra, binding, PAGE, () -> portal.addCategory(me.getRestaurantId(), form));
    }

    @PostMapping("/{id}/edit")
    public String rename(@AuthenticationPrincipal FoodSlotPrincipal me, @PathVariable Integer id,
                         @Valid @ModelAttribute("form") CategoryForm form, BindingResult binding, RedirectAttributes ra) {
        String back = binding.hasErrors() ? PAGE + "?edit=" + id : PAGE;
        return perform(ra, binding, back, () -> portal.renameCategory(me.getRestaurantId(), id, form));
    }

    @PostMapping("/{id}/delete")
    public String delete(@AuthenticationPrincipal FoodSlotPrincipal me, @PathVariable Integer id, RedirectAttributes ra) {
        return perform(ra, null, PAGE, () -> portal.deleteCategory(me.getRestaurantId(), id));
    }
}
