# StockFlow — Nhật ký Phase 2

Ngày 25/12/2026. Phạm vi `D:\Java Folder\stockflow-final`, nhánh `feature/final`, schema `stockflow_final_db`, cổng `8081`. Đã đọc lại [báo cáo Phase 1](STOCKFLOW_ANALYSIS.md). Worktree ban đầu có thay đổi ở POM và YAML cùng báo cáo audit chưa được theo dõi bởi Git.

## Các tệp đã sửa

| Tệp | Nguyên nhân và xử lý |
|---|---|
| [pom.xml](pom.xml) | Từ JDK 23, đặt Lombok trên classpath thông thường chưa đủ để javac chạy bộ sinh mã. Khai báo Lombok trong `maven-compiler-plugin/annotationProcessorPaths` và dùng `${lombok.version}` từ Spring Boot để bản compile và processor cùng phiên bản. |
| [Inventory.java](src/main/java/com/example/stockflow/entity/Inventory.java) | Lombok builder bỏ qua giá trị khởi tạo `quantity = 0`. Thêm `@Builder.Default` để builder giữ đúng giá trị mặc định đã khai báo khi caller bỏ qua trường. |
| [StockIn.java](src/main/java/com/example/stockflow/entity/StockIn.java), [StockOut.java](src/main/java/com/example/stockflow/entity/StockOut.java) | Áp dụng cùng cách cho `totalAmount = BigDecimal.ZERO` và `status = "COMPLETED"`. Bộ giá trị tường minh mà caller truyền vẫn được dùng. |
| [application.yml](src/main/resources/application.yml) | Đổi mặc định `ddl-auto` thành `none` để Hibernate không tự cập nhật schema khi khởi động. URL, cổng và các fallback local đang có được giữ nguyên. |
| [DataInitializer.java](src/main/java/com/example/stockflow/security/DataInitializer.java) | Thêm `app.seed-roles` để test và smoke run có thể tắt bước tạo role. Chạy thông thường vẫn giữ mặc định bật như trước. |
| [StockflowApplicationTests.java](src/test/java/com/example/stockflow/StockflowApplicationTests.java) | Ghim URL test vào Final, tắt DDL, Spring SQL init và role seeding. Hikari chạy `SET SESSION TRANSACTION READ ONLY` trên mỗi kết nối mới. Connector/J được cấu hình để thay đổi cờ JDBC read-only không ghi đè trạng thái session ở server. Test đọc tên schema, trạng thái chỉ đọc và kiểm tra bean seeding vắng mặt. |
| [README.md](README.md) | Cập nhật phiên bản, hướng dẫn build/test/chạy bằng Wrapper, địa chỉ Final và cách truyền cấu hình nhạy cảm. |
| [PROGRESS.md](PROGRESS.md) | Ghi phạm vi, lệnh, bằng chứng và đề xuất checkpoint. |

`User.roles` vẫn được khởi tạo bằng tập hợp mutable khi dùng constructor không tham số, và dùng `@Singular` khi tạo qua builder. Luồng đăng ký đã truyền tập role tường minh. Giữ cảnh báo cấu hình này để bảo toàn cách khởi tạo hai đường dẫn. Cảnh báo JDK về `Unsafe` và Mockito/agent động vẫn xuất hiện trong log, còn build và test chạy thành công.

Giữ Java release 21, Temurin 25.0.5 trên máy audit, Spring Boot 4.1.2, Maven Wrapper 3.3.4, Maven 3.10.0, Compiler Plugin 3.15.0 và Lombok 1.18.48. Tính tương thích trên máy hiện tại được xác nhận bằng compile, package và startup thực tế. [Thiết lập Maven của Lombok](https://projectlombok.org/setup/maven) · [Tài liệu Maven Compiler Plugin 3.15.0](https://maven.apache.org/components/plugins-archives/maven-compiler-plugin-3.15.0/compile-mojo.html)

## Lệnh và kết quả

Để tránh thay output mà tiến trình IntelliJ đang phục vụ, build từ bản sao tạm **chỉ gồm POM và cây `src` của Final**, với output ban đầu trống. Các lệnh vẫn gọi Wrapper của worktree Final:

```powershell
.\mvnw.cmd -v
.\mvnw.cmd -B -o -f (Join-Path $auditBuildDir 'pom.xml') package
```

- Lượt đầu, Maven biên dịch thành công. Test báo `@@session.transaction_read_only = 0` khi chỉ thiết lập chế độ đọc qua tham số URL. Test đã dừng ở assertion. Sau khi chuyển sang khởi tạo kết nối Hikari và chặn Connector/J đồng bộ cờ JDBC về server, lượt package từ output trống **thành công**.
- Lượt cuối biên dịch 51 tệp chính và 1 tệp test, chạy **1 test, 0 lỗi, 0 bỏ qua**, tạo JAR Spring Boot. Không truyền cờ `maven.compiler.proc`. Test chỉ có truy vấn đọc, không mở cổng HTTP.
- Đã đối chiếu SHA-256 khi chép JAR vào `target/phase2-runtime`. Chỉ dừng PID 14288 sau khi xác minh tiến trình Java có classpath của Final, lớp chính StockFlow và sở hữu cổng 8081. JAR mới chạy từ thư mục Final với PID 15148.

Lệnh khởi động đã dùng, viết lại theo đường dẫn tương đối trong Final:

```powershell
java -jar target/phase2-runtime/stockflow-0.0.1-SNAPSHOT.jar --server.port=8081 '--spring.datasource.url=jdbc:mysql://127.0.0.1:3306/stockflow_final_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true' --spring.jpa.hibernate.ddl-auto=none --spring.sql.init.mode=never --app.seed-roles=false
```

Tomcat báo lắng nghe cổng 8081 và Hibernate báo catalog `stockflow_final_db`. Startup và smoke run tắt bước seed cùng hai cơ chế khởi tạo schema. Kết quả trên JAR mới:

| Probe HTTP | Kết quả |
|---|---|
| `GET /` và `GET /index.html` | 200, có markup StockFlow |
| `GET /api/v1/products` | 200, trang rỗng với tổng 0 sản phẩm |
| `GET /api/v1/products/9223372036854775807` | 404 |
| `GET /api/v1/categories`, `/api/v1/warehouses`, `/api/v1/transactions`, `/api/v1/transactions/stats` khi thiếu token | 403 |

Phạm vi xác minh là build, kết nối chỉ đọc, startup và HTTP smoke test. Các thao tác CRUD có ghi, đăng nhập thành công và nghiệp vụ nhập/xuất vẫn chưa được test trong Phase 2. Không thay đổi schema hoặc các bản ghi tồn hiện có trong lúc thực hiện. JAR smoke test vẫn lắng nghe ở cổng 8081.

## Cấu hình nhạy cảm và checkpoint Git

Các giá trị dự phòng local có từ trước được giữ để bảo toàn cấu hình đang chạy. Git checkpoint chỉ nên chứa mã đã rà soát. `application.yml` đang trộn thay đổi local đã có từ trước với thay đổi `ddl-auto` của Phase 2. Hãy chọn riêng dòng cấu hình an toàn bằng staging từng phần hoặc chuẩn bị một bản YAML đã bỏ giá trị nhạy cảm. Kiểm tra token và mật khẩu cả trong diff được stage lẫn cấu hình được đóng gói nếu định chia sẻ JAR. Namespace JWT hiện hữu được mô tả trong README để cấu hình môi trường đúng mà không đổi khóa đang dùng trong Phase 2.

Đề xuất một commit sau khi duyệt với thông điệp `build: stabilize StockFlow Final baseline`. Review danh sách tệp và nội dung đã stage trước khi commit. Có thể checkpoint báo cáo Phase 1 riêng. Chưa stage, commit, merge hay push.


## Phase 3 — Chuẩn hóa API và Security

Ngày 25/12/2026. Thực hiện liên tục trên `D:\Java Folder\stockflow-final`, nhánh `feature/final`, schema `stockflow_final_db`, cổng `8081`. Giữ các thay đổi đã có từ Phase 1 và Phase 2, bỏ qua checkpoint Git.

### Hợp đồng API và validation

- Các controller dùng chung `ApiResponse`, với `status`, `message`, `timestamp` và `data` khi có. Factory tạo HTTP status và body từ cùng một giá trị. Tạo tài khoản, danh mục, sản phẩm, kho và giao dịch trả `201`.
- Handler trả `400` cho payload/tham số sai, `401` cho chưa xác thực hoặc đăng nhập thất bại, `403` cho thiếu quyền, `404` cho tài nguyên không tồn tại, `409` cho xung đột dữ liệu, `500` với thông báo chung khi hệ thống lỗi. Validation trả tên trường và thông báo trong `data`. SQL và stack trace không đưa vào response lỗi.
- Đối chiếu metadata MySQL Final bằng truy vấn chỉ đọc. DTO kiểm tra chuỗi bắt buộc, định dạng email, độ dài tên/SKU, ID dương, số lượng và độ chính xác giá `DECIMAL(10,2)`. Mô tả sản phẩm có giới hạn 16.000 ký tự để nằm trong dung lượng cột TEXT. Giữ quy tắc giá dương, tồn sản phẩm không âm và số lượng giao dịch dương.
- Sản phẩm tiếp tục tìm theo tên/SKU và lọc `categoryId`. Giao dịch tiếp tục lọc `productId` và `type`. Page bắt đầu từ 0, size từ 1 đến 100. Sort sản phẩm hỗ trợ `id, sku, name, price, quantity`; sort giao dịch hỗ trợ `id, createdAt, type, quantity`. Chấp nhận asc/desc không phân biệt hoa thường và thêm ID làm thứ tự phụ. `data.content`, `data.totalElements`, `data.totalPages` là hợp đồng rõ ràng cho giao diện.
- Giữ các URL API hiện có. Giao diện đọc roles từ response login, hiện thao tác phù hợp quyền, hiển thị lỗi theo trường và yêu cầu đăng nhập lại khi token cũ bị từ chối. Thay đổi giao diện chỉ phục vụ hợp đồng API/quyền, backend là lớp thực thi quyền.

Ví dụ khi dùng tài khoản có quyền đăng nhập, `GET /api/v1/products?page=0&size=10&sortBy=name&sortDir=asc` trả 200. Phần nội dung minh họa dưới đây dùng dữ liệu trống.

```json
{
  "status": 200,
  "message": "Fetched products",
  "data": {"content": [], "number": 0, "size": 10, "totalElements": 0, "totalPages": 0, "first": true, "last": true},
  "timestamp": "2026-12-24T18:55:33Z"
}
```

Gửi `POST /api/v1/auth/register` với body `{}` trả 400 và dữ liệu các trường sai. Ví dụ định dạng:

```json
{
  "status": 400,
  "message": "Validation failed",
  "data": {"username": "Username is required", "email": "Email is required", "password": "Password is required"},
  "timestamp": "2026-12-24T18:55:33Z"
}
```

### JWT và phân quyền

JWT dùng cùng namespace `jwt.secret` và `jwt.expiration` trong YAML và Java. Khóa từ `JWT_SECRET` là bắt buộc, hạn mặc định 24 giờ. Không có khóa dự phòng JWT trong mã. README hướng dẫn cấp khóa local ngoài repo. JAR Final được chạy với khóa của phiên, lưu DPAPI trong hồ sơ Windows nếu cần tạo mới. Giá trị khóa không xuất hiện trong tài liệu hoặc lệnh chạy. Phiên đăng nhập Phase 2 cần đăng nhập lại.

BCrypt băm mật khẩu khi đăng ký. Luồng đăng ký giới hạn mật khẩu 72 byte UTF-8 để phù hợp BCrypt và luôn lấy quyền `USER`, dùng `ROLE_USER` nếu chỉ có tên legacy. Các trường quyền gửi kèm request được bỏ qua. Provider xác thực mật khẩu và chặn tài khoản có `is_active` khác true. Mỗi request có Bearer token xác thực lại người dùng và quyền từ DB. Token sai định dạng, sai chữ ký, thiếu thời hạn, hết hạn, user mất hoặc inactive không cấp authentication. Security filter và method security phân biệt 401 và 403. Response đăng nhập chỉ trả role nghiệp vụ, bỏ authority kỹ thuật do framework thêm.

| Endpoint / thao tác | Chưa đăng nhập | USER | SALES_STAFF | WAREHOUSE_STAFF | ADMIN |
|---|---|---|---|---|---|
| Trang tĩnh, đăng nhập, đăng ký | Có | Có | Có | Có | Có |
| Đọc sản phẩm và danh mục | 401 | Có | Có | Có | Có |
| Đọc kho, lịch sử giao dịch và stats | 401 | 403 | Có | Có | Có |
| Thêm/sửa sản phẩm, danh mục, kho | 401 | 403 | 403 | Có | Có |
| Xóa sản phẩm, danh mục, kho | 401 | 403 | 403 | 403 | Có |
| Tạo giao dịch IMPORT | 401 | 403 | 403 | Có | Có |
| Tạo giao dịch EXPORT | 401 | 403 | Có | Có | Có |

So sánh quyền dùng đúng một tiền tố `ROLE_`. Final hiện có `ADMIN`, `ROLE_ADMIN`, `USER`, `ROLE_USER`, `WAREHOUSE_STAFF` và `SALES_STAFF`. Hệ thống chuẩn hóa và gộp quyền tương đương lúc nạp tài khoản, giữ nguyên bản ghi và liên kết đã có. Quyền với người dùng có nhiều role là hợp của các quyền đã cấp. Vai trò ngoài ma trận không tự nhận quyền nghiệp vụ. Có thể thống nhất tên role trong một migration riêng sau khi kiểm kê tài khoản và được duyệt.

### File thay đổi trong Phase 3

| Nhóm | Tệp |
|---|---|
| Controller | `AuthController.java`, `CategoryController.java`, `ProductController.java`, `WarehouseController.java`, `InventoryTransactionController.java` |
| DTO | `ApiResponse.java`, `AuthResponse.java`, `CategoryDTO.java`, `LoginRequest.java`, `ProductRequest.java`, `RegisterRequest.java`, `TransactionRequest.java`, `WarehouseDTO.java`, thêm `PageResponse.java`, bỏ `ProductDTO.java` và `ErrorResponse.java` không có caller |
| Xử lý lỗi | `GlobalExceptionHandler.java`, thêm `ConflictException.java` |
| Nghiệp vụ và query | `AuthService.java`, `CategoryService.java`, `WarehouseService.java`, `ProductService.java`, `InventoryTransactionService.java`, thêm `PageQuery.java`, bỏ phương thức repository không dùng ở `WarehouseRepository.java` |
| Security | `SecurityConfig.java`, `CustomUserDetailsService.java`, `JwtTokenProvider.java`, `JwtAuthenticationFilter.java` |
| Cấu hình, UI và tài liệu | `application.yml`, `static/index.html`, `README.md`, `PROGRESS.md` |
| Test | `BackendApiTests.java` mới và `StockflowApplicationTests.java` bổ sung khóa riêng cho test |

### Build và xác minh

- Chạy `mvnw.cmd -B -o -f <pom-bản-sao-tạm-của-Final> verify` với output mới. **BUILD SUCCESS**. Biên dịch 52 tệp Java chính, đóng gói JAR và chạy **8 test đạt, 0 lỗi, 0 bỏ qua**. Gồm 7 bài test API/security dùng mock và 1 test context nối MySQL Final chỉ đọc, giữ bảo vệ từ Phase 2.
- Test API xác minh cả body và status ở các nhánh 200, 201, 400, 401, 403, 404, 409 và 500, phản hồi không lộ lỗi hệ thống, phân trang sản phẩm/giao dịch, BCrypt, đăng ký bỏ qua quyền được gửi, role legacy, token lỗi/hết hạn/thiếu hạn, tài khoản inactive, sales bị chặn nhập kho và quyền xóa chỉ cho admin.
- Kiểm tra hai script nội tuyến bằng `node --check`. `git diff --check` đạt. Staging area vẫn trống.
- So SHA-256 của JAR trước khi chạy. Xác minh PID 15148 là JAR Phase 2 của StockFlow-final đang giữ 8081 trước khi dừng. PID 13776 chạy JAR mới tại `target/phase3-runtime`. Log xác nhận cổng `8081` và catalog `stockflow_final_db`. Khi khởi động đã ghim URL Final và tắt schema initialization cùng role seeding.
- HTTP trên JAR thật xác minh `/` và `/index.html` trả 200, API sản phẩm thiếu hoặc sai token trả 401, danh mục/kho/stats thiếu token trả 401, đăng ký body rỗng trả 400 với từng trường, đăng nhập bằng user thử không tồn tại trả 401. Phân quyền và login thành công đã được xác minh bằng test cô lập. Không dùng tài khoản thật để chạy test ghi dữ liệu.

### Phần còn lại

Giữ nguyên mô hình tồn kho, công thức nhập/xuất và dữ liệu hiện có. Các vấn đề tồn mồ côi, mã kho trùng, tranh chấp cập nhật số lượng và việc sửa số lượng trực tiếp ở sản phẩm vẫn thuộc phạm vi tiếp theo. Kiểm tra mã kho trùng khi tạo vẫn là kiểm tra tầng service vì Final chưa có unique index cho mã kho. Chưa có màn hình cấp role. Các fallback mật khẩu MySQL local đã có từ trước và lịch sử Git cần được xử lý riêng trước khi chia sẻ repo. Không migration, không xóa dữ liệu và không thực hiện checkpoint Git ở Phase 3.


## Phase 4 — Warehouse operations và database demo

Triển khai trên `D:\Java Folder\stockflow-final`, nhánh `feature/final`. JAR Phase 4 chạy tại `http://localhost:8081`, PID 13276 trong lượt xác minh, kết nối `stockflow_final_demo_db`. Trước khi thay JAR đã xác minh PID 13776 là StockFlow-final Phase 3 trên 8081. Không thao tác trên hai schema cũ, project gốc hay cổng 8080.

### Chức năng và quyết định thiết kế

- Hoàn thiện danh mục, sản phẩm, nhà cung cấp, kho và quản trị tài khoản ADMIN. Tài khoản hỗ trợ gán role và bật/tắt. API tài khoản dùng DTO không có mật khẩu/hash. Khóa ngoại bảo vệ bản ghi đã có tham chiếu, ví dụ có thể ngừng kích hoạt nhà cung cấp hoặc sản phẩm khi cần giữ lịch sử.
- `inventory` có khóa duy nhất theo `(product_id, warehouse_id)` và CHECK số lượng không âm. Tổng tồn SKU là phép cộng đọc từ `inventory`; cột tồn độc lập trên `products` và hai bảng nhật ký cũ không xuất hiện trong schema mới. Lịch sử đọc từ view `stock_movements`, hợp nhất dòng phiếu nhập và xuất.
- Phiếu nhiều dòng lưu kho, người lập, ngày, ghi chú và bên giao nhận thích hợp. Chi tiết lưu đơn giá tại thời điểm lập, subtotal do MySQL tính, tổng phiếu tính từ các dòng. Xuất dùng giá bán hiện tại. Phiếu hoàn tất chỉ có API đọc. Đường dẫn giao dịch cũ chuyển request một dòng vào cùng service.
- Một transaction ghi phiếu và tồn. Service khóa các dòng sản phẩm theo thứ tự ID trước khi khóa dòng tồn theo kho. Nhờ vậy cả trường hợp hai request cùng tạo dòng tồn mới cho cùng SKU cũng được tuần tự hóa. Khóa theo SKU có thể khiến hai kho khác nhau chờ nhau khi xử lý cùng SKU, là đánh đổi có chủ đích để thiết kế dễ kiểm chứng ở quy mô đồ án.
- Dashboard đọc trực tiếp MySQL: KPI toàn hệ thống, xu hướng theo ngày, tồn theo kho, cơ cấu trạng thái, SKU sắp hết/hết và phiếu gần đây. Giá trị tồn demo tính theo số lượng nhân giá vốn hiện hành. Bảng tồn hiện tại phân biệt trạng thái theo ngưỡng cấu hình, giao diện cũ được bổ sung chọn kho, nhà cung cấp, đơn giá nhập và dùng ngưỡng sản phẩm. Form phiếu nhiều dòng và các màn hình quản trị mới là phần kết nối UI ở Phase 5.
- Phân quyền chính: ADMIN quản trị tất cả; WAREHOUSE_STAFF tạo/sửa dữ liệu kho và lập phiếu nhập/xuất; SALES_STAFF tra cứu và lập phiếu xuất; USER chỉ tra cứu danh mục/sản phẩm. Các thao tác xóa dữ liệu quản lý chỉ dành cho ADMIN.

### Schema và demo

MySQL 8.0.46, charset `utf8mb4`, collation `utf8mb4_0900_ai_ci`. Có 12 bảng và hai view, khóa ngoại và index cho lookup/paging. Hibernate chạy `validate`. Script từ [database](database) tách schema, roles/tài khoản và dữ liệu mẫu.

| Dữ liệu | Kết quả đối soát |
|---|---:|
| Kho / danh mục / nhà cung cấp / sản phẩm | 3 / 6 / 6 / 24 |
| Phiếu nhập / phiếu xuất / tài khoản | 24 / 24 / 3 |
| Dòng nhập / dòng xuất | 48 / 48 |
| Nhập / xuất / tồn cuối | 699 / 411 / 288 |
| Dòng tồn vật lý / tổng giá trị tồn | 48 / 167.175.000 VNĐ |
| SKU còn hàng / sắp hết / hết hàng | 18 / 3 / 3 |
| Dòng tồn lệch lịch sử / dòng tồn mồ côi / phiếu lệch tổng tiền | 0 / 0 / 0 |

Đăng nhập bằng `demo.admin`, `demo.warehouse` hoặc `demo.sales`. Dùng [Get-DemoLogins.ps1](scripts/Get-DemoLogins.ps1) trong terminal riêng theo [README](README.md) để lấy mật khẩu local. Mật khẩu ngẫu nhiên được lưu bằng DPAPI theo user Windows và dạng BCrypt trong MySQL. JWT của demo dùng khóa riêng. README có lệnh khởi tạo schema mới, chạy Maven và cấp khóa local.

### Build, kiểm thử và API cho Phase 5

- Maven Wrapper chạy `verify` offline từ bản sao mã Final có output trống. Build và đóng gói JAR thành công, **13 test đạt, 0 lỗi, 0 bỏ qua**. Gồm 7 test mock, 1 test context chỉ đọc và 5 test MySQL nghiệp vụ dùng rollback, bao phủ CRUD quản lý, đổi role, xung đột, phiếu nhiều dòng, thiếu tồn, rollback một dòng lỗi, khóa khi hai giao dịch xuất chạy đồng thời, phân trang/lọc và đối soát dashboard.
- JAR mới khởi động với schema validate và seed tự động tắt. Cả ba tài khoản đăng nhập HTTP 200 với đúng vai trò. HTTP thực tế trả 401 khi thiếu token/đăng nhập sai, 403 khi SALES đọc quản trị tài khoản hoặc phiếu nhập. Đã gọi thật danh sách người dùng, nhà cung cấp, sản phẩm sort theo tồn, phiếu nhập/xuất, tồn theo kho, lịch sử cũ và dashboard. KPI HTTP khớp số liệu SQL, trend có 48 ngày biến động. Hai script inline đạt `node --check`.
- [API.md](API.md) liệt kê URL, method, body, tham số, quyền và cấu trúc response để Phase 5 kết nối `/users`, `/categories`, `/products`, `/suppliers`, `/warehouses`, `/stock-in`, `/stock-out`, `/inventory`, `/transactions` và `/dashboard`.
- Chưa có phiếu đảo, phê duyệt nhiều cấp hoặc lịch sử kiểm kê, ngoài phạm vi demo trực tiếp. Không stage, commit, push, merge hoặc reset Git.


## Phase 5 — Giao diện và bàn giao cuối

Final chạy tại `http://localhost:8081`, nhánh `feature/final`, schema `stockflow_final_demo_db`. Đã xác minh PID 14364 là JAR Phase 5 từ thư mục Final và log Hibernate báo đúng catalog. Chỉ thay tiến trình Final trên 8081.

### Hoàn thiện

- Sidebar thu gọn trên desktop, drawer trên mobile, menu theo role và đăng nhập/đăng ký thật. Phiên JWT lưu theo tab và được xóa khi đăng xuất hoặc API trả 401.
- Dashboard nối KPI, biểu đồ nhập–xuất theo thời gian, phân bố tồn, tồn theo kho, cảnh báo và phiếu gần đây. Chart.js và Lucide serve local. Bộ lọc thời gian chỉ đổi chuỗi xu hướng theo hợp đồng API.
- Danh sách sản phẩm, danh mục, nhà cung cấp, kho và người dùng có thao tác theo quyền, validation và trạng thái tải/lỗi/rỗng. Các endpoint có phân trang được điều khiển từ API. Danh sách kho/danh mục xử lý phân trang trên toàn bộ mảng trả về. Tồn và lịch sử nối trực tiếp API kho và chi tiết phiếu.
- Form phiếu nhiều dòng có tìm SKU, số lượng, giá, tổng tiền, xác nhận và trang chi tiết sau khi ghi. Phiếu xuất đọc tồn đúng từng kho và server vẫn tái kiểm tra trước khi ghi. Browser test phát hiện thiếu import cho toast sau khi ghi phiếu; đã sửa và chạy lại toàn bộ luồng thành công.
- Tệp chính gồm `index.html`, `css/stockflow.css`, sáu module trong `js/`, thư viện/ảnh local trong `static/`. Không sửa Backend Phase 4 trong lượt này. [README](README.md) chứa cách chạy, [API](API.md) mô tả kết nối, [DEMO](DEMO.md) là kịch bản 6 phút. Script [Start-Final.ps1](scripts/Start-Final.ps1) dùng khóa DPAPI và ghim cổng/schema demo.

### Kết quả xác minh

| Hạng mục | Kết quả |
|---|---|
| Maven Wrapper offline `verify` | Build JAR thành công, **13 test đạt**, 0 lỗi, 0 bỏ qua |
| JavaScript và script chạy | Sáu ES module đạt `node --check`, script khởi động đạt kiểm tra cú pháp PowerShell |
| Chrome | Kiểm tra đăng nhập, dashboard và 13 màn hình ở 1366×768 và 390×844; chụp dashboard thêm ở 1920×1080. Kiểm tra console, request local, bộ lọc Chart.js, sidebar/drawer và bố cục bảng mobile. Không có lỗi JS, request ngoài origin hoặc lỗi mạng bất ngờ trong lượt cuối |
| CRUD và RBAC | Tạo danh mục, nhà cung cấp, kho, hai sản phẩm và tài khoản; sửa sản phẩm và vô hiệu hóa tài khoản. Xóa một danh mục fixture qua UI. Đăng ký thật cho tài khoản USER, xác nhận chỉ xem catalog. Đăng nhập cả admin, warehouse và sales, kiểm tra giới hạn menu và truy cập trực tiếp |
| Nghiệp vụ trình duyệt | Phiếu nhập hai dòng tính 900.000 VNĐ; phiếu xuất hai dòng tính 840.000 VNĐ. Từ chối vượt tồn ở UI và HTTP 409. Tồn hai SKU tại kho fixture từ 4/6 xuống 2/3, bốn dòng lịch sử và KPI tồn tăng đúng năm đơn vị trước dọn fixture |
| Xác thực | Kiểm tra sai mật khẩu, logout và UI xóa phiên khi API từ chối token. Token thực sự hết hạn được kiểm tra trong test Backend |
| Dữ liệu sau test | Dọn đúng các bản ghi fixture được đánh dấu. Demo còn 24 sản phẩm, 24 phiếu nhập, 24 phiếu xuất, 48 dòng tồn, **288 đơn vị** và **167.175.000 VNĐ**. Đối soát tồn/lịch sử lệch 0 |

Ảnh QA nằm trong `target/phase5-screenshots`, ngoài Git. Dùng `demo.admin`, `demo.warehouse` hoặc `demo.sales` và lấy mật khẩu trong terminal riêng theo README. Không ghi mật khẩu hoặc JWT vào frontend/tài liệu. Tệp mật khẩu local có sẵn trong workspace được đưa vào ignore và giữ nguyên nội dung. Không stage, commit, push, merge hoặc reset Git. Hai database cũ, project gốc và cổng 8080 không được thao tác.
