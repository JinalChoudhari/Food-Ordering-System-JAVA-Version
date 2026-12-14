package com.foodslot.controller.restaurantadmin;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.foodslot.dto.OrderDetailView;
import com.foodslot.dto.OrderRow;
import com.foodslot.entity.OrderStatus;
import com.foodslot.exception.BusinessException;
import com.foodslot.security.FoodSlotPrincipal;
import com.foodslot.service.DashboardService;
import com.foodslot.service.OrderQueryService;

/** Dashboard, order list and order details of a restaurant admin (own restaurant only). */
@Controller
@RequestMapping("/restaurant-admin")
public class RestaurantAdminOrderController {

    private final DashboardService dashboard;
    private final OrderQueryService orderQuery;

    public RestaurantAdminOrderController(DashboardService dashboard, OrderQueryService orderQuery) {
        this.dashboard = dashboard;
        this.orderQuery = orderQuery;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal FoodSlotPrincipal me, Model model) {
        model.addAttribute("d", dashboard.forRestaurant(me.getRestaurantId()));
        model.addAttribute("statuses", OrderStatus.values());
        return "restaurant-admin/dashboard";
    }

    @GetMapping("/orders")
    public String orders(@AuthenticationPrincipal FoodSlotPrincipal me, Model model,
                         @RequestParam(required = false) String status,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        OrderStatus filterStatus = OrderStatus.fromDb(status);
        List<OrderRow> rows = orderQuery.forRestaurant(me.getRestaurantId(), filterStatus, date);
        model.addAttribute("orders", rows);
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("filterStatus", filterStatus);
        model.addAttribute("filterDate", date);
        return "restaurant-admin/orders";
    }

    @GetMapping("/orders/{id}")
    public String detail(@AuthenticationPrincipal FoodSlotPrincipal me, @PathVariable Integer id, Model model) {
        try {
            OrderDetailView view = orderQuery.detail(id, me.getRestaurantId());
            model.addAttribute("order", view.getOrder());
            model.addAttribute("lines", view.getItems());
            model.addAttribute("statuses", OrderStatus.values());
            return "restaurant-admin/order-detail";
        } catch (BusinessException ex) {
            return "redirect:/restaurant-admin/orders";
        }
    }
}
