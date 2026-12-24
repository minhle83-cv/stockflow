CREATE DATABASE stockflow_final_demo_db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE stockflow_final_demo_db;

CREATE TABLE roles (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(50) NOT NULL UNIQUE,
 description VARCHAR(255), created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
);
CREATE TABLE users (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, username VARCHAR(50) NOT NULL UNIQUE, password VARCHAR(255) NOT NULL,
 email VARCHAR(100) NOT NULL UNIQUE, full_name VARCHAR(100), phone VARCHAR(20), is_active BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE TABLE user_roles (
 user_id BIGINT NOT NULL, role_id BIGINT NOT NULL, PRIMARY KEY (user_id,role_id),
 FOREIGN KEY (user_id) REFERENCES users(id), FOREIGN KEY (role_id) REFERENCES roles(id)
);
CREATE TABLE categories (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(100) NOT NULL UNIQUE,
 description VARCHAR(255), created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
);
CREATE TABLE suppliers (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(150) NOT NULL UNIQUE, contact_name VARCHAR(100),
 email VARCHAR(100), phone VARCHAR(20), address VARCHAR(255), active BOOLEAN NOT NULL DEFAULT TRUE,
 created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
);
CREATE TABLE warehouses (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, code VARCHAR(255) NOT NULL UNIQUE, name VARCHAR(255) NOT NULL,
 location VARCHAR(255), description VARCHAR(255)
);
CREATE TABLE products (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, sku VARCHAR(50) NOT NULL UNIQUE, name VARCHAR(100) NOT NULL,
 description TEXT, category_id BIGINT NOT NULL, unit VARCHAR(30) NOT NULL DEFAULT 'cai',
 cost_price DECIMAL(10,2) NOT NULL DEFAULT 0 CHECK (cost_price >= 0),
 selling_price DECIMAL(10,2) NOT NULL CHECK (selling_price > 0),
 min_stock_level INT NOT NULL DEFAULT 10 CHECK (min_stock_level >= 0),
 active BOOLEAN NOT NULL DEFAULT TRUE,
 FOREIGN KEY (category_id) REFERENCES categories(id), INDEX ix_product_name (name)
);
CREATE TABLE inventory (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, product_id BIGINT NOT NULL, warehouse_id BIGINT NOT NULL,
 quantity INT NOT NULL DEFAULT 0 CHECK (quantity >= 0),
 updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 CONSTRAINT uq_inventory_pair UNIQUE (product_id,warehouse_id),
 FOREIGN KEY (product_id) REFERENCES products(id), FOREIGN KEY (warehouse_id) REFERENCES warehouses(id),
 INDEX ix_inventory_warehouse_product (warehouse_id,product_id)
);
CREATE TABLE stock_in (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, code VARCHAR(50) NOT NULL UNIQUE,
 supplier_id BIGINT NOT NULL, warehouse_id BIGINT NOT NULL, created_by BIGINT NOT NULL, note VARCHAR(255),
 total_amount DECIMAL(20,2) NOT NULL CHECK (total_amount >= 0), status VARCHAR(255) NOT NULL DEFAULT 'COMPLETED',
 created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 FOREIGN KEY (supplier_id) REFERENCES suppliers(id), FOREIGN KEY (warehouse_id) REFERENCES warehouses(id),
 FOREIGN KEY (created_by) REFERENCES users(id), INDEX ix_in_warehouse_date (warehouse_id,created_at),
 INDEX ix_in_supplier_date (supplier_id,created_at), INDEX ix_in_date (created_at,id)
);
CREATE TABLE stock_out (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, code VARCHAR(50) NOT NULL UNIQUE,
 warehouse_id BIGINT NOT NULL, created_by BIGINT NOT NULL, recipient_name VARCHAR(150), note VARCHAR(255),
 total_amount DECIMAL(20,2) NOT NULL CHECK (total_amount >= 0), status VARCHAR(255) NOT NULL DEFAULT 'COMPLETED',
 created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 FOREIGN KEY (warehouse_id) REFERENCES warehouses(id), FOREIGN KEY (created_by) REFERENCES users(id),
 INDEX ix_out_warehouse_date (warehouse_id,created_at), INDEX ix_out_date (created_at,id)
);
CREATE TABLE stock_in_details (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, stock_in_id BIGINT NOT NULL, product_id BIGINT NOT NULL,
 quantity INT NOT NULL CHECK (quantity > 0), unit_price DECIMAL(10,2) NOT NULL CHECK (unit_price >= 0),
 subtotal DECIMAL(20,2) GENERATED ALWAYS AS (quantity * unit_price) STORED,
 FOREIGN KEY (stock_in_id) REFERENCES stock_in(id), FOREIGN KEY (product_id) REFERENCES products(id),
 UNIQUE (stock_in_id,product_id), INDEX ix_in_line_product (product_id,stock_in_id)
);
CREATE TABLE stock_out_details (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, stock_out_id BIGINT NOT NULL, product_id BIGINT NOT NULL,
 quantity INT NOT NULL CHECK (quantity > 0), unit_price DECIMAL(10,2) NOT NULL CHECK (unit_price >= 0),
 subtotal DECIMAL(20,2) GENERATED ALWAYS AS (quantity * unit_price) STORED,
 FOREIGN KEY (stock_out_id) REFERENCES stock_out(id), FOREIGN KEY (product_id) REFERENCES products(id),
 UNIQUE (stock_out_id,product_id), INDEX ix_out_line_product (product_id,stock_out_id)
);
CREATE VIEW stock_receipts AS
 SELECT id, 'IMPORT' AS type, code, warehouse_id, supplier_id, NULL AS recipient_name,
        created_by, note, total_amount, status, created_at FROM stock_in
 UNION ALL
 SELECT id, 'EXPORT', code, warehouse_id, NULL, recipient_name,
        created_by, note, total_amount, status, created_at FROM stock_out;
CREATE VIEW stock_movements AS
 SELECT d.id, 'IMPORT' AS type, h.id AS receipt_id,h.code,h.warehouse_id,d.product_id,
        d.quantity,d.unit_price,d.subtotal,h.note,h.created_at
 FROM stock_in_details d JOIN stock_in h ON h.id=d.stock_in_id
 UNION ALL
 SELECT -d.id,'EXPORT',h.id,h.code,h.warehouse_id,d.product_id,
        d.quantity,d.unit_price,d.subtotal,h.note,h.created_at
 FROM stock_out_details d JOIN stock_out h ON h.id=d.stock_out_id;
