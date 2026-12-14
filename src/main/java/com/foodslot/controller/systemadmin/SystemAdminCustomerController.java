package com.foodslot.controller.systemadmin;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.foodslot.exception.BusinessException;
import com.foodslot.service.SystemAdminService;

@Controller
@RequestMapping("/system-admin/customers")
public class SystemAdminCustomerController {

    private final SystemAdminService service;

    public SystemAdminCustomerController(SystemAdminService service) {
        this.service = service;
    }

    @GetMapping
    public String list(Model model, @RequestParam(name = "q", required = false) String q) {
        model.addAttribute("rows", service.customers(q));
        model.addAttribute("q", q == null ? "" : q);
        return "system-admin/customers";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Integer id, Model model) {
        try {
            model.addAttribute("row", service.customer(id));
            model.addAttribute("orders", service.customerOrders(id));
            return "system-admin/customer-detail";
        } catch (BusinessException ex) {
            return "redirect:/system-admin/customers";
        }
    }
}
