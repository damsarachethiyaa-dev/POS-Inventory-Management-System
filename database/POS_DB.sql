-- =============================================================================
--  POS & Inventory Management System
--  Full database schema with enforced relationships
--  Database name : pos_system   (must match db.name in db.properties)
--  Safe to run again: existing tables and rows are kept.
--  Engine        : InnoDB (required for foreign keys)
--  Charset       : utf8mb4
-- =============================================================================

CREATE DATABASE IF NOT EXISTS pos_system CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE pos_system;

-- -----------------------------------------------------------------------------
-- Table: user   (system users / login accounts)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS user (
    UserID        INT          NOT NULL AUTO_INCREMENT,
    UserRole      VARCHAR(50)  NOT NULL DEFAULT 'Admin',
    UserName      VARCHAR(255) NOT NULL,
    MobileNumber  VARCHAR(50),
    Email         VARCHAR(255) NOT NULL,
    Password      VARCHAR(255) NOT NULL,
    Address       VARCHAR(50),
    Status        VARCHAR(255) NOT NULL DEFAULT 'Active',
    PRIMARY KEY (UserID),
    UNIQUE KEY uq_user_email (Email)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- Table: customer
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS customer (
    CustomerID    INT          NOT NULL AUTO_INCREMENT,
    CustomerName  VARCHAR(50)  NOT NULL,
    MobileNumber  VARCHAR(50),
    Email         VARCHAR(50),
    PRIMARY KEY (CustomerID)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- Table: category
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS category (
    CategoryID    INT          NOT NULL AUTO_INCREMENT,
    CategoryName  VARCHAR(50)  NOT NULL,
    PRIMARY KEY (CategoryID)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- Table: product
--   CategoryFK -> category.CategoryID   (one category has many products)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS product (
    ProductID     INT          NOT NULL AUTO_INCREMENT,
    ProductName   VARCHAR(50)  NOT NULL,
    Quantity      INT          NOT NULL DEFAULT 0,
    Price         INT          NOT NULL DEFAULT 0,
    Description   VARCHAR(50),
    CategoryFK    INT          NOT NULL,
    PRIMARY KEY (ProductID),
    KEY idx_product_category (CategoryFK),
    CONSTRAINT fk_product_category
        FOREIGN KEY (CategoryFK) REFERENCES category (CategoryID)
        ON UPDATE CASCADE
        ON DELETE RESTRICT
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- Table: orderdetails
--   CustomerID -> customer.CustomerID   (one customer has many orders)
--   Order_Pk   : surrogate primary key
--   OrderID    : human-readable bill number (e.g. Bill-123456789)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS orderdetails (
    Order_Pk      INT          NOT NULL AUTO_INCREMENT,
    OrderID       VARCHAR(50)  NOT NULL,
    CustomerID    INT          NOT NULL,
    OrderDate     VARCHAR(50)  NOT NULL,
    TatalPaid     INT          NOT NULL DEFAULT 0,
    PRIMARY KEY (Order_Pk),
    UNIQUE KEY uq_order_orderid (OrderID),
    KEY idx_order_customer (CustomerID),
    CONSTRAINT fk_order_customer
        FOREIGN KEY (CustomerID) REFERENCES customer (CustomerID)
        ON UPDATE CASCADE
        ON DELETE RESTRICT
) ENGINE=InnoDB;

-- =============================================================================
--  SEED DATA  (so the application runs immediately)
-- =============================================================================

-- Login accounts (sample passwords, hashed by the app at first login; change them before real use)
INSERT IGNORE INTO user (UserID, UserRole, UserName, MobileNumber, Email, Password, Address, Status) VALUES
(1, 'Admin', 'System Administrator', '0770000101', 'admin@pos.com', 'admin123', 'No 12, Galle Road, Colombo 03', 'Active'),
(2, 'Admin', 'Kasun Wickramasinghe', '0770000102', 'kasun@pos.com', 'Kasun@123', 'No 45, Kandy Road, Kadawatha', 'Active'),
(4, 'Admin', 'Dilini Jayawardena', '0710000103', 'dilini@pos.com', 'Dilini@123', 'No 8, Temple Road, Maharagama', 'Active'),
(5, 'Admin', 'Ruwan Bandara', '0720000104', 'ruwan@pos.com', 'Ruwan@123', 'No 21, Peradeniya Road, Kandy', 'Active'),
(6, 'Admin', 'Fathima Rizna', '0750000105', 'fathima@pos.com', 'Fathima@123', 'No 67, Main Street, Galle', 'Active'),
(7, 'Admin', 'Suresh Kumar', '0760000106', 'suresh@pos.com', 'Suresh@123', 'No 30, Hospital Road, Jaffna', 'Active'),
(8, 'Admin', 'Nadeesha Silva', '0780000107', 'nadeesha@pos.com', 'Nadeesha@123', 'No 5, Lake Road, Kurunegala', 'Active'),
(9, 'Admin', 'Thilina Rathnayake', '0740000108', 'thilina@pos.com', 'Thilina@123', 'No 19, Station Road, Matara', 'Inactive');

-- Categories
INSERT IGNORE INTO category (CategoryID, CategoryName) VALUES
(1, 'Beverages'),
(2, 'Snacks & Biscuits'),
(3, 'Dairy & Eggs'),
(4, 'Rice & Grains'),
(5, 'Spices & Condiments'),
(6, 'Bakery'),
(7, 'Personal Care'),
(8, 'Household & Cleaning'),
(9, 'Stationery'),
(10, 'Electronics');

-- Customers
INSERT IGNORE INTO customer (CustomerID, CustomerName, MobileNumber, Email) VALUES
(1, 'Walk-in Customer', '0000000000', 'walkin@example.com'),
(2, 'Nimali Perera', '0710000201', 'nimali.perera@example.com'),
(3, 'Chamara Fernando', '0720000202', 'chamara.fernando@example.com'),
(4, 'Sanduni Herath', '0740000203', 'sanduni.herath@example.com'),
(5, 'Mohamed Irfan', '0750000204', 'mohamed.irfan@example.com'),
(6, 'Tharushi Gunasekara', '0760000205', 'tharushi.gunasekara@example.com'),
(7, 'Pradeep Dissanayake', '0770000206', 'pradeep.dissanayake@example.com'),
(8, 'Lakshmi Selvarajah', '0780000207', 'lakshmi.selvarajah@example.com'),
(9, 'Isuru Karunaratne', '0700000208', 'isuru.karunaratne@example.com'),
(10, 'Hiruni Abeysekara', '0710000209', 'hiruni.abeysekara@example.com'),
(11, 'Gayan Weerasinghe', '0720000210', 'gayan.weerasinghe@example.com'),
(12, 'Amaya Senanayake', '0740000211', 'amaya.senanayake@example.com'),
(13, 'Roshan de Silva', '0750000212', 'roshan.silva@example.com'),
(14, 'Zainab Hameed', '0760000213', 'zainab.hameed@example.com'),
(15, 'Buddhika Ranasinghe', '0770000214', 'buddhika.ranasinghe@example.com');

-- Products (those below 50 appear in the dashboard low-stock list)
INSERT IGNORE INTO product (ProductID, ProductName, Quantity, Price, Description, CategoryFK) VALUES
(1, 'Cola 1.5L', 84, 420, 'Carbonated soft drink, 1.5L bottle', 1),
(2, 'Mineral Water 1L', 150, 120, 'Still bottled water, 1L', 1),
(3, 'Orange Juice 1L', 46, 780, 'No added sugar, 1L carton', 1),
(4, 'Ceylon Black Tea 400g', 72, 950, 'Loose leaf BOPF tea, 400g pack', 1),
(5, 'Instant Coffee 100g', 28, 1250, 'Pure instant coffee, 100g jar', 1),
(6, 'Cream Crackers 490g', 95, 520, 'Crispy crackers, family pack 490g', 2),
(7, 'Chocolate Biscuits 200g', 110, 340, 'Chocolate cream biscuits, 200g', 2),
(8, 'Potato Chips 100g', 64, 380, 'Salted potato chips, 100g pack', 2),
(9, 'Roasted Cashews 250g', 18, 1950, 'Salted roasted cashew nuts, 250g', 2),
(10, 'Milk Chocolate Bar 90g', 57, 480, 'Creamy milk chocolate, 90g bar', 2),
(11, 'Fresh Milk 1L', 60, 520, 'Full cream pasteurised milk, 1L', 3),
(12, 'Milk Powder 400g', 75, 1180, 'Full cream milk powder, 400g', 3),
(13, 'Butter 200g', 32, 890, 'Salted butter, 200g block', 3),
(14, 'Cheese Slices 200g', 22, 1350, 'Processed cheese, 10 slices', 3),
(15, 'Eggs (10 Pack)', 48, 550, 'Large brown eggs, pack of 10', 3),
(16, 'Samba Rice 5kg', 65, 1450, 'Keeri samba rice, 5kg bag', 4),
(17, 'Red Rice 5kg', 54, 1290, 'Red raw rice, 5kg bag', 4),
(18, 'Wheat Flour 1kg', 120, 260, 'All purpose flour, 1kg', 4),
(19, 'Red Lentils 1kg', 90, 390, 'Mysoor dhal, 1kg pack', 4),
(20, 'Chilli Powder 250g', 70, 460, 'Pure ground chilli, 250g', 5),
(21, 'Curry Powder 250g', 68, 410, 'Roasted curry powder, 250g', 5),
(22, 'Turmeric Powder 100g', 44, 320, 'Ground turmeric, 100g', 5),
(23, 'Coconut Oil 1L', 52, 980, 'Pure white coconut oil, 1L', 5),
(24, 'Tomato Sauce 400g', 39, 560, 'Tomato ketchup, 400g bottle', 5),
(25, 'Sliced Bread 450g', 35, 220, 'White sandwich bread, 450g loaf', 6),
(26, 'Butter Cake 500g', 14, 850, 'Fresh butter cake, 500g', 6),
(27, 'Fish Buns (4 Pack)', 20, 480, 'Soft fish buns, pack of 4', 6),
(28, 'Herbal Toothpaste 120g', 80, 290, 'Herbal toothpaste, 120g tube', 7),
(29, 'Bath Soap 100g', 140, 150, 'Sandalwood bath soap, 100g', 7),
(30, 'Shampoo 180ml', 42, 690, 'Anti-dandruff shampoo, 180ml', 7),
(31, 'Hand Sanitizer 250ml', 30, 540, '70% alcohol gel, 250ml', 7),
(32, 'Laundry Powder 1kg', 66, 620, 'Front and top load, 1kg', 8),
(33, 'Dishwash Liquid 500ml', 58, 390, 'Lime dishwash liquid, 500ml', 8),
(34, 'Floor Cleaner 1L', 33, 750, 'Lavender floor cleaner, 1L', 8),
(35, 'Tissue Roll (4 Pack)', 61, 440, '2-ply soft tissue, pack of 4', 8),
(36, 'A4 Exercise Book 120pg', 200, 240, 'Single ruled, 120 pages', 9),
(37, 'Ballpoint Pen Blue', 250, 40, '0.7mm blue ink pen', 9),
(38, 'HB Pencil (12 Pack)', 75, 360, 'HB pencils, box of 12', 9),
(39, 'A4 Paper Ream 500', 40, 1650, '80gsm copy paper, 500 sheets', 9),
(40, 'USB Flash Drive 64GB', 24, 2450, 'USB 3.2 flash drive, 64GB', 10),
(41, 'Wireless Mouse', 17, 2900, '2.4GHz optical wireless mouse', 10),
(42, 'LED Bulb 9W', 88, 490, 'Cool daylight, B22 base', 10),
(43, 'USB-C Cable 1m', 36, 1150, 'Fast charging cable, 1m', 10),
(44, 'AA Batteries (4 Pack)', 70, 580, 'Alkaline AA batteries, pack of 4', 10);

-- Completed orders
INSERT IGNORE INTO orderdetails (Order_Pk, OrderID, CustomerID, OrderDate, TatalPaid) VALUES
(1, 'Bill-200000001', 1, '02-11-2026', 3750),
(2, 'Bill-200000002', 2, '03-11-2026', 2370),
(3, 'Bill-200000003', 3, '04-11-2026', 530),
(4, 'Bill-200000004', 4, '05-11-2026', 520),
(5, 'Bill-200000005', 5, '06-11-2026', 8520),
(6, 'Bill-200000006', 6, '07-11-2026', 540),
(7, 'Bill-200000007', 7, '08-11-2026', 5980),
(8, 'Bill-200000008', 8, '09-11-2026', 9840),
(9, 'Bill-200000009', 9, '10-11-2026', 10930),
(10, 'Bill-200000010', 10, '12-11-2026', 7200),
(11, 'Bill-200000011', 11, '13-11-2026', 5980),
(12, 'Bill-200000012', 12, '14-11-2026', 8130),
(13, 'Bill-200000013', 13, '15-11-2026', 6260),
(14, 'Bill-200000014', 14, '16-11-2026', 2920),
(15, 'Bill-200000015', 15, '17-11-2026', 3880),
(16, 'Bill-200000016', 1, '19-11-2026', 5400),
(17, 'Bill-200000017', 2, '20-11-2026', 12150),
(18, 'Bill-200000018', 3, '22-11-2026', 16620),
(19, 'Bill-200000019', 4, '23-11-2026', 5690),
(20, 'Bill-200000020', 5, '24-11-2026', 9450),
(21, 'Bill-200000021', 6, '26-11-2026', 4000),
(22, 'Bill-200000022', 7, '28-11-2026', 4480),
(23, 'Bill-200000023', 8, '29-11-2026', 4490),
(24, 'Bill-200000024', 9, '30-11-2026', 4040);

-- =============================================================================
--  Quick verification
-- =============================================================================
-- SELECT * FROM user;
-- SELECT * FROM category;
-- SELECT p.ProductName, p.Quantity, c.CategoryName
--   FROM product p JOIN category c ON p.CategoryFK = c.CategoryID;
-- SELECT o.OrderID, cu.CustomerName, o.TatalPaid
--   FROM orderdetails o JOIN customer cu ON o.CustomerID = cu.CustomerID;
