package com.foodslot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CategoryForm {

    @NotBlank(message = "Category name is required.")
    @Size(max = 100, message = "Category name must be at most 100 characters.")
    private String categoryName;

        public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
}
