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
import com.foodslot.dto.LocationForm;
import com.foodslot.entity.Location;
import com.foodslot.exception.BusinessException;
import com.foodslot.service.SystemAdminService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/system-admin/locations")
public class SystemAdminLocationController extends BaseController {

    private static final String PAGE = "/system-admin/locations";

    private final SystemAdminService service;

    public SystemAdminLocationController(SystemAdminService service) {
        this.service = service;
    }

    @GetMapping
    public String page(Model model, @RequestParam(required = false) Integer edit) {
        LocationForm form = new LocationForm();
        Integer editingId = null;
        if (edit != null) {
            try {
                Location l = service.findLocation(edit);
                form.setLocationName(l.getLocationName());
                form.setCity(l.getCity());
                editingId = l.getId();
            } catch (BusinessException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        model.addAttribute("form", form);
        model.addAttribute("editingId", editingId);
        model.addAttribute("locations", service.locations());
        return "system-admin/locations";
    }

    @PostMapping
    public String add(@Valid @ModelAttribute("form") LocationForm form, BindingResult binding, RedirectAttributes ra) {
        return perform(ra, binding, PAGE, () -> service.addLocation(form));
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Integer id, @Valid @ModelAttribute("form") LocationForm form,
                         BindingResult binding, RedirectAttributes ra) {
        String back = binding.hasErrors() ? PAGE + "?edit=" + id : PAGE;
        return perform(ra, binding, back, () -> service.updateLocation(id, form));
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Integer id, RedirectAttributes ra) {
        return perform(ra, null, PAGE, () -> service.deleteLocation(id));
    }
}
