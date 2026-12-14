package com.foodslot.integration;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.foodslot.entity.Category;
import com.foodslot.entity.Customer;
import com.foodslot.entity.FoodOrder;
import com.foodslot.entity.OrderStatus;
import com.foodslot.entity.Location;
import com.foodslot.entity.MenuItem;
import com.foodslot.entity.Restaurant;
import com.foodslot.entity.RestaurantAdmin;
import com.foodslot.entity.SystemAdmin;
import com.foodslot.entity.TimeSlot;
import com.foodslot.repository.CategoryRepository;
import com.foodslot.repository.CustomerRepository;
import com.foodslot.repository.FoodOrderRepository;
import com.foodslot.repository.LocationRepository;
import com.foodslot.repository.LoginAttemptRepository;
import com.foodslot.repository.MenuItemRepository;
import com.foodslot.repository.OrderItemRepository;
import com.foodslot.repository.RestaurantAdminRepository;
import com.foodslot.repository.RestaurantRepository;
import com.foodslot.repository.SystemAdminRepository;
import com.foodslot.repository.TimeSlotRepository;

/** Creates / wipes real rows in the MySQL test schema (integration tests only). */
@Component
public class TestData {

    public static final String PASSWORD = "secret123";

    private final LocationRepository locations;
    private final RestaurantRepository restaurants;
    private final RestaurantAdminRepository restaurantAdmins;
    private final SystemAdminRepository systemAdmins;
    private final CategoryRepository categories;
    private final MenuItemRepository menuItems;
    private final TimeSlotRepository slots;
    private final CustomerRepository customers;
    private final FoodOrderRepository orders;
    private final OrderItemRepository orderItems;
    private final LoginAttemptRepository attempts;
    private final PasswordEncoder encoder;

    public TestData(LocationRepository locations, RestaurantRepository restaurants,
                    RestaurantAdminRepository restaurantAdmins, SystemAdminRepository systemAdmins,
                    CategoryRepository categories, MenuItemRepository menuItems, TimeSlotRepository slots,
                    CustomerRepository customers, FoodOrderRepository orders, OrderItemRepository orderItems,
                    LoginAttemptRepository attempts, PasswordEncoder encoder) {
        this.locations = locations;
        this.restaurants = restaurants;
        this.restaurantAdmins = restaurantAdmins;
        this.systemAdmins = systemAdmins;
        this.categories = categories;
        this.menuItems = menuItems;
        this.slots = slots;
        this.customers = customers;
        this.orders = orders;
        this.orderItems = orderItems;
        this.attempts = attempts;
        this.encoder = encoder;
    }

    /** Deletes everything in foreign-key order. */
    public void wipe() {
        orderItems.deleteAll();
        orders.deleteAll();
        menuItems.deleteAll();
        categories.deleteAll();
        slots.deleteAll();
        restaurantAdmins.deleteAll();
        restaurants.deleteAll();
        customers.deleteAll();
        systemAdmins.deleteAll();
        locations.deleteAll();
        attempts.deleteAll();
    }

    public Location location(String name) {
        Location l = new Location();
        l.setLocationName(name);
        l.setCity("Pune");
        return locations.save(l);
    }

    public Restaurant restaurant(String name, Location location) {
        Restaurant r = new Restaurant();
        r.setName(name);
        r.setLocation(location);
        r.setActive(true);
        return restaurants.save(r);
    }

    public RestaurantAdmin restaurantAdmin(Restaurant restaurant, String email) {
        RestaurantAdmin a = new RestaurantAdmin();
        a.setRestaurant(restaurant);
        a.setFullName("Admin of " + restaurant.getName());
        a.setEmail(email);
        a.setPassword(encoder.encode(PASSWORD));
        return restaurantAdmins.save(a);
    }

    public SystemAdmin systemAdmin(String email) {
        SystemAdmin a = new SystemAdmin();
        a.setFullName("Sys Admin");
        a.setEmail(email);
        a.setPassword(encoder.encode(PASSWORD));
        return systemAdmins.save(a);
    }

    public Customer customer(String email) {
        Customer c = new Customer();
        c.setFullName("Customer " + email);
        c.setEmail(email);
        c.setPhone("9876543210");
        c.setPassword(encoder.encode(PASSWORD));
        return customers.save(c);
    }

    public Category category(Restaurant r, String name) {
        Category c = new Category();
        c.setRestaurant(r);
        c.setCategoryName(name);
        return categories.save(c);
    }

    public MenuItem item(Restaurant r, Category c, String name, String price) {
        MenuItem m = new MenuItem();
        m.setRestaurant(r);
        m.setCategory(c);
        m.setItemName(name);
        m.setPrice(new BigDecimal(price));
        m.setAvailable(true);
        return menuItems.save(m);
    }

    /** Slot tomorrow 12:00-13:00 (always in the future, whatever time the tests run). */
    public TimeSlot tomorrowSlot(Restaurant r, int max) {
        return slot(r, LocalDate.now().plusDays(1), LocalTime.of(12, 0), LocalTime.of(13, 0), max);
    }

    public TimeSlot slot(Restaurant r, LocalDate date, LocalTime start, LocalTime end, int max) {
        TimeSlot s = new TimeSlot();
        s.setRestaurant(r);
        s.setSlotDate(date);
        s.setStartTime(start);
        s.setEndTime(end);
        s.setMaxOrders(max);
        s.setAvailable(true);
        return slots.save(s);
    }

    public TimeSlotRepository slotRepository() {
        return slots;
    }

    /** Inserts an order row directly (bypasses the validation pipeline - e.g. for already expired slots). */
    public FoodOrder rawOrder(Customer c, Restaurant r, TimeSlot slot, OrderStatus status) {
        FoodOrder o = new FoodOrder();
        o.setCustomer(c);
        o.setRestaurant(r);
        o.setSlot(slot);
        o.setLocation(r.getLocation());
        o.setTotalAmount(new BigDecimal("100.00"));
        o.setStatus(status);
        return orders.save(o);
    }
}
