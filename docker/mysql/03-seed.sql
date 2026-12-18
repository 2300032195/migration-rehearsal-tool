-- 200,000 customers and 1,000,000 orders
USE shop_source;

CREATE TABLE digit (d INT PRIMARY KEY);
INSERT INTO digit VALUES (0),(1),(2),(3),(4),(5),(6),(7),(8),(9);

CREATE TABLE customers (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    email      VARCHAR(120) NOT NULL,
    full_name  VARCHAR(100) NOT NULL,
    phone      VARCHAR(20),
    created_at DATETIME NOT NULL,
    UNIQUE KEY uk_customers_email (email)
);

CREATE TABLE orders (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    customer_id INT NOT NULL,
    status      VARCHAR(20) NOT NULL,
    total       DECIMAL(10,2) NOT NULL,
    created_at  DATETIME NOT NULL,
    KEY idx_orders_customer (customer_id),
    CONSTRAINT fk_orders_customer FOREIGN KEY (customer_id) REFERENCES customers(id)
);

INSERT INTO customers (id, email, full_name, phone, created_at)
SELECT n, CONCAT('user', n, '@example.com'), CONCAT('Customer ', n),
       CONCAT('9', LPAD(n, 9, '0')), NOW() - INTERVAL (n % 1000) DAY
FROM (SELECT a.d + 10*b.d + 100*c.d + 1000*d.d + 10000*e.d + 100000*f.d + 1 AS n
      FROM digit a, digit b, digit c, digit d, digit e, digit f
      WHERE f.d < 2) numbers;

INSERT INTO orders (id, customer_id, status, total, created_at)
SELECT n, (n % 200000) + 1, ELT((n % 4) + 1, 'NEW', 'PAID', 'SHIPPED', 'CANCELLED'),
       (n % 100000) / 100, NOW() - INTERVAL (n % 730) DAY
FROM (SELECT a.d + 10*b.d + 100*c.d + 1000*d.d + 10000*e.d + 100000*f.d + 1 AS n
      FROM digit a, digit b, digit c, digit d, digit e, digit f) numbers;

DROP TABLE digit;
ANALYZE TABLE customers, orders;
