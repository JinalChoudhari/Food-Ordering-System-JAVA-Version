package com.foodslot.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.foodslot.dto.AdminForm;
import com.foodslot.dto.CustomerRow;
import com.foodslot.dto.LocationForm;
import com.foodslot.dto.OrderRow;
import com.foodslot.dto.RestaurantForm;
import com.foodslot.dto.RestaurantRow;
import com.foodslot.entity.Customer;
import com.foodslot.entity.Location;
import com.foodslot.entity.OrderStatus;
import com.foodslot.entity.Restaurant;
import com.foodslot.entity.RestaurantAdmin;
import com.foodslot.exception.BusinessException;
import com.foodslot.repository.CustomerRepository;
import com.foodslot.repository.FoodOrderRepository;
import com.foodslot.repository.LocationRepository;
import com.foodslot.repository.RestaurantAdminRepository;
import com.foodslot.repository.RestaurantRepository;
import com.foodslot.util.Validators;

/** Platform management for the system admin: restaurants, locations, restaurant admins and customers. */
@Service
public class SystemAdminService {

    private final RestaurantRepository restaurants;
    private final LocationRepository locations;
    private final RestaurantAdminRepository admins;
    private final CustomerRepository customers;
    private final FoodOrderRepository orders;
    private final OrderService orderService;
    private final PasswordEncoder encoder;

    public SystemAdminService(RestaurantRepository restaurants, LocationRepository locations,
                              RestaurantAdminRepository admins, CustomerRepository customers,
                              FoodOrderRepository orders, OrderService orderService, PasswordEncoder encoder) {
        this.restaurants = restaurants;
        this.locations = locations;
        this.admins = admins;
        this.customers = customers;
        this.orders = orders;
        this.orderService = orderService;
        this.encoder = encoder;
    }

    // ═══════════════════════ RESTAURANTS ═══════════════════════

    @Transactional(readOnly = true)
    public List<RestaurantRow> restaurantRows() {
        List<RestaurantRow> rows = new ArrayList<>();
        for (Restaurant r : restaurants.findAllWithLocation()) {
            rows.add(new RestaurantRow(r, orders.countByRestaurantId(r.getId()), admins.countByRestaurantId(r.getId())));
        }
        return rows;
    }

    @Transactional(readOnly = true)
    public Restaurant findRestaurant(Integer id) {
        return restaurants.findById(id).orElseThrow(() -> BusinessException.notFound("Restaurant not found."));
    }

    @Transactional
    public String addRestaurant(RestaurantForm f) {
        Restaurant r = new Restaurant();
        applyRestaurant(r, f);
        restaurants.save(r);
        return "Restaurant \"" + r.getName() + "\" added.";
    }

    @Transactional
    public String updateRestaurant(Integer id, RestaurantForm f) {
        Restaurant r = findRestaurant(id);
        applyRestaurant(r, f);
        return "Restaurant \"" + r.getName() + "\" updated.";
    }

    @Transactional
    public String toggleRestaurant(Integer id) {
        Restaurant r = findRestaurant(id);
        r.setActive(!r.isActive());
        return "Restaurant status updated.";
    }

    @Transactional
    public String deleteRestaurant(Integer id) {
        Restaurant r = findRestaurant(id);
        long active = orders.countByRestaurantId(id)
                - orders.countByRestaurantIdAndStatus(id, OrderStatus.COMPLETED)
                - orders.countByRestaurantIdAndStatus(id, OrderStatus.CANCELLED);
        if (active > 0) {
            throw new BusinessException("Cannot delete: restaurant has active orders.");
        }
        restaurants.delete(r);
        return "Restaurant deleted.";
    }

    private void applyRestaurant(Restaurant r, RestaurantForm f) {
        String name = f.getName() == null ? "" : f.getName().trim();
        if (name.isEmpty() || f.getLocationId() == null || f.getLocationId() <= 0) {
            throw new BusinessException("Restaurant name and location are required.");
        }
        String phone = Validators.trimToNull(f.getContactPhone());
        if (phone != null && !Validators.isPhone(phone)) {
            throw new BusinessException("Please enter a valid 10-digit phone number.");
        }
        String email = Validators.trimToNull(f.getEmail());
        if (email != null && !Validators.isEmail(email)) {
            throw new BusinessException("Please enter a valid email address.");
        }
        Location location = locations.findById(f.getLocationId())
                .orElseThrow(() -> new BusinessException("Please select a valid location."));
        r.setName(name);
        r.setDescription(Validators.trimToNull(f.getDescription()));
        r.setLocation(location);
        r.setContactPhone(phone == null ? null : phone.replaceAll("\\s+", ""));
        r.setEmail(email);
    }

    // ═══════════════════════ LOCATIONS ═══════════════════════

    @Transactional(readOnly = true)
    public List<Location> locations() {
        List<Location> list = locations.findAllOrderByCityAndName();
        list.forEach(l -> l.getRestaurants().size());   // initialise for the view
        return list;
    }

    @Transactional(readOnly = true)
    public Location findLocation(Integer id) {
        return locations.findById(id).orElseThrow(() -> BusinessException.notFound("Location not found."));
    }

    @Transactional
    public String addLocation(LocationForm f) {
        Location l = new Location();
        applyLocation(l, f);
        locations.save(l);
        return "Location \"" + l.getDisplayName() + "\" added.";
    }

    @Transactional
    public String updateLocation(Integer id, LocationForm f) {
        Location l = findLocation(id);
        applyLocation(l, f);
        return "Location \"" + l.getDisplayName() + "\" updated.";
    }

    @Transactional
    public String deleteLocation(Integer id) {
        Location l = findLocation(id);
        long count = restaurants.countByLocationId(id);
        if (count > 0) {
            throw new BusinessException("Cannot delete: " + count + " restaurant(s) are in this location.");
        }
        locations.delete(l);
        return "Location deleted.";
    }

    private void applyLocation(Location l, LocationForm f) {
        String name = f.getLocationName() == null ? "" : f.getLocationName().trim();
        String city = f.getCity() == null ? "" : f.getCity().trim();
        if (name.isEmpty() || city.isEmpty()) {
            throw new BusinessException("Both fields are required.");
        }
        l.setLocationName(name);
        l.setCity(city);
    }

    // ═══════════════════════ RESTAURANT ADMINS ═══════════════════════

    @Transactional(readOnly = true)
    public List<RestaurantAdmin> admins() {
        return admins.findAllWithRestaurant();
    }

    @Transactional(readOnly = true)
    public RestaurantAdmin findAdmin(Integer id) {
        return admins.findById(id).orElseThrow(() -> BusinessException.notFound("Admin account not found."));
    }

    @Transactional
    public String addAdmin(AdminForm f) {
        String name = f.getFullName() == null ? "" : f.getFullName().trim();
        String email = f.getEmail() == null ? "" : f.getEmail().trim().toLowerCase();
        String password = f.getPassword() == null ? "" : f.getPassword();
        if (name.isEmpty() || email.isEmpty() || password.isEmpty() || f.getRestaurantId() == null || f.getRestaurantId() <= 0) {
            throw new BusinessException("All fields are required.");
        }
        if (!Validators.isStrongPassword(password)) {
            throw new BusinessException("Password must be at least 6 characters.");
        }
        if (!Validators.isEmail(email)) {
            throw new BusinessException("Please enter a valid email address.");
        }
        if (admins.existsByEmailIgnoreCase(email)) {
            throw BusinessException.conflict("An admin with this email already exists.");
        }
        Restaurant restaurant = findRestaurant(f.getRestaurantId());

        RestaurantAdmin a = new RestaurantAdmin();
        a.setFullName(name);
        a.setEmail(email);
        a.setRestaurant(restaurant);
        a.setPassword(encoder.encode(password));
        admins.save(a);
        return "Admin \"" + name + "\" added.";
    }

    @Transactional
    public String updateAdmin(Integer id, AdminForm f) {
        RestaurantAdmin a = findAdmin(id);
        String name = f.getFullName() == null ? "" : f.getFullName().trim();
        String email = f.getEmail() == null ? "" : f.getEmail().trim().toLowerCase();
        if (name.isEmpty() || email.isEmpty() || f.getRestaurantId() == null || f.getRestaurantId() <= 0) {
            throw new BusinessException("All fields are required.");
        }
        if (!Validators.isEmail(email)) {
            throw new BusinessException("Please enter a valid email address.");
        }
        if (admins.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw BusinessException.conflict("An admin with this email already exists.");
        }
        String password = f.getPassword();
        if (password != null && !password.isEmpty()) {
            if (!Validators.isStrongPassword(password)) {
                throw new BusinessException("Password must be at least 6 characters.");
            }
            a.setPassword(encoder.encode(password));
        }
        a.setFullName(name);
        a.setEmail(email);
        a.setRestaurant(findRestaurant(f.getRestaurantId()));
        return "Admin \"" + name + "\" updated.";
    }

    @Transactional
    public String deleteAdmin(Integer id) {
        admins.delete(findAdmin(id));
        return "Admin account removed.";
    }

    // ═══════════════════════ CUSTOMERS ═══════════════════════

    @Transactional(readOnly = true)
    public List<CustomerRow> customers(String search) {
        String q = Validators.trimToNull(search);
        List<Customer> list = q == null ? customers.findAllByOrderByCreatedAtDesc()
                : customers.search(Validators.escapeLike(q));
        Map<Integer, Object[]> stats = new HashMap<>();
        for (Object[] row : orders.customerStats(OrderStatus.CANCELLED)) {
            stats.put((Integer) row[0], row);
        }
        List<CustomerRow> rows = new ArrayList<>();
        for (Customer c : list) {
            Object[] s = stats.get(c.getId());
            rows.add(new CustomerRow(c, s == null ? 0L : (Long) s[1], s == null ? BigDecimal.ZERO : (BigDecimal) s[2]));
        }
        return rows;
    }

    @Transactional(readOnly = true)
    public CustomerRow customer(Integer id) {
        Customer c = customers.findById(id).orElseThrow(() -> BusinessException.notFound("Customer not found."));
        for (CustomerRow r : customers(null)) {
            if (r.getCustomer().getId().equals(c.getId())) return r;
        }
        return new CustomerRow(c, 0, BigDecimal.ZERO);
    }

    @Transactional(readOnly = true)
    public List<OrderRow> customerOrders(Integer id) {
        return orderService.customerOrders(id);
    }
}
