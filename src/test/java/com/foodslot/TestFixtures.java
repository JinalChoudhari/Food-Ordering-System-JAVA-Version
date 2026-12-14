package com.foodslot;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

import com.foodslot.entity.Customer;
import com.foodslot.entity.FoodOrder;
import com.foodslot.entity.Location;
import com.foodslot.entity.MenuItem;
import com.foodslot.entity.OrderStatus;
import com.foodslot.entity.Restaurant;
import com.foodslot.entity.TimeSlot;

/** Small factory methods for in-memory entities used by the unit tests. */
public final class TestFixtures {

    /** "Now" of all unit tests: Monday 14 Dec 2026, 10:00. */
    public static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 14, 10, 0);

    private TestFixtures() { }

    public static Clock clockAt(LocalDateTime time) {
        ZoneId zone = ZoneId.systemDefault();
        return Clock.fixed(time.atZone(zone).toInstant(), zone);
    }

    public static Location location(int id) {
        Location l = new Location();
        l.setId(id);
        l.setLocationName("Area " + id);
        l.setCity("Pune");
        return l;
    }

    public static Restaurant restaurant(int id, Location location, boolean active) {
        Restaurant r = new Restaurant();
        r.setId(id);
        r.setName("Restaurant " + id);
        r.setLocation(location);
        r.setActive(active);
        return r;
    }

    public static TimeSlot slot(int id, Restaurant restaurant, LocalDate date, LocalTime start, LocalTime end,
                                int max, boolean available) {
        TimeSlot s = new TimeSlot();
        s.setId(id);
        s.setRestaurant(restaurant);
        s.setSlotDate(date);
        s.setStartTime(start);
        s.setEndTime(end);
        s.setMaxOrders(max);
        s.setAvailable(available);
        return s;
    }

    /** A bookable slot tomorrow 12:00-13:00. */
    public static TimeSlot tomorrowSlot(int id, Restaurant restaurant, int max) {
        return slot(id, restaurant, NOW.toLocalDate().plusDays(1), LocalTime.of(12, 0), LocalTime.of(13, 0), max, true);
    }

    public static MenuItem item(int id, Restaurant restaurant, String name, String price, boolean available) {
        MenuItem m = new MenuItem();
        m.setId(id);
        m.setRestaurant(restaurant);
        m.setItemName(name);
        m.setPrice(new BigDecimal(price));
        m.setAvailable(available);
        return m;
    }

    public static Customer customer(int id) {
        Customer c = new Customer();
        c.setId(id);
        c.setFullName("Customer " + id);
        c.setEmail("c" + id + "@example.com");
        c.setPassword("hash");
        return c;
    }

    public static FoodOrder order(int id, Customer customer, Restaurant restaurant, TimeSlot slot, OrderStatus status) {
        FoodOrder o = new FoodOrder();
        o.setId(id);
        o.setCustomer(customer);
        o.setRestaurant(restaurant);
        o.setSlot(slot);
        o.setLocation(restaurant.getLocation());
        o.setStatus(status);
        o.setTotalAmount(new BigDecimal("100.00"));
        o.setPlacedAt(NOW.minusHours(1));
        return o;
    }
}
