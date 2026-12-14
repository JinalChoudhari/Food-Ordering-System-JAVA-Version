package com.foodslot.dto;

import com.foodslot.entity.Category;

public class CategoryRow {

    private Category category;
    private long itemCount;

    public CategoryRow(Category category, long itemCount) {
        this.category = category;
        this.itemCount = itemCount;
    }

        public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }
    public long getItemCount() { return itemCount; }
    public void setItemCount(long itemCount) { this.itemCount = itemCount; }
}
