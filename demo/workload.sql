SELECT id, total FROM orders WHERE customer_id = 42;
SELECT status, COUNT(*) FROM orders WHERE customer_id BETWEEN 1 AND 500 GROUP BY status;
SELECT id, email, phone FROM customers WHERE email = 'user500@example.com';
