-- Tables for a new, empty shop. The app runs this for you on first start.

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

CREATE TABLE IF NOT EXISTS customer (
    CustomerID    INT          NOT NULL AUTO_INCREMENT,
    CustomerName  VARCHAR(50)  NOT NULL,
    MobileNumber  VARCHAR(50),
    Email         VARCHAR(50),
    PRIMARY KEY (CustomerID)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS category (
    CategoryID    INT          NOT NULL AUTO_INCREMENT,
    CategoryName  VARCHAR(50)  NOT NULL,
    PRIMARY KEY (CategoryID)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS product (
    ProductID     INT          NOT NULL AUTO_INCREMENT,
    ProductName   VARCHAR(50)  NOT NULL,
    Quantity      INT          NOT NULL DEFAULT 0,
    Price         INT          NOT NULL DEFAULT 0,
    Description   VARCHAR(50),
    CategoryFK    INT          NOT NULL,
    PRIMARY KEY (ProductID),
    KEY idx_product_category (CategoryFK),
    CONSTRAINT fk_product_category FOREIGN KEY (CategoryFK) REFERENCES category (CategoryID)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS orderdetails (
    Order_Pk      INT          NOT NULL AUTO_INCREMENT,
    OrderID       VARCHAR(50)  NOT NULL,
    CustomerID    INT          NOT NULL,
    OrderDate     VARCHAR(50)  NOT NULL,
    TatalPaid     INT          NOT NULL DEFAULT 0,
    PRIMARY KEY (Order_Pk),
    UNIQUE KEY uq_order_orderid (OrderID),
    KEY idx_order_customer (CustomerID),
    CONSTRAINT fk_order_customer FOREIGN KEY (CustomerID) REFERENCES customer (CustomerID)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- What was sold on each bill. Name and price are copies, so old bills never change.
CREATE TABLE IF NOT EXISTS order_item (
    ItemID        INT          NOT NULL AUTO_INCREMENT,
    Order_Pk      INT          NOT NULL,
    ProductID     INT          NULL,
    ProductName   VARCHAR(50)  NOT NULL,
    Price         INT          NOT NULL,
    Quantity      INT          NOT NULL,
    PRIMARY KEY (ItemID),
    KEY idx_item_order (Order_Pk),
    KEY idx_item_product (ProductID),
    CONSTRAINT fk_item_order FOREIGN KEY (Order_Pk) REFERENCES orderdetails (Order_Pk) ON DELETE CASCADE,
    CONSTRAINT fk_item_product FOREIGN KEY (ProductID) REFERENCES product (ProductID) ON DELETE SET NULL
) ENGINE=InnoDB;
