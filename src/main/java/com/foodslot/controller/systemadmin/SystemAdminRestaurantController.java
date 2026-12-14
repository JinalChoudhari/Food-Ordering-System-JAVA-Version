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
import com.foodslot.dto.RestaurantForm;
import com.foodslot.entity.Restaurant;
import com.foodslot.exception.BusinessException;
import com.foodslot.repository.LocationRepository;
import com.foodslot.service.SystemAdminService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/system-admin/restaurants")
public class SystemAdminRestaurantController extends BaseController {

    private static final String PAGE = "/system-admin/restaurants";

    private final SystemAdminService service;
    private final LocationRepository locations;

    public SystemAdminRestaurantController(SystemAdminService service, LocationRepository locations) {
        this.service = service;
        this.locations = locations;
    }

    @GetMapping
    public String page(Model model, @RequestParam(required = false) Integer edit) {
        RestaurantForm form = new RestaurantForm();
        Integer editingId = null;
        if (edit != null) {
            try {
                Restaurant r = service.findRestaurant(edit);
                form.setName(r.getName());
                form.setDescription(r.getDescription());
                form.setLocationId(r.getLocation().getId());
                form.setContactPhone(r.getContactPhone());
                form.setEmail(r.getEmail());
                editingId = r.getId();
            } catch (BusinessException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        model.addAttribute("form", form);
        model.addAttribute("editingId", editingId);
        model.addAttribute("rows", service.restaurantRows());
        model.addAttribute("locations", locations.findAllOrderByCityAndName());
        return "system-admin/restaurants";
    }

    @PostMapping
    public String add(@Valid @ModelAttribute("form") RestaurantForm form, BindingResult binding, RedirectAttributes ra) {
        return perform(ra, binding, PAGE, () -> service.addRestaurant(form));
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Integer id, @Valid @ModelAttribute("form") RestaurantForm form,
                         BindingResult binding, RedirectAttributes ra) {
        String back = binding.hasErrors() ? PAGE + "?edit=" + id : PAGE;
        return perform(ra, binding, back, () -> service.updateRestaurant(id, form));
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Integer id, RedirectAttributes ra) {
        return perform(ra, null, PAGE, () -> service.toggleRestaurant(id));
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id, RedirectAttributes ra) {
        return perform(ra, null, PAGE, () -> service.deleteRestaurant(id));
    }
}
