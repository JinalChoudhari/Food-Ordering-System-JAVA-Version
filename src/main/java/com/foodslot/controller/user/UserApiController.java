package com.foodslot.controller.user;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.foodslot.dto.IdRequest;
import com.foodslot.dto.PlaceOrderRequest;
import com.foodslot.dto.PlacedOrder;
import com.foodslot.dto.SlotJson;
import com.foodslot.entity.Restaurant;
import com.foodslot.exception.BusinessException;
import com.foodslot.repository.RestaurantRepository;
import com.foodslot.security.FoodSlotPrincipal;
import com.foodslot.service.OrderService;
import com.foodslot.service.SlotService;

/** JSON endpoints used by the customer pages (all require a logged-in customer and a CSRF token). */
@RestController
@RequestMapping("/user")
public class UserApiController {

    private final SlotService slotService;
    private final OrderService orderService;
    private final RestaurantRepository restaurants;

    public UserApiController(SlotService slotService, OrderService orderService, RestaurantRepository restaurants) {
        this.slotService = slotService;
        this.orderService = orderService;
        this.restaurants = restaurants;
    }

    /** Real-time slot availability for a restaurant (port of check_slot.php). */
    @GetMapping("/check-slot")
    public Map<String, Object> checkSlot(@RequestParam("restaurant_id") Integer restaurantId) {
        Restaurant r = restaurants.findById(restaurantId)
                .filter(Restaurant::isActive)
                .orElseThrow(() -> BusinessException.notFound("Restaurant not found."));
        List<SlotJson> slots = slotService.bookableSlotsJson(r.getId());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("restaurant_id", r.getId());
        body.put("slots", slots);
        return body;
    }

    /** Port of place_order.php - all validation and locking happens in OrderService. */
    @PostMapping("/place-order")
    public Map<String, Object> placeOrder(@AuthenticationPrincipal FoodSlotPrincipal me,
                                          @RequestBody PlaceOrderRequest request) {
        PlacedOrder placed = orderService.placeOrder(me.getId(), request);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", true);
        body.put("order_id", placed.orderId());
        body.put("total", placed.total());
        body.put("redirect", "/user/orders/" + placed.orderId());
        return body;
    }

    /** Port of cancel_order.php */
    @PostMapping("/cancel-order")
    public Map<String, Object> cancelOrder(@AuthenticationPrincipal FoodSlotPrincipal me,
                                           @RequestBody IdRequest request) {
        orderService.cancelByCustomer(me.getId(), request.getOrderId());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", true);
        body.put("message", "Order cancelled successfully.");
        return body;
    }
}
