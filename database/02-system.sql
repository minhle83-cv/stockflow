USE stockflow_final_demo_db;
START TRANSACTION;
INSERT INTO roles(id,name,description) VALUES
 (1,'ADMIN','System administration'),(2,'WAREHOUSE_STAFF','Warehouse operations'),
 (3,'SALES_STAFF','Sales and dispatch'),(4,'USER','Catalog read access');
INSERT INTO users(id,username,password,email,full_name) VALUES
 (1,'demo.admin',@admin_hash,'admin@stockflow.example','StockFlow Demo Admin'),
 (2,'demo.warehouse',@warehouse_hash,'warehouse@stockflow.example','StockFlow Demo Warehouse'),
 (3,'demo.sales',@sales_hash,'sales@stockflow.example','StockFlow Demo Sales');
INSERT INTO user_roles(user_id,role_id) VALUES (1,1),(2,2),(3,3);
COMMIT;
