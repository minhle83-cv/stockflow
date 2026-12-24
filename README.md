# StockFlow Final

StockFlow là hệ thống quản lý kho dạng monolith, phục vụ REST API và giao diện tại [localhost:8081](http://localhost:8081). Dashboard đọc dữ liệu MySQL qua API. Phiếu nhập/xuất nhiều dòng cập nhật tồn theo SKU và kho trong cùng transaction.

| Thành phần | Môi trường Final |
|---|---|
| Workspace | `D:\Java Folder\stockflow-final`, nhánh `feature/final` |
| Backend | Spring Boot 4.1.2, Spring Security/JWT, Data JPA, Bean Validation |
| Frontend | HTML, CSS, Vanilla JavaScript, Fetch, Chart.js 4.5.1, Lucide 0.468.0 |
| Build | Java release 21, đã kiểm tra trên Temurin 25.0.5; Maven Wrapper 3.3.4, Maven 3.10.0 |
| Database | MySQL 8, `127.0.0.1:3306/stockflow_final_demo_db` |

## Chạy và đăng nhập

Nếu ứng dụng chưa chạy, mở PowerShell ở workspace Final rồi chạy:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\Start-Final.ps1
```

Thêm `-Build` ở lần chạy đầu hoặc sau khi thay đổi mã để Maven Wrapper build và chạy test trước khi mở ứng dụng. Script kiểm tra thư mục, nhánh và cổng 8081, nạp mật khẩu MySQL cùng JWT key từ DPAPI local và ghim JDBC URL của schema demo. Hibernate chạy `validate`. Nếu Final đã mở trên 8081, dùng phiên đang chạy.

Xem mật khẩu của `demo.admin`, `demo.warehouse` hoặc `demo.sales` trong terminal cá nhân:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\Get-DemoLogins.ps1
```

Mật khẩu demo được lưu bằng DPAPI trong hồ sơ Windows và dạng BCrypt trong MySQL. Chỉ chạy lệnh hiển thị mật khẩu ở terminal riêng. Nếu MySQL local chưa có schema demo, dùng `scripts/Initialize-Demo.ps1` với cách gọi PowerShell tương tự. Script dừng nếu schema demo đã tồn tại. Các file SQL trong `database/` tách schema, role/tài khoản và dữ liệu mẫu.

Nếu chạy bằng IDE, chọn cổng `8081`, dùng schema demo và cấp `DB_PASSWORD` cùng `JWT_SECRET` qua Run Configuration local. Kiểm tra các biến ghi đè URL nếu đã cấu hình từ bản cũ. Khi cần thay mật khẩu MySQL local, chạy `Set-LocalDatabase.ps1` để cập nhật file DPAPI.

### Thiết lập trên máy Windows khác

1. Clone nhánh Final vào đường dẫn của dự án: `git clone --branch feature/final --single-branch https://github.com/minhle83-cv/stockflow.git "D:\Java Folder\stockflow-final"`.
2. Cài JDK tương thích và MySQL 8 nếu chưa có. Đặt `DB_USERNAME` trong phiên chạy nếu tài khoản local khác `root`. Chạy `powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\Set-LocalDatabase.ps1` để nhập mật khẩu MySQL qua prompt ẩn. Cũng có thể cấp `DB_PASSWORD` bằng cấu hình local. Script tạo file DPAPI cho chính tài khoản Windows hiện tại.
3. Làm ấm cache Maven bằng `.\mvnw.cmd -Dtest=BackendApiTests test`. Chạy `powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\Initialize-Demo.ps1` để tạo schema và ba tài khoản mới. Script chỉ chạy khi schema demo chưa tồn tại.
4. Chạy `Start-Final.ps1 -Build` theo cú pháp PowerShell ở trên. Dùng `Get-DemoLogins.ps1` để lấy mật khẩu mới trên máy đó. DPAPI từ máy khác không dùng lại được. Các lần khởi động sau dùng lại schema và credential đã thiết lập, không chạy lại seed.

## Kiến trúc và các module

`Trình duyệt → REST Controller → Service → Repository → MySQL`

- `static/js/api.js` xử lý Fetch, Bearer token, phân trang và lỗi API. `app.js` điều hướng theo hash và quyền. `ui.js` dùng chung cho bảng, form và dialog. Các view nghiệp vụ nằm trong `dashboard.js`, `lists.js` và `receipts.js`.
- Authentication, catalog, đối tác, kho và người dùng được phân quyền bằng Spring Security. Backend kiểm tra lại các quyền mà giao diện đang hiển thị.
- Inventory là nguồn tồn duy nhất. Phiếu nhập/xuất ghi chứng từ và số dư trong một transaction. Màn hình lịch sử đọc từng dòng phiếu; dashboard đối soát từ các bảng thật.
- Toàn bộ JS thực thi, icon, Chart.js và ảnh đăng nhập được phục vụ cùng origin. Giao diện dùng CSS cục bộ và font sans-serif hệ thống. Ảnh kho của [imeenhae trên Pexels](https://www.pexels.com/photo/photo-of-warehouse-4277794/) được dùng theo [giấy phép Pexels](https://www.pexels.com/license/). License thư viện nằm cạnh các file vendor.

## Kiểm thử và trình bày

`verify` chạy cả 13 test backend: mock API, context MySQL chỉ đọc và test nghiệp vụ với fixture rollback trong schema demo. Khi chạy Wrapper trực tiếp với test MySQL, cấp `DB_PASSWORD` trong phiên chạy. `Start-Final.ps1 -Build` nạp biến này tự động. Dùng `.\mvnw.cmd -o "-Dtest=BackendApiTests" test` khi chỉ muốn test API mock. Khi 8081 đang phục vụ từ thư mục output, có thể build bằng bản sao tạm của POM/cây `src` để giữ JAR đang chạy.

Xem [kịch bản demo 6 phút](DEMO.md), [hợp đồng API](API.md), [tiến độ triển khai](PROGRESS.md) và [báo cáo audit](STOCKFLOW_ANALYSIS.md).
