CREATE DATABASE order_db;
CREATE DATABASE inventory_db;

CREATE USER order_user WITH PASSWORD 'order_password';
CREATE USER inventory_user WITH PASSWORD 'inventory_password';

GRANT ALL PRIVILEGES ON DATABASE order_db TO order_user;
GRANT ALL PRIVILEGES ON DATABASE inventory_db TO inventory_user;

\c order_db
GRANT ALL ON SCHEMA public TO order_user;

\c inventory_db
GRANT ALL ON SCHEMA public TO inventory_user;
