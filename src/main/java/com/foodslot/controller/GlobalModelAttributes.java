package com.foodslot.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.foodslot.security.FoodSlotPrincipal;

/** Makes the logged-in user available to every template as ${me}. */
@ControllerAdvice
public class GlobalModelAttributes {

    @ModelAttribute("me")
    public FoodSlotPrincipal me(@AuthenticationPrincipal FoodSlotPrincipal principal) {
        return principal;
    }
}
