package com.foodslot.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.foodslot.entity.Customer;
import com.foodslot.entity.FoodOrder;
import com.foodslot.entity.Location;
import com.foodslot.entity.MenuItem;
import com.foodslot.entity.OrderStatus;
import com.foodslot.entity.Restaurant;
import com.foodslot.entity.TimeSlot;
import com.foodslot.repository.CustomerRepository;
import com.foodslot.repository.FoodOrderRepository;

/** Authentication, authorisation, CSRF, lockout and ownership rules through the real filter chains. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired TestData data;
    @Autowired CustomerRepository customers;
    @Autowired FoodOrderRepository orders;

    Location location;
    Restaurant restaurantA;
    Restaurant restaurantB;

    @BeforeEach
    void setUp() {
        data.wipe();
        location = data.location("Baner");
        restaurantA = data.restaurant("Restaurant A", location);
        restaurantB = data.restaurant("Restaurant B", location);
        data.restaurantAdmin(restaurantA, "admin.a@test.com");
        data.restaurantAdmin(restaurantB, "admin.b@test.com");
        data.systemAdmin("sys@test.com");
        data.customer("cust@test.com");
    }

    private MockHttpSession login(String url, String email, String password) throws Exception {
        MvcResult r = mvc.perform(post(url).param("email", email).param("password", password).with(csrf()))
                .andReturn();
        MockHttpSession session = (MockHttpSession) r.getRequest().getSession(false);
        assertThat(session).as("session after login").isNotNull();
        return session;
    }

    // ---------------------------------------------------------------- public pages / protection

    @Test
    void publicPagesAreReachable() throws Exception {
        for (String url : new String[] {"/", "/user/login", "/user/register", "/restaurant-admin/login", "/system-admin/login"}) {
            mvc.perform(get(url)).andExpect(status().isOk());
        }
    }

    @Test
    void protectedPagesRedirectToTheirOwnLoginPage() throws Exception {
        mvc.perform(get("/user/dashboard")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("http://localhost/user/login"));
        mvc.perform(get("/user/orders")).andExpect(redirectedUrl("http://localhost/user/login"));
        mvc.perform(get("/restaurant-admin/dashboard")).andExpect(redirectedUrl("http://localhost/restaurant-admin/login"));
        mvc.perform(get("/restaurant-admin/menu-items")).andExpect(redirectedUrl("http://localhost/restaurant-admin/login"));
        mvc.perform(get("/system-admin/dashboard")).andExpect(redirectedUrl("http://localhost/system-admin/login"));
        mvc.perform(get("/system-admin/customers")).andExpect(redirectedUrl("http://localhost/system-admin/login"));
    }

    @Test
    void postWithoutCsrfTokenIsForbidden() throws Exception {
        mvc.perform(post("/user/login").param("email", "cust@test.com").param("password", TestData.PASSWORD))
                .andExpect(status().isForbidden());
        mvc.perform(post("/user/place-order").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    // ---------------------------------------------------------------- login for the three portals

    @Test
    void customerLoginSucceedsAndOpensDashboard() throws Exception {
        MvcResult r = mvc.perform(post("/user/login").param("email", "cust@test.com")
                .param("password", TestData.PASSWORD).with(csrf()))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/user/dashboard?welcome")).andReturn();
        MockHttpSession session = (MockHttpSession) r.getRequest().getSession(false);

        mvc.perform(get("/user/dashboard").session(session)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Welcome back")));
    }

    @Test
    void restaurantAdminAndSystemAdminCanLogIn() throws Exception {
        mvc.perform(post("/restaurant-admin/login").param("email", "admin.a@test.com")
                .param("password", TestData.PASSWORD).with(csrf()))
                .andExpect(redirectedUrl("/restaurant-admin/dashboard"));
        mvc.perform(post("/system-admin/login").param("email", "sys@test.com")
                .param("password", TestData.PASSWORD).with(csrf()))
                .andExpect(redirectedUrl("/system-admin/dashboard"));
    }

    @Test
    void wrongPasswordShowsRemainingAttemptsAndFiveFailuresLockTheIp() throws Exception {
        for (int i = 1; i <= 4; i++) {
            mvc.perform(post("/user/login").param("email", "cust@test.com").param("password", "wrong").with(csrf()))
                    .andExpect(redirectedUrl("/user/login?error&left=" + (5 - i)));
        }
        // 5th failure -> locked
        mvc.perform(post("/user/login").param("email", "cust@test.com").param("password", "wrong").with(csrf()))
                .andExpect(redirectedUrl("/user/login?locked"));
        // even the correct password is refused while locked
        mvc.perform(post("/user/login").param("email", "cust@test.com").param("password", TestData.PASSWORD).with(csrf()))
                .andExpect(redirectedUrl("/user/login?locked"));
    }

    // ---------------------------------------------------------------- role separation

    @Test
    void customerSessionCannotOpenAdminPortals() throws Exception {
        MockHttpSession customer = login("/user/login", "cust@test.com", TestData.PASSWORD);
        mvc.perform(get("/restaurant-admin/dashboard").session(customer))
                .andExpect(redirectedUrl("http://localhost/restaurant-admin/login"));
        mvc.perform(get("/system-admin/dashboard").session(customer))
                .andExpect(redirectedUrl("http://localhost/system-admin/login"));
    }

    @Test
    void restaurantAdminSessionCannotOpenCustomerOrSystemPages() throws Exception {
        MockHttpSession admin = login("/restaurant-admin/login", "admin.a@test.com", TestData.PASSWORD);
        mvc.perform(get("/restaurant-admin/dashboard").session(admin)).andExpect(status().isOk());
        mvc.perform(get("/user/dashboard").session(admin)).andExpect(redirectedUrl("http://localhost/user/login"));
        mvc.perform(get("/system-admin/restaurants").session(admin))
                .andExpect(redirectedUrl("http://localhost/system-admin/login"));
    }

    @Test
    void logoutEndsOnlyThatPortalsSession() throws Exception {
        MockHttpSession session = login("/user/login", "cust@test.com", TestData.PASSWORD);
        mvc.perform(post("/user/logout").session(session).with(csrf()))
                .andExpect(redirectedUrl("/user/login?logout"));
        mvc.perform(get("/user/dashboard").session(session)).andExpect(redirectedUrl("http://localhost/user/login"));
    }

    // ---------------------------------------------------------------- restaurant isolation

    @Test
    void restaurantAdminSeesOnlyOwnOrders() throws Exception {
        Customer c = customers.findByEmailIgnoreCase("cust@test.com").orElseThrow();
        TimeSlot slotB = data.tomorrowSlot(restaurantB, 5);
        MenuItem item = data.item(restaurantB, null, "Pizza", "200.00");
        FoodOrder orderOfB = data.rawOrder(c, restaurantB, slotB, OrderStatus.PENDING);

        MockHttpSession adminA = login("/restaurant-admin/login", "admin.a@test.com", TestData.PASSWORD);

        // detail page of a foreign order -> back to the list
        mvc.perform(get("/restaurant-admin/orders/" + orderOfB.getId()).session(adminA))
                .andExpect(redirectedUrl("/restaurant-admin/orders"));
        // AJAX items of a foreign order -> 404 JSON
        mvc.perform(get("/restaurant-admin/orders/" + orderOfB.getId() + "/items").session(adminA))
                .andExpect(status().isNotFound());
        // status change of a foreign order -> rejected and unchanged
        mvc.perform(post("/restaurant-admin/orders/status").session(adminA).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"order_id\":" + orderOfB.getId() + ",\"status\":\"confirmed\"}"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.error").value("Order not found."));
        assertThat(orders.findById(orderOfB.getId()).orElseThrow().getStatus()).isEqualTo(OrderStatus.PENDING);

        // admin B may change it
        MockHttpSession adminB = login("/restaurant-admin/login", "admin.b@test.com", TestData.PASSWORD);
        mvc.perform(post("/restaurant-admin/orders/status").session(adminB).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"order_id\":" + orderOfB.getId() + ",\"status\":\"confirmed\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
        assertThat(orders.findById(orderOfB.getId()).orElseThrow().getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(item.getId()).isNotNull();
    }

    // ---------------------------------------------------------------- order API over HTTP

    @Test
    void customerCanPlaceAndCancelAnOrderThroughTheJsonApi() throws Exception {
        TimeSlot slot = data.tomorrowSlot(restaurantA, 5);
        MenuItem item = data.item(restaurantA, null, "Burger", "160.00");
        MockHttpSession session = login("/user/login", "cust@test.com", TestData.PASSWORD);

        String body = "{\"restaurant_id\":" + restaurantA.getId() + ",\"location_id\":" + location.getId()
                + ",\"slot_id\":" + slot.getId() + ",\"notes\":\"\",\"items\":[{\"item_id\":" + item.getId()
                + ",\"quantity\":2,\"unit_price\":0.01}]}";                      // the tampered price is ignored

        MvcResult placed = mvc.perform(post("/user/place-order").session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.total").value(320.0)).andReturn();

        int orderId = Integer.parseInt(placed.getResponse().getContentAsString()
                .replaceAll(".*\"order_id\":(\\d+).*", "$1"));

        // same slot again -> duplicate rule
        mvc.perform(post("/user/place-order").session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());

        mvc.perform(get("/user/orders/" + orderId).session(session)).andExpect(status().isOk());
        mvc.perform(post("/user/cancel-order").session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"order_id\":" + orderId + "}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
        assertThat(orders.findById(orderId).orElseThrow().getStatus()).isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    void customerCannotReadAnotherCustomersReceipt() throws Exception {
        Customer other = data.customer("other@test.com");
        TimeSlot slot = data.tomorrowSlot(restaurantA, 5);
        FoodOrder foreign = data.rawOrder(other, restaurantA, slot, OrderStatus.PENDING);

        MockHttpSession session = login("/user/login", "cust@test.com", TestData.PASSWORD);
        mvc.perform(get("/user/orders/" + foreign.getId()).session(session))
                .andExpect(redirectedUrl("/user/dashboard"));
    }

    @Test
    void checkSlotEndpointReturnsOnlyBookableSlots() throws Exception {
        data.tomorrowSlot(restaurantA, 2);
        MockHttpSession session = login("/user/login", "cust@test.com", TestData.PASSWORD);
        mvc.perform(get("/user/check-slot").param("restaurant_id", String.valueOf(restaurantA.getId())).session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slots.length()").value(1))
                .andExpect(jsonPath("$.slots[0].remaining").value(2))
                .andExpect(jsonPath("$.slots[0].is_full").value(false));
    }

    @Test
    void registrationCreatesAHashedCustomerAndRejectsDuplicates() throws Exception {
        mvc.perform(post("/user/register").with(csrf())
                .param("fullName", "New Person").param("email", "new@test.com").param("phone", "9876501234")
                .param("password", "abcdef").param("confirmPassword", "abcdef"))
                .andExpect(redirectedUrl("/user/login"));
        Customer saved = customers.findByEmailIgnoreCase("new@test.com").orElseThrow();
        assertThat(saved.getPassword()).startsWith("$2").isNotEqualTo("abcdef");

        mvc.perform(post("/user/register").with(csrf())
                .param("fullName", "Again").param("email", "NEW@test.com")
                .param("password", "abcdef").param("confirmPassword", "abcdef"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("already exists")));
    }
}
