package com.foodslot.controller.user;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import com.foodslot.dto.OrderDetailView;
import com.foodslot.exception.BusinessException;
import com.foodslot.security.FoodSlotPrincipal;
import com.foodslot.service.OrderService;

/** My Orders and the order confirmation / receipt page. */
@Controller
@RequestMapping("/user")
public class UserOrderController {

    private final OrderService orderService;

    public UserOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/orders")
    public String myOrders(@AuthenticationPrincipal FoodSlotPrincipal me, Model model) {
        model.addAttribute("orders", orderService.customerOrders(me.getId()));
        return "user/orders";
    }

    @GetMapping("/orders/{id}")
    public String receipt(@AuthenticationPrincipal FoodSlotPrincipal me, @PathVariable Integer id, Model model) {
        try {
            OrderDetailView view = orderService.receipt(me.getId(), id);
            model.addAttribute("order", view.getOrder());
            model.addAttribute("lines", view.getItems());
            return "user/order-confirmation";
        } catch (BusinessException ex) {
            return "redirect:/user/dashboard";
        }
    }
}
