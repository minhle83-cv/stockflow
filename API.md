# StockFlow Final API

Base URL `http://localhost:8081/api/v1`. Requests nghiệp vụ gửi `Authorization: Bearer <accessToken>`. Payload JSON dùng `Content-Type: application/json`. Ký hiệu quyền trong bảng: A = ADMIN, W = WAREHOUSE_STAFF, S = SALES_STAFF, U = USER.

Envelope là `{status,message,data,timestamp}`. `data` được bỏ qua khi rỗng. Tạo mới trả `201`, các GET/PUT/DELETE dưới đây trả `200`. Validation theo trường trả `400` với `data` là map trường → thông báo. Các mã còn lại gồm `401` chưa xác thực, `403` thiếu quyền, `404` tài nguyên không có, `409` xung đột (trùng, khóa ngoại, thiếu tồn), `500` lỗi hệ thống.

### Phân trang

Các danh sách ghi `Page<T>` trả `data: {content, number, size, totalElements, totalPages, first, last}`. Các query chung là `page=0`, `size=10` (1–100), `sortBy`, `sortDir=asc|desc`. Danh sách trường sort ghi bên dưới. Ngày lọc dùng `YYYY-MM-DD`, `from` và `to` đều tính ngày đầu/cuối.

## Authentication và người dùng

| Method/path | Quyền | Request body/query | Response data |
|---|---|---|---|
| POST `/auth/login` | Công khai | `username, password` | `accessToken, tokenType, username, roles[]` |
| POST `/auth/register` | Công khai | `username, email, password, fullName?, phone?` | Thông báo đăng ký; quyền USER do server gán |
| GET `/users` | A | `search?, active?, role?` và page; sort `id, username, email, fullName` | Page<User> |
| GET `/users/{id}` | A | ID dương | User |
| POST `/users` | A | `username, email, password, fullName?, phone?, role, active?` | User |
| PUT `/users/{id}` | A | `email, fullName?, phone?, role?, active?` | User |

User gồm `id, username, email, fullName, phone, active, roles[]`. Role hợp lệ cho quản trị là ADMIN, WAREHOUSE_STAFF, SALES_STAFF và USER. PUT đổi vai trò hoặc trạng thái khi trường tương ứng xuất hiện. Tên đăng nhập giữ nguyên. Admin không thể tự vô hiệu hóa hoặc bỏ vai trò admin khỏi tài khoản của mình.

## Danh mục, sản phẩm, nhà cung cấp và kho

| Method/path | Quyền | Request body/query | Response data |
|---|---|---|---|
| GET `/categories` | A,W,S,U | `search?` theo tên | Category[] |
| GET `/categories/{id}` | A,W,S,U | ID | Category |
| POST/PUT `/categories`, `/categories/{id}` | A,W | `name, description?` | Category |
| DELETE `/categories/{id}` | A | ID, trả 409 nếu có sản phẩm | Rỗng |
| GET `/products` | A,W,S,U | `search?, categoryId?, active?` và page; sort `id, sku, name, price/sellingPrice, quantity, active` | Page<Product> |
| GET `/products/{id}` | A,W,S,U | ID | Product |
| POST/PUT `/products`, `/products/{id}` | A,W | `sku, name, categoryId, sellingPrice, description?, unit?, costPrice?, minStockLevel?, active?` | Product |
| DELETE `/products/{id}` | A | ID; trả 409 nếu có lịch sử/tồn, khi đó dùng `active=false` | Rỗng |
| GET `/suppliers` | A,W | `search?, active?` và page; sort `id, name, createdAt, active` | Page<Supplier> |
| GET `/suppliers/{id}` | A,W | ID | Supplier |
| POST/PUT `/suppliers`, `/suppliers/{id}` | A,W | `name, contactName?, email?, phone?, address?, active?` | Supplier |
| DELETE `/suppliers/{id}` | A | ID; trả 409 nếu có phiếu nhập, khi đó dùng `active=false` | Rỗng |
| GET `/warehouses` | A,W,S | — | Warehouse[] |
| GET `/warehouses/{id}` | A,W,S | ID | Warehouse |
| POST/PUT `/warehouses`, `/warehouses/{id}` | A,W | `code, name, location?, description?` | Warehouse |
| DELETE `/warehouses/{id}` | A | ID; FK bảo vệ kho có tồn hoặc lịch sử | Rỗng |

Category gồm `id,name,description`. Supplier và Warehouse có các trường trong body cùng `id`. Product có `id,sku,name,description,categoryId,categoryName,unit,costPrice,sellingPrice,price,minStockLevel,active,quantity`. `price` là alias tương thích của `sellingPrice`; `quantity` chỉ đọc và là tổng tồn các kho. Một client cũ có thể gửi `quantity:0` khi tạo sản phẩm. Khi sửa, bỏ trường này và dùng phiếu nhập hoặc xuất để thay đổi tồn.

## Phiếu nhập, phiếu xuất và kho

| Method/path | Quyền | Request body/query | Response data |
|---|---|---|---|
| POST `/stock-in` | A,W | `warehouseId, supplierId, note?, lines[{productId,quantity,unitPrice}]` | `{receipt: Receipt, lines: Line[]}` |
| POST `/stock-out` | A,W,S | `warehouseId, recipientName?, note?, lines[{productId,quantity}]` | `{receipt: Receipt, lines: Line[]}` |
| GET `/stock-in` | A,W | `warehouseId?, supplierId?, search?, from?, to?` và page | Page<Receipt> |
| GET `/stock-out` | A,W,S | `warehouseId?, search?, from?, to?` và page | Page<Receipt> |
| GET `/stock-in/{id}` | A,W | ID phiếu | `{receipt: Receipt, lines: Line[]}` |
| GET `/stock-out/{id}` | A,W,S | ID phiếu | `{receipt: Receipt, lines: Line[]}` |
| GET `/inventory` | A,W,S | `productId?, warehouseId?, categoryId?, search?, stockStatus?` và page | Page<InventoryRow> |
| GET `/warehouses/{id}/inventory` | A,W,S | ID kho; bộ lọc như inventory | Page<InventoryRow> |
| GET `/inventory/products/{id}` | A,W,S | ID sản phẩm | `{productId,totalQuantity,warehouses: InventoryRow[]}` |
| GET `/dashboard` | A,W,S | `from?, to?, limit=10` (1–100); mặc định 90 ngày | Dashboard |

Receipt gồm `id,code,type,warehouseId,warehouseName,supplierId,supplierName,recipientName,createdBy,note,totalAmount,status,createdAt`. Line gồm `productId,sku,productName,quantity,unitPrice,subtotal`. Mỗi product chỉ xuất hiện một lần trong phiếu. Mỗi phiếu có tối đa 100 dòng và mỗi dòng tối đa 1.000.000 đơn vị. Phiếu xuất chụp giá bán sản phẩm tại thời điểm lập. Phiếu hoàn tất chỉ có API đọc. Sort phiếu là `id,code,createdAt,totalAmount` (mặc định `createdAt desc`).

InventoryRow gồm `productId,sku,productName,categoryId,warehouseId,warehouseName,quantity,minStockLevel,stockStatus`. Sort là `id,sku,name,quantity,warehouseId`; `id` là ID sản phẩm. Trạng thái là OUT_OF_STOCK nếu số lượng bằng 0, LOW_STOCK nếu từ 1 đến ngưỡng, IN_STOCK nếu cao hơn. Lịch sử theo kho/sản phẩm lấy bằng `GET /transactions?productId=&warehouseId=`.

Ví dụ nhập kho nhiều sản phẩm:

```json
{
  "warehouseId": 1,
  "supplierId": 2,
  "note": "Nhập bổ sung thiết bị",
  "lines": [
    {"productId": 1, "quantity": 5, "unitPrice": 125000},
    {"productId": 2, "quantity": 3, "unitPrice": 450000}
  ]
}
```

Tổng phiếu là 1.975.000 VNĐ. Các ID trong ví dụ phải tồn tại trong schema demo.

### Dashboard

- `kpis`: `totalProducts,totalCategories,totalWarehouses,totalSuppliers,totalQuantity,inventoryValue,totalStockIn,totalStockOut,totalReceivedQuantity,totalDispatchedQuantity`. Giá trị tồn = tổng `inventory.quantity × products.costPrice`, theo giá vốn hiện hành. Các KPI là toàn hệ thống.
- `from,to,daily[]`: phạm vi trend và các ngày có biến động. Mỗi hàng gồm `date,receivedQuantity,dispatchedQuantity,stockIn,stockOut`. Phạm vi trend tối đa 366 ngày. Chart có thể điền 0 cho ngày vắng.
- `byWarehouse[]`: `warehouseId,name,quantity,value`. `stockStates`: `inStock,lowStock,outOfStock` tính theo tổng tồn toàn hệ thống của SKU.
- `lowStock[]`, `outOfStock[]`: `productId,sku,name,quantity,minStockLevel`, giới hạn bởi `limit`. `recentReceipts[]`: danh sách Receipt mới nhất trên toàn hệ thống.

### Tương thích API giao dịch cũ

| Method/path | Quyền | Request body/query | Response data |
|---|---|---|---|
| GET `/transactions` | A,W,S | `productId?, warehouseId?, type?` và page; sort `id,createdAt,type,quantity` | Page<Movement> |
| GET `/transactions/product/{productId}` | A,W,S | ID sản phẩm | Tối đa 100 Movement mới nhất |
| GET `/transactions/stats` | A,W,S | — | `totalProducts,totalCategories,totalImportTransactions,totalExportTransactions` |
| POST `/transactions` | A,W,S (S chỉ EXPORT) | `type,productId,quantity,warehouseId,note?,supplierId?,unitPrice?`; phiếu nhập bắt buộc supplier và đơn giá | Movement tương thích có `receiptId,code` |

Movement gồm `id,productId,productName,warehouseId,receiptId,code,type,quantity,note,createdAt`. Lịch sử đọc từ dòng phiếu; ID export âm để không trùng với dòng import. POST tương thích tạo phiếu một dòng qua cùng service. Giao diện dùng API phiếu để lấy chi tiết và tạo nhiều dòng. `/transactions` phục vụ trang lịch sử, không ghi tồn từ giao diện.
