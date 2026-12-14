package com.foodslot.controller.systemadmin;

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
import com.foodslot.dto.AdminForm;
import com.foodslot.entity.RestaurantAdmin;
import com.foodslot.exception.BusinessException;
import com.foodslot.repository.RestaurantRepository;
import com.foodslot.service.SystemAdminService;

import jakarta.validation.Valid;

/** Restaurant admin account management. */
@Controller
@RequestMapping("/system-admin/admins")
public class SystemAdminAdminController extends BaseController {

    private static final String PAGE = "/system-admin/admins";

    private final SystemAdminService service;
    private final RestaurantRepository restaurants;

    public SystemAdminAdminController(SystemAdminService service, RestaurantRepository restaurants) {
        this.service = service;
        this.restaurants = restaurants;
    }

    @GetMapping
    public String page(Model model, @RequestParam(required = false) Integer edit) {
        AdminForm form = new AdminForm();
        Integer editingId = null;
        if (edit != null) {
            try {
                RestaurantAdmin a = service.findAdmin(edit);
                form.setFullName(a.getFullName());
                form.setEmail(a.getEmail());
                form.setRestaurantId(a.getRestaurant().getId());
                editingId = a.getId();
            } catch (BusinessException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        model.addAttribute("form", form);
        model.addAttribute("editingId", editingId);
        model.addAttribute("admins", service.admins());
        model.addAttribute("restaurants", restaurants.findAllByOrderByNameAsc());
        return "system-admin/admins";
    }

    @PostMapping
    public String add(@Valid @ModelAttribute("form") AdminForm form, BindingResult binding, RedirectAttributes ra) {
        return perform(ra, binding, PAGE, () -> service.addAdmin(form));
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Integer id, @Valid @ModelAttribute("form") AdminForm form,
                         BindingResult binding, RedirectAttributes ra) {
        String back = binding.hasErrors() ? PAGE + "?edit=" + id : PAGE;
        return perform(ra, binding, back, () -> service.updateAdmin(id, form));
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id, RedirectAttributes ra) {
        return perform(ra, null, PAGE, () -> service.deleteAdmin(id));
    }
}
