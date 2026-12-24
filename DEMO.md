# Kịch bản demo StockFlow — 6 phút

**Chuẩn bị.** Mở `http://localhost:8081`. Lấy thông tin đăng nhập bằng script trong [README](README.md) ở terminal riêng. Đóng terminal trước khi chia sẻ màn hình. Chọn một kho và hai SKU còn hoạt động. Ghi lại tồn ban đầu của hai SKU ở đúng kho đó.

| Thời gian | Thao tác | Điểm cần giải thích |
|---|---|---|
| 0:00–0:45 | Đăng nhập `demo.admin`. Mở Tổng quan, đổi khoảng ngày, trỏ vào cột biểu đồ. | KPI và Chart.js đọc dữ liệu từ API. Giá trị tồn là số lượng nhân giá vốn hiện hành, còn khoảng ngày chỉ đổi dữ liệu biểu đồ. |
| 0:45–1:30 | Mở Sản phẩm, tìm SKU, lọc danh mục, đổi thứ tự và mở chi tiết. | API xử lý bộ lọc và phân trang. Tổng tồn sản phẩm là tổng từ các kho. Form sản phẩm không sửa số lượng. |
| 1:30–3:00 | Tạo phiếu nhập, chọn kho/nhà cung cấp, tìm hai SKU, nhập số lượng và đơn giá rồi xác nhận. Mở chi tiết phiếu. | Backend tính lại tổng tiền, ghi header và dòng hàng. Thay đổi tồn và phiếu diễn ra trong cùng một transaction. |
| 3:00–4:15 | Tạo phiếu xuất tại cùng kho. Thử nhập lượng vượt tồn khả dụng. Sau đó điều chỉnh và ghi phiếu hai dòng. | UI hiển thị tồn của đúng kho. Backend vẫn kiểm tra lại và khóa ghi để tránh xuất âm khi hai người thao tác đồng thời. |
| 4:15–5:00 | Mở Tồn kho, lọc hai SKU/kho, kiểm tra số dư rồi mở lịch sử và chi tiết phiếu. Quay lại Tổng quan. | Tồn cuối = tồn đầu + nhập − xuất. History lấy từ các dòng phiếu; dashboard gọi lại API khi quay về. |
| 5:00–6:00 | Đăng xuất, vào `demo.sales` để thấy có Phiếu xuất nhưng thiếu Phiếu nhập và Người dùng. Nếu còn thời gian, vào `demo.warehouse` để xem cả hai loại phiếu. | Frontend hiển thị theo vai trò, Spring Security vẫn kiểm tra quyền trên từng endpoint. Tài khoản đăng ký chỉ đọc danh mục và sản phẩm. |

Phiếu xác nhận sẽ được lưu bền vững vào database demo. Để tập trước mà không đổi dữ liệu mẫu, chỉ nhập thông tin đến bước xác nhận rồi hủy. Bộ kiểm thử tích hợp kiểm tra nghiệp vụ bằng transaction được rollback.
