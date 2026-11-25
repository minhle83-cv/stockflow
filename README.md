# 📦 StockFlow — Hệ thống Quản lý Kho hàng & Điều phối Nhập/Xuất

**StockFlow** là ứng dụng web Full-stack hỗ trợ số hóa quy trình quản lý kho hàng quy mô vừa và nhỏ. Hệ thống giúp theo dõi danh mục sản phẩm theo mã định danh duy nhất (SKU), điều phối giao dịch nhập/xuất theo thời gian thực, tự động cảnh báo ngưỡng tồn kho và bảo vệ toàn vẹn dữ liệu ở nhiều lớp.

---

## 🚀 Tính năng nổi bật

- **Xác thực & Bảo mật API:** Đăng ký, đăng nhập người dùng với mật khẩu mã hóa **BCrypt**; bảo vệ toàn bộ các API nghiệp vụ bằng **Spring Security + JWT** (tự động đăng xuất và điều hướng về trang đăng nhập khi phiên hết hạn).
- **Quản lý Danh mục & Sản phẩm (CRUD):**
  - Phân loại sản phẩm theo danh mục.
  - Chống trùng lặp mã sản phẩm (**SKU**) ở cả tầng nghiệp vụ và cơ sở dữ liệu.
  - Tự động gắn nhãn cảnh báo mức tồn kho trực quan (*An toàn* >= 10, *Sắp hết hàng* < 10, *Hết hàng* = 0).
  - Hỗ trợ tìm kiếm nhanh và phân trang dữ liệu phía máy chủ (`Pageable`).
- **Điều phối Nhập / Xuất kho (`IMPORT` / `EXPORT`):**
  - Tự động cập nhật số lượng tồn kho ngay lập tức khi phát sinh phiếu nhập/xuất và lưu vết toàn bộ lịch sử giao dịch.
  - Đảm bảo tính đồng bộ tuyệt đối qua **`@Transactional`** (tự động hoàn tác toàn bộ thao tác nếu xảy ra lỗi giữa chừng).
  - Chặn tuyệt đối các giao dịch xuất vượt quá số lượng tồn kho hiện tại.
- **Toàn vẹn dữ liệu & Xử lý lỗi tập trung:**
  - Kiểm soát xóa đồng bộ dữ liệu liên kết (`Cascade`) kèm hộp thoại xác nhận tránh thao tác nhầm.
  - Xử lý và chuẩn hóa mọi thông báo lỗi qua **`GlobalExceptionHandler`**.
- **Dashboard Thống kê:** Tổng hợp trực quan số lượng danh mục, tổng mặt hàng, tổng tồn kho và danh sách hàng hóa cần nhập bổ sung.

---

## 🛠️ Công nghệ sử dụng

- **Backend:** Java 17+, Spring Boot, Spring Security, Spring Data JPA, JWT (JSON Web Token)
- **Database:** MySQL 8.0+
- **Frontend:** HTML5, Tailwind CSS, Vanilla JavaScript (SPA - Fetch API)
- **Công cụ hỗ trợ:** Maven, Git

---

## 🗄️ Kiến trúc Cơ sở dữ liệu

Hệ thống được thiết kế theo mô hình quan hệ chuẩn hóa gồm **4 bảng chính**:

1. `users`: Lưu thông tin tài khoản, mật khẩu đã mã hóa và phân quyền.
2. `categories`: Danh mục phân loại hàng hóa.
3. `products`: Thông tin chi tiết từng sản phẩm, mã định danh `sku` (`UNIQUE`), đơn giá và số lượng tồn kho hiện tại `stock_quantity` (>= 0).
4. `inventory_transactions`: Nhật ký toàn bộ các phiếu `IMPORT` / `EXPORT`, số lượng biến động, ghi chú và thời điểm phát sinh.

    [ categories ] (1) ──────< (N) [ products ] (1) ──────< (N) [ inventory_transactions ]

---

## ⚙️ Hướng dẫn cài đặt & Chạy dự án (Local)

### 1. Yêu cầu môi trường
- **JDK:** Phiên bản 17 trở lên
- **Maven:** Phiên bản 3.8+
- **MySQL:** Phiên bản 8.0+

### 2. Khởi tạo Cơ sở dữ liệu
Tạo một database mới trong MySQL (ví dụ: `stockflow_db`):

    CREATE DATABASE stockflow_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

### 3. Cấu hình `application.properties`
Mở file `src/main/resources/application.properties` và cập nhật thông tin kết nối phù hợp với máy của bạn:

    # Cấu hình kết nối MySQL
    spring.datasource.url=jdbc:mysql://localhost:3306/stockflow_db?useSSL=false&serverTimezone=UTC
    spring.datasource.username=your_mysql_username
    spring.datasource.password=your_mysql_password

    # Cấu hình JPA / Hibernate
    spring.jpa.hibernate.ddl-auto=update
    spring.jpa.show-sql=true

    # Cấu hình JWT
    jwt.secret=your_base64_encoded_secret_key_here
    jwt.expiration=86400000

### 4. Chạy ứng dụng
Mở terminal tại thư mục gốc của dự án và chạy lệnh:

    mvn spring-boot:run

Sau khi server khởi động thành công (mặc định tại cổng `8080`), mở trình duyệt và truy cập:
- **Giao diện Web:** `http://localhost:8080`

---
