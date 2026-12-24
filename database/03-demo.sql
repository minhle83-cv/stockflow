USE stockflow_final_demo_db;
START TRANSACTION;
INSERT INTO warehouses(id,code,name,location,description) VALUES
 (1,'HN-CENTRAL','Kho Ha Noi','Hai Ba Trung, Ha Noi','Thiet bi cong nghe va linh kien'),
 (2,'DN-REGIONAL','Kho Da Nang','Hai Chau, Da Nang','Dieu phoi mien Trung'),
 (3,'HCM-SOUTH','Kho Ho Chi Minh','Tan Binh, TP HCM','Hang san sang giao mien Nam');
INSERT INTO categories(id,name,description) VALUES
 (1,'Ket noi va sac','Phu kien USB-C va cap sac'),(2,'Luu tru','SSD va bo nho di dong'),
 (3,'Man hinh va video','Thiet bi hien thi va hop truc tuyen'),(4,'Thiet bi ngoai vi','Ban phim, chuot va am thanh'),
 (5,'Thiet bi mang','Ha tang mang van phong'),(6,'Vat tu van phong','May in va vat tu tieu hao');
INSERT INTO suppliers(id,name,contact_name,email,phone,address) VALUES
 (1,'Bac Ha Distribution','Minh Anh','sales@bacha.example','02473000001','Ha Noi'),
 (2,'Pacific Components','Thanh Binh','orders@pacific.example','02367300002','Da Nang'),
 (3,'Sao Viet Digital','Linh Tran','sales@saoviet.example','02873000003','TP HCM'),
 (4,'Mekong Office Supply','Ha Pham','orders@mekong.example','02873000004','TP HCM'),
 (5,'Lan Son Network','An Nguyen','sales@lanson.example','02473000005','Ha Noi'),
 (6,'Zenith Electronics','Bao Le','orders@zenith.example','02367300006','Da Nang');
INSERT INTO products(id,sku,name,category_id,unit,cost_price,selling_price,min_stock_level) VALUES
(1,'TECH-001','USB-C Hub 8-in-1',1,'cai',70000,99000,4),
(2,'TECH-002','Dock Thunderbolt 4',1,'cai',115000,154000,5),
(3,'TECH-003','Cap HDMI 2m',1,'cai',160000,209000,6),
(4,'TECH-004','Adapter USB-C 65W',1,'cai',205000,264000,7),
(5,'TECH-005','SSD NVMe 1TB',2,'cai',250000,319000,8),
(6,'TECH-006','SSD SATA 512GB',2,'cai',295000,374000,4),
(7,'TECH-007','USB Flash 128GB',2,'cai',340000,429000,5),
(8,'TECH-008','The Nho SD 256GB',2,'cai',385000,484000,6),
(9,'TECH-009','Man Hinh 24 inch IPS',3,'cai',430000,539000,7),
(10,'TECH-010','Man Hinh 27 inch QHD',3,'cai',475000,594000,8),
(11,'TECH-011','Gia Do Man Hinh',3,'cai',520000,649000,4),
(12,'TECH-012','Webcam Full HD',3,'cai',565000,704000,5),
(13,'TECH-013','Ban Phim Co TKL',4,'cai',610000,759000,6),
(14,'TECH-014','Chuot Khong Day',4,'cai',655000,814000,7),
(15,'TECH-015','Tai Nghe USB',4,'cai',700000,869000,8),
(16,'TECH-016','Loa Hoi Nghi',4,'cai',745000,924000,4),
(17,'TECH-017','Router Wi-Fi 6',5,'cai',790000,979000,5),
(18,'TECH-018','Switch Gigabit 8 Port',5,'cai',835000,1034000,6),
(19,'TECH-019','Cap Mang Cat6 5m',5,'cai',880000,1089000,7),
(20,'TECH-020','Bo Chuyen USB Ethernet',5,'cai',925000,1144000,8),
(21,'TECH-021','May In Laser',6,'cai',970000,1199000,4),
(22,'TECH-022','Hop Muc Laser',6,'hop',1015000,1254000,5),
(23,'TECH-023','Giay In A4 80gsm',6,'hop',1060000,1309000,6),
(24,'TECH-024','Tem Nhan Nhiet 50x30',6,'hop',1105000,1364000,7);
INSERT INTO stock_in(id,code,supplier_id,warehouse_id,created_by,note,total_amount,created_at) VALUES
(1,'IN-DEMO-001',1,1,2,'Nhap hang dinh ky',0,CURRENT_DATE - INTERVAL 76 DAY),
(2,'IN-DEMO-002',2,2,2,'Nhap hang dinh ky',0,CURRENT_DATE - INTERVAL 75 DAY),
(3,'IN-DEMO-003',3,3,2,'Nhap hang dinh ky',0,CURRENT_DATE - INTERVAL 74 DAY),
(4,'IN-DEMO-004',4,1,2,'Nhap hang dinh ky',0,CURRENT_DATE - INTERVAL 73 DAY),
(5,'IN-DEMO-005',5,2,2,'Nhap hang dinh ky',0,CURRENT_DATE - INTERVAL 72 DAY),
(6,'IN-DEMO-006',6,3,2,'Nhap hang dinh ky',0,CURRENT_DATE - INTERVAL 71 DAY),
(7,'IN-DEMO-007',1,1,2,'Nhap hang dinh ky',0,CURRENT_DATE - INTERVAL 70 DAY),
(8,'IN-DEMO-008',2,2,2,'Nhap hang dinh ky',0,CURRENT_DATE - INTERVAL 69 DAY),
(9,'IN-DEMO-009',3,3,2,'Nhap hang dinh ky',0,CURRENT_DATE - INTERVAL 68 DAY),
(10,'IN-DEMO-010',4,1,2,'Nhap hang dinh ky',0,CURRENT_DATE - INTERVAL 67 DAY),
(11,'IN-DEMO-011',5,2,2,'Nhap hang dinh ky',0,CURRENT_DATE - INTERVAL 66 DAY),
(12,'IN-DEMO-012',6,3,2,'Nhap hang dinh ky',0,CURRENT_DATE - INTERVAL 65 DAY),
(13,'IN-DEMO-013',1,1,2,'Nhap hang dinh ky',0,CURRENT_DATE - INTERVAL 64 DAY),
(14,'IN-DEMO-014',2,2,2,'Nhap hang dinh ky',0,CURRENT_DATE - INTERVAL 63 DAY),
(15,'IN-DEMO-015',3,3,2,'Nhap hang dinh ky',0,CURRENT_DATE - INTERVAL 62 DAY),
(16,'IN-DEMO-016',4,1,2,'Nhap hang dinh ky',0,CURRENT_DATE - INTERVAL 61 DAY),
(17,'IN-DEMO-017',5,2,2,'Nhap hang dinh ky',0,CURRENT_DATE - INTERVAL 60 DAY),
(18,'IN-DEMO-018',6,3,2,'Nhap hang dinh ky',0,CURRENT_DATE - INTERVAL 59 DAY),
(19,'IN-DEMO-019',1,1,2,'Nhap hang dinh ky',0,CURRENT_DATE - INTERVAL 58 DAY),
(20,'IN-DEMO-020',2,2,2,'Nhap hang dinh ky',0,CURRENT_DATE - INTERVAL 57 DAY),
(21,'IN-DEMO-021',3,3,2,'Nhap hang dinh ky',0,CURRENT_DATE - INTERVAL 56 DAY),
(22,'IN-DEMO-022',4,1,2,'Nhap hang dinh ky',0,CURRENT_DATE - INTERVAL 55 DAY),
(23,'IN-DEMO-023',5,2,2,'Nhap hang dinh ky',0,CURRENT_DATE - INTERVAL 54 DAY),
(24,'IN-DEMO-024',6,3,2,'Nhap hang dinh ky',0,CURRENT_DATE - INTERVAL 53 DAY);
INSERT INTO stock_out(id,code,warehouse_id,created_by,recipient_name,note,total_amount,created_at) VALUES
(1,'OUT-DEMO-001',1,3,'Doi tac van phong 1','Xuat hang theo don',0,CURRENT_DATE - INTERVAL 29 DAY),
(2,'OUT-DEMO-002',2,3,'Doi tac van phong 2','Xuat hang theo don',0,CURRENT_DATE - INTERVAL 28 DAY),
(3,'OUT-DEMO-003',3,3,'Doi tac van phong 3','Xuat hang theo don',0,CURRENT_DATE - INTERVAL 27 DAY),
(4,'OUT-DEMO-004',1,3,'Doi tac van phong 4','Xuat hang theo don',0,CURRENT_DATE - INTERVAL 26 DAY),
(5,'OUT-DEMO-005',2,3,'Doi tac van phong 5','Xuat hang theo don',0,CURRENT_DATE - INTERVAL 25 DAY),
(6,'OUT-DEMO-006',3,3,'Doi tac van phong 6','Xuat hang theo don',0,CURRENT_DATE - INTERVAL 24 DAY),
(7,'OUT-DEMO-007',1,3,'Doi tac van phong 7','Xuat hang theo don',0,CURRENT_DATE - INTERVAL 23 DAY),
(8,'OUT-DEMO-008',2,3,'Doi tac van phong 8','Xuat hang theo don',0,CURRENT_DATE - INTERVAL 22 DAY),
(9,'OUT-DEMO-009',3,3,'Doi tac van phong 9','Xuat hang theo don',0,CURRENT_DATE - INTERVAL 21 DAY),
(10,'OUT-DEMO-010',1,3,'Doi tac van phong 10','Xuat hang theo don',0,CURRENT_DATE - INTERVAL 20 DAY),
(11,'OUT-DEMO-011',2,3,'Doi tac van phong 11','Xuat hang theo don',0,CURRENT_DATE - INTERVAL 19 DAY),
(12,'OUT-DEMO-012',3,3,'Doi tac van phong 12','Xuat hang theo don',0,CURRENT_DATE - INTERVAL 18 DAY),
(13,'OUT-DEMO-013',1,3,'Doi tac van phong 13','Xuat hang theo don',0,CURRENT_DATE - INTERVAL 17 DAY),
(14,'OUT-DEMO-014',2,3,'Doi tac van phong 14','Xuat hang theo don',0,CURRENT_DATE - INTERVAL 16 DAY),
(15,'OUT-DEMO-015',3,3,'Doi tac van phong 15','Xuat hang theo don',0,CURRENT_DATE - INTERVAL 15 DAY),
(16,'OUT-DEMO-016',1,3,'Doi tac van phong 16','Xuat hang theo don',0,CURRENT_DATE - INTERVAL 14 DAY),
(17,'OUT-DEMO-017',2,3,'Doi tac van phong 17','Xuat hang theo don',0,CURRENT_DATE - INTERVAL 13 DAY),
(18,'OUT-DEMO-018',3,3,'Doi tac van phong 18','Xuat hang theo don',0,CURRENT_DATE - INTERVAL 12 DAY),
(19,'OUT-DEMO-019',1,3,'Doi tac van phong 19','Xuat hang theo don',0,CURRENT_DATE - INTERVAL 11 DAY),
(20,'OUT-DEMO-020',2,3,'Doi tac van phong 20','Xuat hang theo don',0,CURRENT_DATE - INTERVAL 10 DAY),
(21,'OUT-DEMO-021',3,3,'Doi tac van phong 21','Xuat hang theo don',0,CURRENT_DATE - INTERVAL 9 DAY),
(22,'OUT-DEMO-022',1,3,'Doi tac van phong 22','Xuat hang theo don',0,CURRENT_DATE - INTERVAL 8 DAY),
(23,'OUT-DEMO-023',2,3,'Doi tac van phong 23','Xuat hang theo don',0,CURRENT_DATE - INTERVAL 7 DAY),
(24,'OUT-DEMO-024',3,3,'Doi tac van phong 24','Xuat hang theo don',0,CURRENT_DATE - INTERVAL 6 DAY);

INSERT INTO stock_in_details(stock_in_id,product_id,quantity,unit_price)
 SELECT h.id,p.id,12+MOD(h.id,18),p.cost_price FROM stock_in h JOIN products p ON p.id=h.id
 UNION ALL
 SELECT h.id,p.id,7+MOD(h.id,7),p.cost_price FROM stock_in h JOIN products p ON p.id=MOD(h.id,24)+1;
INSERT INTO stock_out_details(stock_out_id,product_id,quantity,unit_price)
 SELECT d.stock_in_id,d.product_id,
        GREATEST(1,d.quantity-CASE MOD(d.product_id,8) WHEN 0 THEN 0 WHEN 1 THEN 1 ELSE 8 END),
        p.selling_price
 FROM stock_in_details d JOIN products p ON p.id=d.product_id;
UPDATE stock_in h JOIN (SELECT stock_in_id,SUM(subtotal) AS total FROM stock_in_details GROUP BY stock_in_id) d
 SET h.total_amount=d.total WHERE h.id=d.stock_in_id;
UPDATE stock_out h JOIN (SELECT stock_out_id,SUM(subtotal) AS total FROM stock_out_details GROUP BY stock_out_id) d
 SET h.total_amount=d.total WHERE h.id=d.stock_out_id;
INSERT INTO inventory(product_id,warehouse_id,quantity)
 SELECT product_id,warehouse_id,SUM(CASE type WHEN 'IMPORT' THEN quantity ELSE -quantity END)
 FROM stock_movements GROUP BY product_id,warehouse_id;
COMMIT;
