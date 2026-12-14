package com.foodslot.dto;

import java.util.List;

import com.foodslot.entity.MenuItem;

public class MenuCategoryView {

    private String name;
    private List<MenuItem> items;

    public MenuCategoryView(String name, List<MenuItem> items) {
        this.name = name;
        this.items = items;
    }

        public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public List<MenuItem> getItems() { return items; }
    public void setItems(List<MenuItem> items) { this.items = items; }
}
