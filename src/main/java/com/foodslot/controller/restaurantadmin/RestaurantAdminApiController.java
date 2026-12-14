package com.foodslot.controller.restaurantadmin;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.foodslot.dto.OrderItemView;
import com.foodslot.dto.StatusUpdateRequest;
import com.foodslot.security.FoodSlotPrincipal;
import com.foodslot.service.OrderQueryService;
import com.foodslot.service.RestaurantPortalService;

/** AJAX endpoints of the restaurant admin portal. */
@RestController
@RequestMapping("/restaurant-admin")
public class RestaurantAdminApiController {

    private final OrderQueryService orderQuery;
    private final RestaurantPortalService portal;

    public RestaurantAdminApiController(OrderQueryService orderQuery, RestaurantPortalService portal) {
        this.orderQuery = orderQuery;
        this.portal = portal;
    }

    /** Port of get_order_items.php */
    @GetMapping("/orders/{id}/items")
    public Map<String, Object> items(@AuthenticationPrincipal FoodSlotPrincipal me, @PathVariable Integer id) {
        List<Map<String, Object>> items = new ArrayList<>();
        for (OrderItemView v : orderQuery.itemsForRestaurant(id, me.getRestaurantId())) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("item_name", v.getItemName());
            m.put("quantity", v.getQuantity());
            m.put("unit_price", v.getUnitPrice());
            m.put("subtotal", v.getSubtotal());
            items.add(m);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("items", items);
        return body;
    }

    /** Port of update_order_status.php */
    @PostMapping("/orders/status")
    public Map<String, Object> updateStatus(@AuthenticationPrincipal FoodSlotPrincipal me,
                                            @RequestBody StatusUpdateRequest request) {
        portal.updateOrderStatus(me.getRestaurantId(), request.getOrderId(), request.getStatus());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", true);
        return body;
    }
}
