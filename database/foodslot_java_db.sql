-- ============================================================
-- FOODSLOT (JAVA / SPRING BOOT) - DATABASE SCRIPT
-- Location & Time-Slot Based Multi-Restaurant Food Ordering
--
-- Database name : foodslot_java_db   (NEW database - the original PHP
--                                     database "food_ordering_system" is NOT touched)
-- Target        : MySQL 8.x
-- Run once      : mysql -u root -p < database/foodslot_java_db.sql
-- Reset         : DROP DATABASE foodslot_java_db;  then run the script again
--
-- Tables, columns, types, foreign keys and views are the same as the original
-- schema. Additions: table login_attempts (the PHP version created it at runtime),
-- extra indexes, and demo accounts / menu data (see the end of the file).
-- ============================================================

CREATE DATABASE IF NOT EXISTS foodslot_java_db
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE foodslot_java_db;

-- ============================================================
-- TABLE 1: locations
-- ============================================================
CREATE TABLE locations (
    location_id     INT AUTO_INCREMENT PRIMARY KEY,
    location_name   VARCHAR(100) NOT NULL,
    city            VARCHAR(100) NOT NULL,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ============================================================
-- TABLE 2: users  (customer accounts)
-- ============================================================
CREATE TABLE users (
    user_id         INT AUTO_INCREMENT PRIMARY KEY,
    full_name       VARCHAR(100) NOT NULL,
    email           VARCHAR(100) NOT NULL UNIQUE,
    password        VARCHAR(255) NOT NULL,        -- BCrypt hash
    phone           VARCHAR(15),
    location_id     INT,                          -- user's default location
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (location_id) REFERENCES locations(location_id) ON DELETE SET NULL
);

-- ============================================================
-- TABLE 3: restaurants
-- ============================================================
CREATE TABLE restaurants (
    restaurant_id   INT AUTO_INCREMENT PRIMARY KEY,
    name            VARCHAR(150) NOT NULL,
    description     TEXT,
    location_id     INT NOT NULL,
    contact_phone   VARCHAR(15),
    email           VARCHAR(100),
    is_active       TINYINT(1) DEFAULT 1,         -- 1=active, 0=disabled
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (location_id) REFERENCES locations(location_id) ON DELETE CASCADE
);

-- ============================================================
-- TABLE 4: restaurant_admins
-- ============================================================
CREATE TABLE restaurant_admins (
    admin_id        INT AUTO_INCREMENT PRIMARY KEY,
    restaurant_id   INT NOT NULL,
    full_name       VARCHAR(100) NOT NULL,
    email           VARCHAR(100) NOT NULL UNIQUE,
    password        VARCHAR(255) NOT NULL,        -- BCrypt hash
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (restaurant_id) REFERENCES restaurants(restaurant_id) ON DELETE CASCADE
);

-- ============================================================
-- TABLE 5: system_admins
-- ============================================================
CREATE TABLE system_admins (
    sys_admin_id    INT AUTO_INCREMENT PRIMARY KEY,
    full_name       VARCHAR(100) NOT NULL,
    email           VARCHAR(100) NOT NULL UNIQUE,
    password        VARCHAR(255) NOT NULL,        -- BCrypt hash
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ============================================================
-- TABLE 6: categories
-- ============================================================
CREATE TABLE categories (
    category_id     INT AUTO_INCREMENT PRIMARY KEY,
    restaurant_id   INT NOT NULL,
    category_name   VARCHAR(100) NOT NULL,
    FOREIGN KEY (restaurant_id) REFERENCES restaurants(restaurant_id) ON DELETE CASCADE
);

-- ============================================================
-- TABLE 7: menu_items
-- ============================================================
CREATE TABLE menu_items (
    item_id         INT AUTO_INCREMENT PRIMARY KEY,
    restaurant_id   INT NOT NULL,
    category_id     INT,
    item_name       VARCHAR(150) NOT NULL,
    description     TEXT,
    price           DECIMAL(8,2) NOT NULL,
    is_available    TINYINT(1) DEFAULT 1,          -- 1=available, 0=unavailable
    image_path      VARCHAR(255),
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (restaurant_id) REFERENCES restaurants(restaurant_id) ON DELETE CASCADE,
    FOREIGN KEY (category_id) REFERENCES categories(category_id) ON DELETE SET NULL
);

-- ============================================================
-- TABLE 8: time_slots  (capacity control per restaurant)
-- ============================================================
CREATE TABLE time_slots (
    slot_id         INT AUTO_INCREMENT PRIMARY KEY,
    restaurant_id   INT NOT NULL,
    slot_date       DATE NOT NULL,
    start_time      TIME NOT NULL,
    end_time        TIME NOT NULL,
    max_orders      INT DEFAULT 10,                -- max orders allowed in this slot
    is_available    TINYINT(1) DEFAULT 1,          -- admin can close a slot
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (restaurant_id) REFERENCES restaurants(restaurant_id) ON DELETE CASCADE
);

-- ============================================================
-- TABLE 9: orders
-- ============================================================
CREATE TABLE orders (
    order_id        INT AUTO_INCREMENT PRIMARY KEY,
    user_id         INT NOT NULL,
    restaurant_id   INT NOT NULL,
    slot_id         INT NOT NULL,
    location_id     INT NOT NULL,
    total_amount    DECIMAL(10,2) NOT NULL,
    status          ENUM('pending','confirmed','preparing','ready','completed','cancelled')
                    DEFAULT 'pending',
    special_notes   TEXT,
    placed_at       TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id)        REFERENCES users(user_id)             ON DELETE CASCADE,
    FOREIGN KEY (restaurant_id)  REFERENCES restaurants(restaurant_id) ON DELETE CASCADE,
    FOREIGN KEY (slot_id)        REFERENCES time_slots(slot_id)        ON DELETE CASCADE,
    FOREIGN KEY (location_id)    REFERENCES locations(location_id)     ON DELETE CASCADE
);

-- ============================================================
-- TABLE 10: order_items
-- ============================================================
CREATE TABLE order_items (
    order_item_id   INT AUTO_INCREMENT PRIMARY KEY,
    order_id        INT NOT NULL,
    item_id         INT NOT NULL,
    quantity        INT NOT NULL DEFAULT 1,
    unit_price      DECIMAL(8,2) NOT NULL,          -- price at time of order
    subtotal        DECIMAL(10,2) GENERATED ALWAYS AS (quantity * unit_price) STORED,
    FOREIGN KEY (order_id) REFERENCES orders(order_id) ON DELETE CASCADE,
    FOREIGN KEY (item_id)  REFERENCES menu_items(item_id) ON DELETE CASCADE
);

-- ============================================================
-- TABLE 11 (support): login_attempts
-- Failed login attempts per IP - database-backed login rate limiter
-- (5 failed attempts within 15 minutes lock the IP). The PHP app created
-- this table lazily at runtime; here it is part of the schema.
-- ============================================================
CREATE TABLE login_attempts (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    ip_address      VARCHAR(45) NOT NULL,
    attempted_at    DATETIME NOT NULL
);

-- ============================================================
-- INDEXES (performance of slot-capacity counting, rate limiting, lookups)
-- ============================================================
CREATE INDEX idx_orders_slot_status    ON orders (slot_id, status);
CREATE INDEX idx_orders_user_placed    ON orders (user_id, placed_at);
CREATE INDEX idx_orders_rest_status    ON orders (restaurant_id, status);
CREATE INDEX idx_slots_rest_date       ON time_slots (restaurant_id, slot_date, is_available);
CREATE INDEX idx_menu_items_category   ON menu_items (category_id, is_available);
CREATE INDEX idx_login_attempts_ip     ON login_attempts (ip_address, attempted_at);

-- ============================================================
-- USEFUL VIEWS (same as the original schema; the Java code does not depend on them)
-- ============================================================

-- View: Available time slots with current booking count
CREATE VIEW available_slots AS
SELECT
    ts.slot_id,
    r.name              AS restaurant_name,
    l.location_name,
    ts.slot_date,
    ts.start_time,
    ts.end_time,
    ts.max_orders,
    COUNT(o.order_id)   AS current_orders,
    (ts.max_orders - COUNT(o.order_id)) AS slots_remaining
FROM time_slots ts
JOIN restaurants r ON ts.restaurant_id = r.restaurant_id
JOIN locations   l ON r.location_id    = l.location_id
LEFT JOIN orders o ON ts.slot_id       = o.slot_id
                   AND o.status NOT IN ('cancelled')
WHERE ts.is_available = 1
  AND ts.slot_date    >= CURDATE()
GROUP BY ts.slot_id;

-- View: Order summary with user and restaurant details
CREATE VIEW order_summary AS
SELECT
    o.order_id,
    u.full_name         AS customer_name,
    u.phone             AS customer_phone,
    r.name              AS restaurant_name,
    l.location_name,
    ts.slot_date,
    ts.start_time,
    ts.end_time,
    o.total_amount,
    o.status,
    o.placed_at
FROM orders o
JOIN users        u  ON o.user_id       = u.user_id
JOIN restaurants  r  ON o.restaurant_id = r.restaurant_id
JOIN locations    l  ON o.location_id   = l.location_id
JOIN time_slots   ts ON o.slot_id       = ts.slot_id;

-- ============================================================
-- SAMPLE DATA - Locations (original)
-- ============================================================
INSERT INTO locations (location_name, city) VALUES
('Koregaon Park',  'Pune'),
('Baner',          'Pune'),
('Viman Nagar',    'Pune');

-- ============================================================
-- SAMPLE DATA - Restaurants (original)
-- ============================================================
INSERT INTO restaurants (name, description, location_id, contact_phone, email) VALUES
('Spice Garden',   'North Indian & Chinese cuisine',  1, '9876543210', 'spice@example.com'),
('The Burger Co.', 'Burgers, wraps and fast food',    2, '9876543211', 'burger@example.com'),
('Café Delight',   'Sandwiches, coffee and desserts', 3, '9876543212', 'cafe@example.com');

-- ============================================================
-- SAMPLE DATA - Time Slots (original rows for today ...)
-- ============================================================
INSERT INTO time_slots (restaurant_id, slot_date, start_time, end_time, max_orders) VALUES
(1, CURDATE(), '12:00:00', '13:00:00', 10),
(1, CURDATE(), '19:00:00', '20:00:00', 10),
(2, CURDATE(), '12:00:00', '13:00:00', 8),
(2, CURDATE(), '18:00:00', '19:00:00', 8),
(3, CURDATE(), '09:00:00', '10:00:00', 5),
(3, CURDATE(), '15:00:00', '16:00:00', 5);

-- ... and the same six slots for the next 3 days, so that the demo keeps working
-- no matter at which time of the day the script is imported.
INSERT INTO time_slots (restaurant_id, slot_date, start_time, end_time, max_orders)
SELECT t.restaurant_id, DATE_ADD(CURDATE(), INTERVAL d.n DAY), t.start_time, t.end_time, t.max_orders
FROM time_slots t
CROSS JOIN (SELECT 1 AS n UNION ALL SELECT 2 UNION ALL SELECT 3) d
WHERE t.slot_date = CURDATE();

-- ============================================================
-- SAMPLE DATA - Default System Admin (original e-mail)
-- Login: admin@foodsystem.com / admin123      (BCrypt hash below)
-- ============================================================
INSERT INTO system_admins (full_name, email, password) VALUES
('System Admin', 'admin@foodsystem.com', '$2a$10$sf4S.4VIkOqlOy5usc/wXeXAAduT1Mon5gcgokZdJv2Qs2Qc5H0na');

-- ============================================================
-- DEMO DATA (added for the Java version so that every portal can be tried immediately)
-- Restaurant admins - password for all three: restaurant123
-- Customer          - customer@example.com / customer123
-- ============================================================
INSERT INTO restaurant_admins (restaurant_id, full_name, email, password) VALUES
(1, 'Spice Garden Admin',   'spice.admin@example.com',  '$2a$10$FIUJ62D3cDHewDXZIGlKeeH5zau3AsikCB0HGE.MkZQXNGvXxZI36'),
(2, 'Burger Co. Admin',     'burger.admin@example.com', '$2a$10$FIUJ62D3cDHewDXZIGlKeeH5zau3AsikCB0HGE.MkZQXNGvXxZI36'),
(3, 'Café Delight Admin',   'cafe.admin@example.com',   '$2a$10$FIUJ62D3cDHewDXZIGlKeeH5zau3AsikCB0HGE.MkZQXNGvXxZI36');

INSERT INTO users (full_name, email, password, phone, location_id) VALUES
('Demo Customer', 'customer@example.com', '$2a$10$2sy1GHi/NYWFwz7W3ly/OOGcrPyySz1jZQl8BM57mLHlUJxE.3Xoi', '9812345678', 1);

INSERT INTO categories (restaurant_id, category_name) VALUES
(1, 'Starters'), (1, 'Mains'), (1, 'Breads'), (1, 'Desserts'),
(2, 'Burgers'),  (2, 'Wraps'), (2, 'Sides'),  (2, 'Drinks'),
(3, 'Coffee'),   (3, 'Sandwiches'), (3, 'Desserts');

INSERT INTO menu_items (restaurant_id, category_id, item_name, description, price)
SELECT m.rid, c.category_id, m.item_name, m.description, m.price
FROM (
  SELECT 1 AS rid, 'Starters'   AS cat, 'Paneer Tikka'       AS item_name, 'Char-grilled cottage cheese with mint chutney' AS description, 220.00 AS price UNION ALL
  SELECT 1, 'Starters',   'Veg Spring Rolls',   'Crispy rolls stuffed with vegetables',          150.00 UNION ALL
  SELECT 1, 'Mains',      'Butter Chicken',     'Creamy tomato gravy with tender chicken',        280.00 UNION ALL
  SELECT 1, 'Mains',      'Dal Makhani',        'Slow-cooked black lentils with butter',          210.00 UNION ALL
  SELECT 1, 'Mains',      'Veg Fried Rice',     'Wok-tossed rice with seasonal vegetables',       190.00 UNION ALL
  SELECT 1, 'Breads',     'Butter Naan',        'Soft tandoor-baked bread',                        45.00 UNION ALL
  SELECT 1, 'Desserts',   'Gulab Jamun',        'Two warm syrup-soaked dumplings',                 90.00 UNION ALL
  SELECT 2, 'Burgers',    'Classic Veg Burger', 'Crispy patty, lettuce, tomato and house sauce',  160.00 UNION ALL
  SELECT 2, 'Burgers',    'Chicken Burger',     'Juicy chicken patty with cheese',                220.00 UNION ALL
  SELECT 2, 'Wraps',      'Paneer Wrap',        'Spiced paneer, onions and mint mayo',            170.00 UNION ALL
  SELECT 2, 'Sides',      'French Fries',       'Salted crispy fries',                             99.00 UNION ALL
  SELECT 2, 'Drinks',     'Cold Coffee',        'Chilled coffee with ice cream',                  120.00 UNION ALL
  SELECT 3, 'Coffee',     'Cappuccino',         'Espresso with steamed milk foam',                130.00 UNION ALL
  SELECT 3, 'Coffee',     'Café Latte',         'Smooth espresso with milk',                      140.00 UNION ALL
  SELECT 3, 'Sandwiches', 'Club Sandwich',      'Triple-layer toasted sandwich',                  180.00 UNION ALL
  SELECT 3, 'Sandwiches', 'Grilled Cheese',     'Melted cheese on toasted bread',                 150.00 UNION ALL
  SELECT 3, 'Desserts',   'Chocolate Brownie',  'Warm fudge brownie',                             110.00
) m
JOIN categories c ON c.restaurant_id = m.rid AND c.category_name = m.cat;
