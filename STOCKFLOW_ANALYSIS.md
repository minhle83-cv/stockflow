# StockFlow — Báo cáo kiểm tra dự án Phase 1

## 1. Tổng quan và môi trường

Audit ngày 25/12/2026 trên `D:\Java Folder\stockflow-final`, nhánh `feature/final`. Worktree ban đầu đã có thay đổi ở `pom.xml` và `src/main/resources/application.yml`. Kết luận áp dụng cho worktree này. Phạm vi rà soát gồm 51 tệp Java chính, 1 tệp test, tài nguyên ứng dụng, POM, Maven Wrapper và README.

- `application.yml` mặc định dùng `stockflow_final_db` và cổng `8081`, có biến môi trường ghi đè. Đã xác nhận PID 14288 là Java chạy lớp StockFlow từ classpath Final. Mười kết nối MySQL của PID này khớp với các phiên dùng `stockflow_final_db`. MySQL thực tế là 8.0.46.
- `pom.xml` đặt Java release 21. Máy audit dùng Temurin 25.0.5, Maven Wrapper 3.3.4 và Maven 3.10.0. Spring Boot 4.1.2 cung cấp Web MVC, Data JPA, Security, Validation và Test. Dependency tree giải được Spring Framework 7.0.10, Spring Data JPA 4.1.2, Security 7.1.2, Hibernate ORM 7.4.13.Final, Hibernate Validator 9.1.5.Final, Tomcat 11.0.27, Jackson 3.1.7, MySQL Connector/J 9.7.0, Lombok 1.18.48 và JUnit Jupiter 6.0.3. JJWT 0.12.5 dùng các module API, impl và Jackson, kéo thêm Jackson 2.21.7.
- Giao diện HTML, CSS và JavaScript thuần được Spring phục vụ cùng origin. Tailwind qua CDN chưa ghim phiên bản trong URL, Font Awesome 6.5.1, Google Fonts Inter. Chưa có Chart.js, Lucide hoặc frontend build. Dependency Springdoc đã bị bỏ ở worktree, còn rule cho đường dẫn Swagger trong security.
- [README.md](README.md) mô tả Java 17+, bốn bảng, `application.properties`, tên schema và cổng của bản cũ. Cần cập nhật hướng dẫn Final và sửa các cam kết về cascade, tổng tồn và chống trùng SKU ở tầng service theo hành vi thực.

### Kiểm tra thực tế

| Hạng mục | Kết quả và phạm vi |
|---|---|
| `mvnw.cmd -o dependency:tree` | Thành công, xác nhận dependency đã resolve. |
| `mvnw.cmd -o compile` | **Lỗi** trên JDK 25. Compiler báo thiếu constructor của `AuthController`, getter và builder do Lombok sinh. POM chưa khai báo annotation processor. |
| `verify` với `-Dmaven.compiler.proc=full` | Lần offline đầu thiếu dependency Surefire 3.5.6 trong cache. Maven tải dependency dự án từ Central, sau đó đóng gói JAR và chạy 1 test thành công. Lượt xác nhận `verify` offline trên bản sao tạm của mã Final, từ thư mục output trống, đã biên dịch đủ 51 tệp chính, chạy 1 test với 0 lỗi và đóng gói JAR thành công. |
| Bảo vệ DB khi chạy test | Ghim JDBC vào Final, đặt `sessionVariables=transaction_read_only=1`, tắt Hibernate DDL và Spring SQL init qua biến môi trường. Hai vai trò mà initializer tìm đã có sẵn. Test duy nhất là `contextLoads()` với web context mặc định, không mở cổng HTTP. |
| HTTP trên tiến trình 8081 có sẵn | `GET /` 200 và có markup StockFlow. `GET /api/v1/products` 200, `data.content=[]`, `totalElements=0`. Truy vấn với `size=1` và truy vấn từ khóa không khớp đều 200 trên tập rỗng. Chi tiết sản phẩm với ID không tồn tại trả 404. GET danh mục, kho, giao dịch và stats khi không có token đều 403. |
| DB và frontend | Đọc metadata, FK, chỉ mục và số liệu tổng hợp trong giao dịch SQL chỉ đọc. Hai script nội tuyến qua `node --check` thành công, Node 24.22.1. Đánh giá bố cục từ markup/CSS và luồng thao tác từ JS. |

HTTP ở trên kiểm tra tiến trình sẵn có, không khởi động lại hoặc thay thế nó. Chưa chạy giao diện theo phiên đăng nhập trong trình duyệt, chưa đo responsive/độ tương phản bằng ảnh render và chưa xác minh thao tác ghi, các API đọc cần tài khoản hoặc hành vi dưới tải. Dữ liệu sản phẩm rỗng nên HTTP chưa chứng minh lọc và phân trang với dữ liệu nhiều trang. Phase 1 không chạy DDL hay thay đổi dữ liệu, mã chức năng hoặc Git.

## 2. Kiến trúc hệ thống

```mermaid
flowchart LR
  UI["HTML / Tailwind / Vanilla JS"] --> SEC["Spring Security và JWT filter"]
  SEC --> C["REST Controller và DTO"]
  C --> S["Service và ranh giới transaction"]
  S --> R["Spring Data JPA Repository"]
  R --> DB[("MySQL Final")]
  C -.-> E["GlobalExceptionHandler"]
  S -.-> E
```

Monolith phân tầng theo package với 5 controller, 5 service, 6 repository và 13 entity. Tài nguyên tĩnh và API được phát hành cùng ứng dụng. Dependency injection qua constructor, ánh xạ DTO thủ công và `open-in-view: false` phù hợp cho quy mô đồ án. Service thực hiện ánh xạ các quan hệ LAZY trong transaction đọc. Mapping danh sách sản phẩm và giao dịch có khả năng phát sinh N+1 tùy dữ liệu. Đo SQL trước khi tối ưu bằng fetch plan hoặc projection.

Hiện có hai mô hình nghiệp vụ cùng tồn tại. Luồng đang nối API dùng tồn tổng theo sản phẩm và nhật ký một dòng. Mô hình phiếu nhiều dòng, tồn theo kho, nhà cung cấp và tác giả hiện mới ở entity. Chọn một nguồn sự thật cho tồn trước khi bổ sung tính năng giao diện.

## 3. Đánh giá backend

### Xác thực và phân quyền

- Đăng ký công khai kiểm tra trùng username/email, băm BCrypt. Đăng nhập qua `DaoAuthenticationProvider`, trả access token, username và roles. Filter đọc Bearer token, kiểm tra chữ ký/hạn và nạp người dùng lại từ DB. Cấu hình stateless, CSRF tắt, logout hiện là xóa token phía client. [AuthService](src/main/java/com/example/stockflow/service/AuthService.java) · [SecurityConfig](src/main/java/com/example/stockflow/security/SecurityConfig.java)
- Web và auth mở công khai. Hai GET sản phẩm công khai theo rule. Các API nghiệp vụ còn lại yêu cầu xác thực nhưng chưa áp vai trò hoặc quyền theo thao tác, kể cả ghi và xóa. Method security được bật nhưng không thấy annotation phân quyền hoạt động ở controller. `isActive` của user chưa được ánh xạ thành trạng thái disabled trong Spring Security. [CustomUserDetailsService](src/main/java/com/example/stockflow/security/CustomUserDetailsService.java)
- Đăng ký lấy `USER`, initializer tìm `ROLE_USER` và `ROLE_ADMIN`, mapper luôn thêm tiền tố `ROLE_`. Một vai trò đã có tiền tố sẽ bị nhân đôi khi ánh xạ. DB Final có `ADMIN`, `USER`, `ROLE_ADMIN`, `ROLE_USER`, `SALES_STAFF`, `WAREHOUSE_STAFF`. Cần thống nhất lưu tên vai trò và migration gán vai trò sau khi duyệt. Đăng ký cũng chưa gom lưu role dự phòng và lưu user trong một transaction. [DataInitializer](src/main/java/com/example/stockflow/security/DataInitializer.java) · [AuthService](src/main/java/com/example/stockflow/service/AuthService.java)
- YAML khai báo `jwt.secret` và `jwt.expiration`, provider đọc `app.jwt-secret` và `app.jwt-expiration-milliseconds`. Provider có secret mặc định trong mã, YAML cũng có thông tin nhạy cảm dự phòng. Nên có một bộ property, bắt buộc cung cấp secret ở runtime và có entry point JSON 401 cùng handler JSON 403. Client hiện chỉ đăng xuất tự động ở 401 trong khi các probe thiếu token trả 403. Cần kiểm thử riêng token hết hạn và ứng xử khi user biến mất giữa lúc xác thực. [JwtTokenProvider](src/main/java/com/example/stockflow/security/JwtTokenProvider.java) · [JwtAuthenticationFilter](src/main/java/com/example/stockflow/security/JwtAuthenticationFilter.java) · [application.yml](src/main/resources/application.yml)

### Validation, lỗi và transaction

- Controller nhận DTO với `@Valid`. Product yêu cầu tên, SKU, giá dương, tồn không âm, danh mục có giá trị. Giao dịch yêu cầu productId, loại và số lượng dương. Đăng ký kiểm email và mật khẩu tối thiểu 6 ký tự. Category yêu cầu tên, Warehouse yêu cầu mã và tên. Còn thiếu đồng bộ giới hạn độ dài và số chữ số với DB, ID dương, giới hạn page size và danh sách trường sort hợp lệ. Frontend cho giá 0 còn API yêu cầu lớn hơn 0. [DTO](src/main/java/com/example/stockflow/dto)
- `GlobalExceptionHandler` gom mọi `RuntimeException` thành 400 và trả trực tiếp thông điệp lỗi. Lỗi hạ tầng có thể bị gắn nhãn lỗi input. Danh mục/kho không tồn tại đi qua runtime 400 theo mã, sản phẩm không tồn tại dùng 404. Lỗi @Valid trả HTTP 400 nhưng body `status=200`. POST giao dịch trả HTTP 201 nhưng body cũng 200. Nên chuẩn hóa lỗi field, mã HTTP và mã lỗi riêng, bao gồm 409 cho xung đột khóa duy nhất hoặc tham chiếu. [GlobalExceptionHandler](src/main/java/com/example/stockflow/exception/GlobalExceptionHandler.java) · [ApiResponse](src/main/java/com/example/stockflow/dto/ApiResponse.java)
- Ghi sản phẩm, kho và giao dịch có transaction ở service. Giao dịch đổi `Product.quantity` trên entity được quản lý rồi lưu bản ghi biến động trong cùng transaction. So sánh tồn trước khi xuất có trong mã. Thiếu lock hoặc version nên hai lượt ghi đồng thời có thể đọc cùng số tồn và ghi đè kết quả. Tính nguyên tử không thay thế kiểm soát cạnh tranh. Cộng `Integer` chưa chặn tràn. Sửa sản phẩm trực tiếp được phép đổi tồn mà không tạo lịch sử. Category chỉ dựa vào transaction của từng lần gọi repository. [InventoryTransactionService](src/main/java/com/example/stockflow/service/InventoryTransactionService.java) · [ProductService](src/main/java/com/example/stockflow/service/ProductService.java) · [CategoryService](src/main/java/com/example/stockflow/service/CategoryService.java)
- `ProductDTO`, `ErrorResponse`, `ProductService.getAllProducts()` và các helper thừa cần rà lại trước khi dọn. Hiện product dùng `Map`, các module khác dùng `ApiResponse` với cách dựng khác nhau. Nên chốt một hợp đồng DTO phân trang thay cho trả thẳng `Page` để frontend dùng ổn định. [ProductController](src/main/java/com/example/stockflow/controller/ProductController.java)

## 4. Database và nghiệp vụ

15 bảng vật lý đều InnoDB, gồm 13 bảng entity, bảng nối `user_roles` và `users_backup` không có entity. Các kết quả từ `information_schema` chỉ áp dụng cho Final tại thời điểm audit.

| Bảng / quan hệ | Ánh xạ và hành vi thực tế |
|---|---|
| `users`, `roles`, `user_roles` | N–N, username/email và tên role unique. Có trạng thái tài khoản nhưng luồng auth chưa sử dụng. |
| `categories` → `products` | Một danh mục có nhiều sản phẩm. FK thực tế cho phép NULL và `ON DELETE SET NULL`. API tạo/sửa sản phẩm yêu cầu danh mục. Xóa danh mục đang dùng vì vậy để sản phẩm mất phân loại theo schema. Tạo có check tên trùng, update dựa vào unique DB. |
| `products` → `suppliers` | DB có FK `supplier_id` với `SET NULL`. `Product` không ánh xạ FK, đơn vị, giá vốn, giá bán, ngưỡng tồn, trạng thái và timestamp có sẵn trong DB. API dùng `price` DECIMAL(10,2), `quantity` và unique SKU. Service chưa có kiểm tra trùng SKU độc lập. |
| `warehouses` | CRUD API hoạt động ở mức mã. Service check trùng lúc tạo và bỏ qua code lúc sửa dù DTO vẫn buộc gửi. Entity khai báo unique code nhưng DB chỉ có index PK và có 1 nhóm mã trùng. DB có cả `address` và `location`, JPA dùng `location`. |
| `inventory` | Tồn theo cặp sản phẩm–kho, có FK RESTRICT và CHECK số lượng. DB có hai unique index cùng bộ cột. Không có Repository/Service/API dùng bảng này. |
| `inventory_transactions`, `transactions` | Luồng hiện hành dùng bảng thứ nhất; entity và API chỉ biết product, loại IMPORT/EXPORT, lượng, lý do, thời điểm. DB có `warehouse_id` nullable và FK mà entity chưa nối. Bảng thứ hai có entity riêng nhưng không được luồng API gọi. |
| `stock_in`, `stock_out` và 2 bảng chi tiết | Header nối warehouse, created_by và supplier tùy chọn với phiếu nhập. Detail nối product, có lượng, đơn giá và subtotal. Cascade/orphan removal chỉ nằm ở mapping header–detail, FK vật lý là RESTRICT. `subtotal` chỉ đọc trong JPA nhưng cột DB nullable và không có dấu hiệu generated trong metadata. Chưa có service tính tổng, chốt phiếu hoặc cập nhật tồn. |
| `suppliers`, `users_backup` | Nhà cung cấp chỉ có entity, chưa có Repository/Service/API. `users_backup` chỉ được nhận diện qua metadata. |

### Phát hiện cần xử lý trước khi chuyển nguồn tồn

- Final có **0 sản phẩm, 0 danh mục, 3 kho, 2 nhà cung cấp**. Hai bảng nhật ký đơn giản đều 0 dòng, trong khi có **2 phiếu nhập và 2 phiếu xuất** ở các bảng phiếu.
- Có **4 dòng inventory, tổng 62 đơn vị, cả 4 không tìm được sản phẩm qua LEFT JOIN**. FK vẫn tồn tại và phiên audit có `foreign_key_checks=1`. Các quan sát này chưa xác định được nguyên nhân lịch sử. Cần đối soát trước khi dùng tồn theo kho cho API và dashboard. Ưu tiên lập bảng đối chiếu ID và hồ sơ phiếu, chưa tự động xóa hay gán lại hàng.
- `products.quantity` và hai bảng nhật ký không có CHECK không âm/dương tương ứng với luồng hiện hành. Các CHECK của `products` bảo vệ giá vốn, giá bán và ngưỡng tồn. FK sản phẩm từ tồn và các bảng lịch sử có thể chặn xóa sản phẩm đã dùng. Nên lưu trạng thái ngừng hoạt động để giữ lịch sử.
- Build mới phát cảnh báo Lombok bỏ qua giá trị khởi tạo khi dùng builder ở `Inventory.quantity`, `StockIn/StockOut.totalAmount`, `status` và `User.roles`. Cần đặt giá trị tường minh ở luồng tạo hoặc khai báo default khi triển khai các module.
- Tách lần migration có kiểm soát khỏi khởi động thông thường. `ddl-auto: update` có thể đổi cấu trúc khi chạy, `DataInitializer` có thể thêm role khi thiếu. Schema đang dùng có dấu hiệu drift rõ ràng; chỉ có `contextLoads` chưa thể xác nhận tính tương thích của thao tác ghi.

Tệp đối chiếu chính: [entity](src/main/java/com/example/stockflow/entity), [repository](src/main/java/com/example/stockflow/repository), [WarehouseService](src/main/java/com/example/stockflow/service/WarehouseService.java), [InventoryTransactionService](src/main/java/com/example/stockflow/service/InventoryTransactionService.java).

## 5. Danh sách API hiện có

Có **21 mapping REST** theo mã nguồn, dùng tiền tố `/api/v1`. Quyền sau đây dựa vào security config. Các kết quả HTTP thực tế nằm ở phần 1.

| Method | Path | Chức năng / tham số | Quyền |
|---|---|---|---|
| POST | `/auth/register` | username, email, password, fullName, phone | Công khai |
| POST | `/auth/login` | username, password, trả accessToken và roles | Công khai |
| GET | `/categories` | Danh sách đầy đủ | Đăng nhập |
| GET | `/categories/{id}` | Chi tiết danh mục | Đăng nhập |
| POST | `/categories` | Tạo danh mục | Đăng nhập |
| PUT | `/categories/{id}` | Cập nhật danh mục | Đăng nhập |
| DELETE | `/categories/{id}` | Xóa danh mục | Đăng nhập |
| GET | `/products` | search tên/SKU, categoryId, page=0, size=10, sortBy=id, sortDir=asc | Công khai |
| GET | `/products/{id}` | Chi tiết sản phẩm | Công khai |
| POST | `/products` | Tạo sản phẩm và nhập số lượng ban đầu trực tiếp | Đăng nhập |
| PUT | `/products/{id}` | Sửa sản phẩm, có thể thay số lượng | Đăng nhập |
| DELETE | `/products/{id}` | Xóa sản phẩm | Đăng nhập |
| GET | `/warehouses` | Danh sách đầy đủ | Đăng nhập |
| GET | `/warehouses/{id}` | Chi tiết kho | Đăng nhập |
| POST | `/warehouses` | Tạo kho | Đăng nhập |
| PUT | `/warehouses/{id}` | Sửa tên, vị trí, mô tả | Đăng nhập |
| DELETE | `/warehouses/{id}` | Xóa kho | Đăng nhập |
| GET | `/transactions` | productId, type, page=0, size=10, sortBy=createdAt, sortDir=DESC | Đăng nhập |
| GET | `/transactions/product/{productId}` | Lịch sử sản phẩm, chưa phân trang/sort rõ | Đăng nhập |
| GET | `/transactions/stats` | Số sản phẩm, danh mục, giao dịch nhập và xuất | Đăng nhập |
| POST | `/transactions` | productId, type, quantity, note | Đăng nhập |

Nguồn: [controller](src/main/java/com/example/stockflow/controller). Ngoài API, `GET /` và `GET /index.html` là giao diện tĩnh theo cấu hình và tài nguyên.

## 6. Frontend và UI/UX hiện tại

[index.html](src/main/resources/static/index.html) có 1.073 dòng, gồm HTML, theme CSS, JS và wrapper Fetch. Luồng là auth → app shell với sidebar, header, đồng hồ và bốn view đổi bằng DOM. Sidebar mobile có overlay. Form có trạng thái gửi, các danh sách có empty state, toast dùng chung và escape các chuỗi khi render qua HTML. Màu nền tối, gradient tím/lam, glass effect và nhiều điểm nhấn cạnh tranh với bảng dữ liệu, khác hướng nền sáng Enterprise SaaS. Cần kiểm thử bàn phím, focus visible, trạng thái `aria-expanded` của menu, thông báo screen reader và giảm chuyển động. Hiện chưa có modal/pagination component dùng chung.

Dữ liệu các bảng lấy API, không thấy mảng record mock. Có giá trị mặc định và quy tắc hiển thị phía client như nhãn hết hàng ở 0, sắp hết dưới 10, tối đa sáu biến động gần nhất, tên fallback `User`. Tổng KPI sản phẩm là độ dài trang đầu, vì vậy có thể dừng ở 10 dù API còn nhiều bản ghi. Số 0 khởi tạo và trạng thái trống khi lỗi có thể bị đọc như dữ liệu thực. Chart, chuỗi số liệu theo thời gian và ngưỡng theo SKU chưa tồn tại trong UI.

## 7. Ma trận giao diện ↔ API và trạng thái

| Chức năng | Kết nối hiện tại | Trạng thái và bằng chứng |
|---|---|---|
| Đăng nhập, đăng ký, đăng xuất | POST auth/login và auth/register; logout cục bộ | Có handler và hợp đồng request trùng DTO. Client trích accessToken nhưng đọc profile dạng `user`, trong khi backend trả `username/roles` trực tiếp bên trong `data`. Header lấy username nhập làm fallback; vai trò chưa dùng. Chưa thử luồng đăng nhập/ghi. |
| Dashboard, làm mới, giao dịch gần đây | GET products, categories, transactions | Thiếu liên kết `/transactions/stats`. KPI sản phẩm đếm trang đầu, KPI giao dịch dùng `totalElements`, lịch sử gần đây cắt 6. Refresh báo thành công cả khi loader nuốt lỗi. |
| Danh mục: tạo, liệt kê, xóa | GET/POST categories và DELETE categories/{id} | Có handler cho thêm, tải lại, sao chép ID, xác nhận xóa native. Thiếu sửa và chi tiết dù API có. Nút tải lại có thể báo thành công khi GET lỗi. |
| Sản phẩm: danh sách và tìm kiếm | GET products | HTTP công khai 200 đã xác minh trên dữ liệu rỗng. JS đọc đúng `data.content` nhưng lọc tên/SKU/ID trong trang đầu, không dùng search/categoryId, sort hay điều khiển phân trang. |
| Sản phẩm: tạo, xem, cập nhật, xóa | POST products | Form tạo có kết nối, thiếu trường mô tả. Chưa nối GET chi tiết/PUT/DELETE. Nút “Giao dịch” chỉ chuyển view, điền ID và focus số lượng. |
| Nhập/xuất đơn dòng | POST transactions | Form gửi productId, type, quantity, note. Datalist chỉ dùng trang đầu; vẫn có thể nhập ID tay. Thiếu kho, nhiều dòng, đơn giá và bên giao/nhận. Chưa thử ghi. |
| Lịch sử biến động | GET transactions | Chỉ trang đầu; chưa nối bộ lọc type/productId, phân trang và lịch sử theo sản phẩm. Lỗi tải biến thành “Chưa có giao dịch nào”. |
| Kho | API CRUD warehouses | Backend có mapping, GET không token trả 403. Chưa có view, nav hoặc JS gọi API. |
| Nhà cung cấp, phiếu nhập/xuất, tồn theo kho | Chưa có API tương ứng | Có entity và bảng; thiếu use case backend và giao diện. |
| Role, người dùng, vô hiệu tài khoản | Roles trong auth response | Chưa áp phân quyền nghiệp vụ, chưa có API hoặc view quản lý người dùng. |

Các nút chính đang hiển thị có handler hoặc hành vi submit. Khoảng trống chủ yếu là thao tác chưa có nút/màn hình và các nút gửi thành công giả khi tải lỗi, thay vì nút trang trí không nối sự kiện.

## 8. Vấn đề cần khắc phục theo thứ tự

| Mức | Vấn đề | Điểm sửa chính |
|---|---|---|
| P0 | Build sạch thiếu Lombok annotation processing; hướng dẫn chạy Final lỗi thời | [pom.xml](pom.xml), [README.md](README.md), [test context](src/test/java/com/example/stockflow/StockflowApplicationTests.java) |
| P0 | Dữ liệu tồn mồ côi, kho trùng mã, tồn theo SKU và tồn theo kho phân kỳ | [Inventory](src/main/java/com/example/stockflow/entity/Inventory.java), [Warehouse](src/main/java/com/example/stockflow/entity/Warehouse.java), [Product](src/main/java/com/example/stockflow/entity/Product.java), [application.yml](src/main/resources/application.yml) |
| P0 | Hai giao dịch đồng thời có thể ghi đè tồn, sửa sản phẩm bỏ qua lịch sử | [InventoryTransactionService](src/main/java/com/example/stockflow/service/InventoryTransactionService.java), [ProductService](src/main/java/com/example/stockflow/service/ProductService.java) |
| P0 | Chưa khóa thao tác theo vai trò, khóa JWT dùng sai namespace, tài khoản inactive vẫn được nạp | [security](src/main/java/com/example/stockflow/security), [AuthService](src/main/java/com/example/stockflow/service/AuthService.java), [application.yml](src/main/resources/application.yml) |
| P1 | HTTP/body lệch mã, lỗi hệ thống bị lộ hoặc báo sai, giới hạn DTO/page còn thiếu | [GlobalExceptionHandler](src/main/java/com/example/stockflow/exception/GlobalExceptionHandler.java), [dto](src/main/java/com/example/stockflow/dto), [controller](src/main/java/com/example/stockflow/controller) |
| P1 | Thiếu API use case tồn kho, nhà cung cấp và phiếu nhiều dòng, dashboard chưa có dữ liệu chuẩn cho biểu đồ | [entity](src/main/java/com/example/stockflow/entity), [repository](src/main/java/com/example/stockflow/repository), [service](src/main/java/com/example/stockflow/service) |
| P1 | Giao diện dùng một trang dữ liệu, thiếu thao tác quản trị và phản hồi lỗi chính xác | [index.html](src/main/resources/static/index.html) |

## 9. Thiết kế lại theo màn hình

Dùng sidebar Navy `#10213E`, Royal Blue `#2457E6` cho hành động chính, nền Light Gray `#F4F6FA`, bề mặt trắng, Inter đang có. Dùng cùng scale spacing, viền nhẹ, một bộ icon và trạng thái bằng cả chữ lẫn màu. Desktop dùng sidebar cố định, mobile dùng drawer có quản lý focus. Bảng có header rõ, cột số căn phải, nút thao tác với nhãn truy cập, scrollbar cục bộ khi cần. Dùng modal cho form ngắn và trang riêng cho phiếu nhiều dòng. Mỗi view có trạng thái loading, empty, error, retry và trạng thái nút lưu nhất quán.

| Màn hình | Đề xuất giao diện và dữ liệu |
|---|---|
| Đăng nhập / đăng ký | Form sáng, khối nhận diện StockFlow gọn, show/hide mật khẩu, lỗi từng trường, focus hợp lý. Dùng đúng username và roles trả từ API. |
| Tổng quan | KPI có định nghĩa rõ theo kho/khoảng ngày, biểu đồ nhập/xuất theo ngày với Chart.js nếu API aggregate đã có, bảng tồn thấp và lịch sử gần đây. Hiển thị lỗi tải riêng và đơn vị số liệu rõ ràng. |
| Danh mục | Bảng tìm kiếm, số SKU liên kết từ backend, tạo/sửa bằng modal, chặn thao tác xóa theo chính sách nếu đang dùng và phản hồi lý do. |
| Sản phẩm | Toolbar tìm SKU/tên, bộ lọc danh mục/trạng thái, phân trang và sắp xếp do API xử lý. Chi tiết có tồn từng kho và lịch sử. Form sửa thông tin master không nhập đè tồn. |
| Kho | Danh sách mã, tên, vị trí và trạng thái; chi tiết dẫn tới tồn của kho; thêm/sửa và báo trùng mã hoặc kho còn tham chiếu. |
| Nhà cung cấp | Bảng liên hệ, tìm kiếm, thông tin email/điện thoại và liên kết tới các phiếu nhập nếu có API. |
| Nhập và xuất | Hai danh sách cùng mẫu lọc theo kho, loại và ngày. Form phiếu chọn kho, nhà cung cấp với nhập hoặc người nhận với xuất, thêm nhiều SKU, hiển thị tồn khả dụng theo kho. Chi tiết hiển thị mã, người lập, thời điểm và tổng số dòng. |
| Tồn kho | Bảng SKU × kho, lọc kho và trạng thái tồn, hiển thị ngưỡng rõ nếu có dữ liệu, chuyển tới lịch sử liên quan. |
| Quản trị tài khoản | Nếu đưa vào scope UI, bảng admin tối giản cho trạng thái và vai trò, đồng bộ quyền thật từ API. |

Bộ component có thể giữ HTML/Tailwind/Vanilla JS rồi tách `api`, view và CSS theo chức năng. Có thể chọn Lucide khi dựng bộ icon mới. KPI, chart và các chức năng thao tác đều phụ thuộc hợp đồng API thực ở các bước tương ứng.

## 10. Roadmap tuần tự

| Bước | Ưu tiên / độ khó | Tiêu chí hoàn thành | Kiểm thử |
|---|---|---|---|
| 1. Chuẩn hóa baseline Final | Bắt buộc · Thấp | Build từ output rỗng qua Wrapper trên JDK đã chọn; khai báo processor rõ, ghi README Final, cấu hình URL/cổng và chế độ audit/test an toàn | Build/test ở thư mục output mới, context test trên Final chỉ đọc, smoke GET 8081, kiểm tra secret được cấp qua môi trường |
| 2. Chuẩn hóa hợp đồng API và access control | Bắt buộc · Trung bình | DTO/page response ổn định, lỗi field/mã HTTP nhất quán, luật ADMIN/nhân viên rõ, inactive không đăng nhập và token hết hạn trả 401 | Test GET/POST theo ma trận anonymous/user/admin, negative DTO, 404, 409, 401 và 403, test map role |
| 3. Đối soát và chốt mô hình dữ liệu | Bắt buộc · Trung bình | Báo cáo từng FK mồ côi và mã kho trùng được duyệt; chọn `Inventory(product, warehouse)` làm nguồn duy nhất của tồn; duyệt phương án giữ hoặc chuyển lịch sử và số dư cũ trước migration | SQL chỉ đọc trước migration, so tổng theo SKU/kho trên dữ liệu được duyệt, verify unique và FK sau migration, xác nhận không còn orphan trước cutover |
| 4. Hoàn tất nghiệp vụ cốt lõi | Bắt buộc · Cao | CRUD danh mục/sản phẩm/kho/nhà cung cấp; phiếu nhập/xuất cập nhật tồn theo kho trong một transaction; số lượng không âm; giữ lịch sử, có người thực hiện; khóa cạnh tranh trên bản ghi tồn | Tạo phiếu nhiều dòng, xuất đủ/thiếu, lỗi một dòng rollback toàn phiếu, hai phiên xuất cùng SKU, thử tạo dòng tồn đồng thời và đối chiếu số dư |
| 5. Hoàn thiện luồng UI và demo | Bắt buộc · Trung bình | Sidebar và view theo mục 9; thao tác nối API thật; danh sách dùng phân trang/lọc server, có trạng thái dữ liệu và lỗi rõ | Demo đăng nhập → tra SKU/kho → nhập → xuất → xem tồn/lịch sử; kiểm tra desktop/mobile, bàn phím, dữ liệu nhiều trang, API lỗi |
| 6. Báo cáo và hoàn thiện trình bày | Nên có · Thấp–trung bình | KPI từ API aggregate, cảnh báo tồn thấp, biểu đồ thời gian; tài liệu API hoặc bộ request demo, sơ đồ dữ liệu và README | So KPI/biểu đồ với truy vấn nguồn trên cùng bộ lọc, thử ngày/kho không có dữ liệu, kiểm tra demo theo README |
| 7. Mở rộng sau demo | Tùy chọn · Trung bình–cao | Chọn một mục khi còn thời gian, chẳng hạn CSV, chuyển kho hoặc kiểm kê | Test riêng luồng đã chọn; regression nhập/xuất và số dư |

Các kiểm thử thao tác ghi ở bước sau cần fixture đã duyệt và môi trường kiểm thử có thể cô lập/hoàn tác. Chúng chưa được chạy trong Phase 1.

## 11. Kết luận cho Đồ án 1

Phạm vi vừa sức là monolith có hai vai trò, quản lý danh mục/sản phẩm/kho/nhà cung cấp, một nguồn tồn theo kho, hai quy trình lập phiếu trực tiếp và dashboard đọc từ API thật. Phần nổi bật cho CV Backend là transaction toàn phiếu, kiểm soát xuất đồng thời, rollback, phân quyền, validation và bằng chứng kiểm thử. Một chuỗi demo xuyên suốt từ lập phiếu nhập đến xuất và đối chiếu số dư đủ để giải thích thiết kế trong buổi bảo vệ.

Giữ workflow ở mức phiếu hoàn thành, ưu tiên kiểm soát dữ liệu và test trước đồ thị nâng cao. Có thể để phê duyệt nhiều cấp, FIFO theo lô, barcode, dự báo và chuyển kho ngoài phạm vi demo đầu tiên. Các quyết định cần duyệt trước Phase 2 là cách xử lý dữ liệu Final hiện hữu, nguồn tồn chính thức và ma trận quyền.
