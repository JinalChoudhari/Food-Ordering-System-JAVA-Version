# FoodSlot — Java / Spring Boot edition

**Location & Time-Slot Based Food Ordering System** — a complete migration of the original
PHP / MySQL FoodSlot application to **Java 17 + Spring Boot 3**, keeping the same features,
business rules, database design and visual identity.

FoodSlot is *not* a normal delivery app: customers pick a **location → restaurant → time slot**,
and every slot has a **maximum number of orders**, so a kitchen never receives more orders than it can handle.

| Portal | URL | Purpose |
|---|---|---|
| Landing page | http://localhost:8080/ | Public home |
| Customer | http://localhost:8080/user/login | Browse, order, track |
| Restaurant Admin | http://localhost:8080/restaurant-admin/login | Orders, slots, menu (own restaurant only) |
| System Admin | http://localhost:8080/system-admin/login | Whole platform |

---

## 1. Demo logins (created by the SQL file)

| Portal | E-mail | Password |
|---|---|---|
| Customer | `customer@example.com` | `customer123` |
| Restaurant Admin — Spice Garden | `spice.admin@example.com` | `restaurant123` |
| Restaurant Admin — The Burger Co. | `burger.admin@example.com` | `restaurant123` |
| Restaurant Admin — Café Delight | `cafe.admin@example.com` | `restaurant123` |
| System Admin | `admin@foodsystem.com` | `admin123` |

All passwords are stored as BCrypt hashes. **Change them before any real deployment.**

---

## 2. Prerequisites

* **JDK 17** (JDK 21 also works; the project targets Java 17)
* **Maven 3.8+** (IntelliJ IDEA ships with a bundled Maven — no separate install needed)
* **MySQL 8** (MySQL Server, or XAMPP/MariaDB-compatible MySQL 8 — MySQL Workbench or phpMyAdmin for browsing)
* **IntelliJ IDEA** (Community or Ultimate)

Check your setup:

```bash
java -version      # 17 or newer
mvn -version       # 3.8 or newer (optional if you use IntelliJ's bundled Maven)
mysql --version    # 8.x
```

---

## 3. Database setup

The application uses a **new database named `foodslot_java_db`**, so the original PHP database
(`food_ordering_system`) is never touched and both can live side by side.

**Option A — command line**

```bash
mysql -u root -p < database/foodslot_java_db.sql
```

**Option B — MySQL Workbench:** *File → Run SQL Script…* → choose `database/foodslot_java_db.sql`.

**Option C — phpMyAdmin (XAMPP):** *Import* tab → choose `database/foodslot_java_db.sql` → *Go*.

The script creates the database, the 10 original tables (`locations, users, restaurants,
restaurant_admins, system_admins, categories, menu_items, time_slots, orders, order_items`),
the support table `login_attempts`, indexes, the two original views (`available_slots`, `order_summary`),
the original sample data and the demo accounts / menu items above.

> Sample time slots are generated for **today and the next 3 days**, so the demo works whatever time you import.
> To start over: `DROP DATABASE foodslot_java_db;` and import the script again.

Hibernate never changes the schema (`spring.jpa.hibernate.ddl-auto=none`).

---

## 4. Configuration (environment variables)

Nothing secret is stored in the source code. `application.properties` reads environment variables
and falls back to local defaults. See **`.env.example`** for the complete list.

| Variable | Default | Meaning |
|---|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/foodslot_java_db?...` | JDBC URL |
| `DB_USERNAME` | `root` | MySQL user |
| `DB_PASSWORD` | *(empty)* | MySQL password (XAMPP root has none) |
| `APP_TIMEZONE` | `Asia/Kolkata` | Business time zone — **must match the MySQL server time zone** |
| `SERVER_PORT` | `8080` | HTTP port |
| `CLEANUP_ENABLED` | `true` | Switch the scheduled cleanup on/off |
| `CLEANUP_CRON` | `0 0 * * * *` | Cleanup schedule (Spring cron: sec min hour day month weekday) |

Business rules (all default to the original PHP values) live under the `foodslot.*` keys of
`application.properties`: login attempts (5 / 15 min), orders per customer (5 / 10 min), max 20 distinct items,
max quantity 50, cancellation cut-off (30 min), stale-order age (2 h).

---

## 5. Run it in IntelliJ IDEA

1. **File → Open…** and select the project folder (the one containing `pom.xml`). Let IntelliJ import the Maven project.
2. **File → Project Structure → Project SDK:** choose JDK 17+.
3. Open **Run → Edit Configurations → FoodSlotApplication** and add environment variables if your MySQL differs from the defaults,
   e.g. `DB_USERNAME=root;DB_PASSWORD=yourpassword`.
4. Run `com.foodslot.FoodSlotApplication` (green ▶ next to `main`).
5. Open http://localhost:8080/.

**Without IntelliJ:**

```bash
export DB_USERNAME=root DB_PASSWORD=yourpassword      # Windows: set DB_USERNAME=root
mvn spring-boot:run
# or build a jar:
mvn clean package && java -jar target/foodslot-1.0.0.jar
```

---

## 6. Tests

```bash
mvn test
```

* **Unit tests** (Mockito, no database): order validation pipeline, order service, rate limiting,
  cleanup job, registration, restaurant portal rules.
* **Integration + repository tests** run against a **separate, throw-away MySQL schema** named
  `foodslot_java_test` that is created and dropped automatically (`application-test.properties`).
  They need a running MySQL server and the same `DB_USERNAME` / `DB_PASSWORD` variables.
  They never touch `foodslot_java_db`.

What is covered: registration & BCrypt hashing, the three login flows, 5-attempt lockout, CSRF,
role separation between the portals, restaurant-admin isolation, server-side price calculation,
duplicate orders, full / expired / closed slots, cancellation freeing capacity, the 5-orders-per-10-minutes limit,
the cleanup job, and the **concurrent booking test** (12 customers racing for the last position(s) of a slot —
exactly `capacity` orders are accepted).

---

## 7. How the core feature works — slot capacity & concurrency

`OrderService.placeOrder` runs in **one database transaction**:

1. lock the customer row (`SELECT … FOR UPDATE`) — serialises one customer's own orders;
2. order rate limit (max 5 non-cancelled orders in 10 minutes);
3. `OrderValidator`: restaurant exists/active/serves the location → **slot row locked with `PESSIMISTIC_WRITE`**,
   slot belongs to the restaurant, is open, not ended, not started, and `count(non-cancelled orders) < max_orders`
   → cart items exist, belong to the restaurant, are available, quantity 1–50, ≤ 20 distinct items,
   **prices read from the database** → duplicate check (same customer + slot + restaurant, not cancelled);
4. insert `orders` + `order_items`; total calculated on the server; commit.

Because the capacity count happens *after* the slot row lock inside the transaction, two customers can never
take the last position at the same time. Cancelling an order (customer, restaurant, or the cleanup job)
frees its position because only non-cancelled orders count.

---

## 8. Project structure

```
foodslot/
├── pom.xml
├── .env.example
├── database/foodslot_java_db.sql          schema + views + sample/demo data
├── docs/API.md                            endpoint reference
└── src/
    ├── main/java/com/foodslot/
    │   ├── FoodSlotApplication.java
    │   ├── config/        SecurityConfig (3 filter chains), AppProperties, ClockConfig
    │   ├── security/      principal, 3 UserDetailsServices, login rate-limit filter, handlers
    │   ├── controller/    user/, restaurantadmin/, systemadmin/  (+ JSON controllers)
    │   ├── service/       OrderService, SlotService, RateLimiterService, CleanupService, portal services
    │   ├── validator/     OrderValidator  (the order validation pipeline)
    │   ├── repository/    Spring Data JPA repositories (row locks, queries)
    │   ├── entity/        JPA entities (same table/column names as the SQL schema)
    │   ├── dto/           requests, forms, view models
    │   ├── exception/     BusinessException + JSON error handler
    │   ├── scheduler/     CleanupScheduler (@Scheduled)
    │   └── util/          Fmt (template formatting), Validators
    ├── main/resources/
    │   ├── application.properties
    │   ├── templates/     user/, restaurant-admin/, system-admin/, fragments/, error/
    │   └── static/        css/, js/, images/
    └── test/              unit, repository and integration tests
```

---

## 9. Feature overview

**Customer portal** — registration (validation, duplicate e-mail check, BCrypt), login/logout, location picker,
restaurant listing with live open-slot counts, restaurant menu by category, time-slot selection with remaining capacity
(refreshed every 30 s and re-checked before ordering), cart with quantities / subtotals / total, order placement,
confirmation & receipt page (printable), *My Orders* with cancellation (pending only, not within 30 min of the slot).

**Restaurant admin portal** (bound to exactly one restaurant) — dashboard (today's orders, pending / in-progress,
revenue), all orders with status/date filters, order detail page, expandable items (AJAX), AJAX status updates
(completed/cancelled orders are frozen), time-slot management (add with overlap / past / capacity checks,
open/close, delete when no active orders), menu items (add, **edit**, show/hide, delete), categories (add, **rename**, delete).

**System admin portal** — dashboard (platform totals, orders by status, top restaurants, recent orders),
restaurants (add, **edit**, enable/disable, delete), locations (add, **edit**, delete — shows the restaurants in each),
restaurant admin accounts (create, **edit** incl. reassign / reset password, delete), customers (search, detail with order history),
system-wide orders (filters, detail page).

**Scheduled cleanup** (replaces the PHP cron job) — every hour: cancels `pending` orders of slots that ended more than 2 hours ago
and closes slots whose end time has passed. Orders in any other status are never touched.

---

## 10. Security summary

BCrypt password hashing · Spring Security with **three independent filter chains** (one per portal, each with its own
session attribute, so a customer session can never open an admin page) · CSRF protection on every POST
(forms and `fetch` calls) · server-side Jakarta validation · parameterised JPA queries only · restaurant-admin
access restricted to their own restaurant on every operation · server-side price calculation · DB-backed login rate limit
(5 failed attempts / 15 min per IP) and order rate limit (5 / 10 min per customer) · duplicate-order detection ·
`HttpOnly` + `SameSite=Lax` session cookie · generic "invalid email or password" message (no account enumeration).

---

## 11. Differences from the PHP original (deliberate)

* **Per-portal look preserved**: customer pages use the warm gold theme, the restaurant admin keeps its dark/green theme and the system admin its purple theme — exactly as in the original.
* The original cart lives in the menu page; it still does (no separate cart page), so the ordering workflow is unchanged.
* `order rate limiting` was defined but never called in the PHP code — it is now enforced as specified.
* Login rate limiting and lockout apply to **all three** portals (the PHP version only had it on the customer login).
* Real locking: the PHP version locked a grouped query; here the slot row itself is locked, which is what actually prevents overbooking.
* Edit screens for menu items, categories, restaurants, locations and restaurant admins, a customer detail page and order detail pages were added because the project brief requires editing everywhere.
* A menu item that appears in past orders cannot be deleted (it would erase order history through `ON DELETE CASCADE`); hide it instead.
* Repeated lines of the same item in a cart are merged before validation.
* The menu page always uses the restaurant's own location, so a missing `location_id` in the URL cannot break ordering.
* Time-slot sample data covers four days instead of only "today" so the demo never expires.

---

## 12. Troubleshooting

| Problem | Fix |
|---|---|
| `Access denied for user 'root'` | Set `DB_USERNAME` / `DB_PASSWORD` environment variables |
| `Unknown database 'foodslot_java_db'` | Import `database/foodslot_java_db.sql` first |
| Times / slots look shifted | Set `APP_TIMEZONE` to the MySQL server's time zone |
| Port 8080 in use | Set `SERVER_PORT=8081` |
| Customer is told "too many failed attempts" | Wait 15 minutes, or `DELETE FROM login_attempts;` |
| Tests fail to connect | Start MySQL; tests use the schema `foodslot_java_test` (auto-created) |
