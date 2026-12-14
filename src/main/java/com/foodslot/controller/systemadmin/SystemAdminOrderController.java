package com.foodslot.controller.systemadmin;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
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
import com.foodslot.repository.RestaurantRepository;
import com.foodslot.service.OrderQueryService;

/** System-wide order list and details. */
@Controller
@RequestMapping("/system-admin/orders")
public class SystemAdminOrderController {

    private final OrderQueryService orderQuery;
    private final RestaurantRepository restaurants;

    public SystemAdminOrderController(OrderQueryService orderQuery, RestaurantRepository restaurants) {
        this.orderQuery = orderQuery;
        this.restaurants = restaurants;
    }

    @GetMapping
    public String list(Model model,
                       @RequestParam(required = false) String status,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                       @RequestParam(name = "restaurant_id", required = false) Integer restaurantId) {
        OrderStatus filterStatus = OrderStatus.fromDb(status);
        List<OrderRow> rows = orderQuery.forSystem(filterStatus, date, restaurantId);

        BigDecimal total = BigDecimal.ZERO;
        long pending = 0, completed = 0, cancelled = 0;
        for (OrderRow r : rows) {
            total = total.add(r.getTotalAmount());
            if (r.getStatus() == OrderStatus.PENDING) pending++;
            if (r.getStatus() == OrderStatus.COMPLETED) completed++;
            if (r.getStatus() == OrderStatus.CANCELLED) cancelled++;
        }
        model.addAttribute("orders", rows);
        model.addAttribute("totalValue", total);
        model.addAttribute("pendingCount", pending);
        model.addAttribute("completedCount", completed);
        model.addAttribute("cancelledCount", cancelled);
        model.addAttribute("limit", OrderQueryService.SYSTEM_LIST_LIMIT);
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("restaurants", restaurants.findAllByOrderByNameAsc());
        model.addAttribute("filterStatus", filterStatus);
        model.addAttribute("filterDate", date);
        model.addAttribute("filterRestaurant", restaurantId);
        return "system-admin/orders";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Integer id, Model model) {
        try {
            OrderDetailView view = orderQuery.detail(id, null);
            model.addAttribute("order", view.getOrder());
            model.addAttribute("lines", view.getItems());
            return "system-admin/order-detail";
        } catch (BusinessException ex) {
            return "redirect:/system-admin/orders";
        }
    }
}
