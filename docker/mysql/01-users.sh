#!/bin/bash
# Creates two restricted accounts. Runs once, when the MySQL volume is empty.
mysql -uroot -p"${MYSQL_ROOT_PASSWORD}" <<SQL
CREATE USER 'meta_user'@'%' IDENTIFIED BY '${META_DB_PASSWORD}';
CREATE USER 'sandbox_user'@'%' IDENTIFIED BY '${SANDBOX_DB_PASSWORD}';
GRANT SELECT, INSERT, UPDATE, DELETE ON tool_meta.* TO 'meta_user'@'%';
-- Full rights ONLY on temporary schemas, read-only on the source
GRANT ALL PRIVILEGES ON \`rehearsal\\_%\`.* TO 'sandbox_user'@'%';
-- The metadata schema is called tool_meta so that it does NOT match the pattern above
GRANT SELECT ON shop_source.* TO 'sandbox_user'@'%';
SQL
