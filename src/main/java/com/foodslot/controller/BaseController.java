package com.foodslot.controller;

import java.util.function.Supplier;

import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.foodslot.exception.BusinessException;

/** Shared helpers for the server-rendered admin pages (post → flash message → redirect). */
public abstract class BaseController {

    /**
     * Runs a service action and stores its result as flash message.
     * Bean-validation errors and BusinessExceptions become the "error" flash message.
     */
    protected String perform(RedirectAttributes ra, BindingResult binding, String redirectUrl, Supplier<String> action) {
        if (binding != null && binding.hasErrors()) {
            ra.addFlashAttribute("error", firstError(binding));
            return "redirect:" + redirectUrl;
        }
        try {
            ra.addFlashAttribute("success", action.get());
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:" + redirectUrl;
    }

    protected static String firstError(BindingResult binding) {
        for (FieldError fe : binding.getFieldErrors()) {
            if (fe.isBindingFailure()) {
                return "Invalid value for \"" + fe.getField() + "\".";
            }
            if (fe.getDefaultMessage() != null) {
                return fe.getDefaultMessage();
            }
        }
        return "Please check the form and try again.";
    }
}
