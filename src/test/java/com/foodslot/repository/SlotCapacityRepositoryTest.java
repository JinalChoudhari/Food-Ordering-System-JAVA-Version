package com.foodslot.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import com.foodslot.entity.Customer;
import com.foodslot.entity.FoodOrder;
import com.foodslot.entity.Location;
import com.foodslot.entity.OrderStatus;
import com.foodslot.entity.Restaurant;
import com.foodslot.entity.TimeSlot;

/** Repository queries against the real MySQL test schema (rolled back after every test). */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class SlotCapacityRepositoryTest {

    @Autowired LocationRepository locations;
    @Autowired RestaurantRepository restaurants;
    @Autowired TimeSlotRepository slots;
    @Autowired CustomerRepository customers;
    @Autowired FoodOrderRepository orders;

    private Restaurant newRestaurant() {
        Location l = new Location();
        l.setLocationName("Baner");
        l.setCity("Pune");
        locations.save(l);
        Restaurant r = new Restaurant();
        r.setName("R");
        r.setLocation(l);
        return restaurants.save(r);
    }

    private TimeSlot newSlot(Restaurant r, LocalTime start, LocalTime end) {
        TimeSlot s = new TimeSlot();
        s.setRestaurant(r);
        s.setSlotDate(LocalDate.now().plusDays(1));
        s.setStartTime(start);
        s.setEndTime(end);
        s.setMaxOrders(3);
        return slots.save(s);
    }

    private Customer newCustomer(String email) {
        Customer c = new Customer();
        c.setFullName("C");
        c.setEmail(email);
        c.setPassword("x");
        return customers.save(c);
    }

    private FoodOrder newOrder(Customer c, Restaurant r, TimeSlot s, OrderStatus status) {
        FoodOrder o = new FoodOrder();
        o.setCustomer(c);
        o.setRestaurant(r);
        o.setSlot(s);
        o.setLocation(r.getLocation());
        o.setTotalAmount(new BigDecimal("50.00"));
        o.setStatus(status);
        return orders.saveAndFlush(o);
    }

    @Test
    void capacityCountIgnoresCancelledOrders() {
        Restaurant r = newRestaurant();
        TimeSlot s = newSlot(r, LocalTime.of(12, 0), LocalTime.of(13, 0));
        Customer a = newCustomer("a@x.com");
        Customer b = newCustomer("b@x.com");
        Customer c = newCustomer("c@x.com");
        newOrder(a, r, s, OrderStatus.PENDING);
        newOrder(b, r, s, OrderStatus.COMPLETED);
        newOrder(c, r, s, OrderStatus.CANCELLED);

        assertThat(orders.countActiveBySlot(s.getId(), OrderStatus.CANCELLED)).isEqualTo(2);
    }

    @Test
    void statusEnumIsStoredAsLowercaseDatabaseValue() {
        Restaurant r = newRestaurant();
        TimeSlot s = newSlot(r, LocalTime.of(12, 0), LocalTime.of(13, 0));
        FoodOrder o = newOrder(newCustomer("e@x.com"), r, s, OrderStatus.PREPARING);
        orders.flush();
        assertThat(orders.findById(o.getId()).orElseThrow().getStatus()).isEqualTo(OrderStatus.PREPARING);
        assertThat(orders.countByStatus(OrderStatus.PREPARING)).isEqualTo(1);
    }

    @Test
    void groupedSlotCountsAndDuplicateLookupWork() {
        Restaurant r = newRestaurant();
        TimeSlot s1 = newSlot(r, LocalTime.of(12, 0), LocalTime.of(13, 0));
        TimeSlot s2 = newSlot(r, LocalTime.of(14, 0), LocalTime.of(15, 0));
        Customer a = newCustomer("a@x.com");
        Customer b = newCustomer("b@x.com");
        FoodOrder first = newOrder(a, r, s1, OrderStatus.PENDING);
        newOrder(b, r, s1, OrderStatus.CONFIRMED);

        List<Object[]> counts = orders.countActiveBySlots(List.of(s1.getId(), s2.getId()), OrderStatus.CANCELLED);
        assertThat(counts).hasSize(1);                       // s2 has no orders
        assertThat(counts.get(0)[0]).isEqualTo(s1.getId());
        assertThat(counts.get(0)[1]).isEqualTo(2L);

        assertThat(orders.findActiveDuplicateIds(a.getId(), s1.getId(), r.getId(), OrderStatus.CANCELLED))
                .containsExactly(first.getId());
        assertThat(orders.findActiveDuplicateIds(a.getId(), s2.getId(), r.getId(), OrderStatus.CANCELLED)).isEmpty();
    }

    @Test
    void overlapQueryDetectsOverlapsButNotTouchingSlots() {
        Restaurant r = newRestaurant();
        TimeSlot s = newSlot(r, LocalTime.of(12, 0), LocalTime.of(13, 0));
        LocalDate d = s.getSlotDate();
        assertThat(slots.countOverlapping(r.getId(), d, LocalTime.of(12, 30), LocalTime.of(13, 30))).isEqualTo(1);
        assertThat(slots.countOverlapping(r.getId(), d, LocalTime.of(11, 0), LocalTime.of(12, 0))).isZero();   // touches
        assertThat(slots.countOverlapping(r.getId(), d, LocalTime.of(13, 0), LocalTime.of(14, 0))).isZero();   // touches
    }

    @Test
    void slotCanBeLockedForUpdateInsideATransaction() {
        Restaurant r = newRestaurant();
        TimeSlot s = newSlot(r, LocalTime.of(12, 0), LocalTime.of(13, 0));
        assertThat(slots.findForUpdate(s.getId(), r.getId())).isPresent();
        assertThat(slots.findForUpdate(s.getId(), r.getId() + 999)).isEmpty();
    }
}
