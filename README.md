
## 📌 Phân chia công việc

| Họ và Tên         | Mã Sinh Viên | Công Việc Phụ Trách                                       |
|-------------------|--------------|------------------------------------------------------------|
| Cao Hồng Đức      | B21DCCN234     | Thiết kế và triển khai Backend viết API `auth-service`, `product-service`,  cấu hình API gateway, cấu hình Docker|
| Nguyễn Thảo Linh  | B21DCCN485     | Thiết kế và triển khai Backend viết API `order-service`, `email-service` , cấu hình API gateway, cấu hình Docker|
| Lương Mạnh Hòa    | B21DCCN378     | Viết API `cart-service` , tạo giao diện, tích hợp API|

---

# 📦 Hệ thống Đặt Hàng Trực Tuyến (SOA-based Order System)

## 📋 Mô tả hệ thống

Hệ thống đặt hàng trực tuyến được xây dựng dựa trên kiến trúc hướng dịch vụ (SOA), cho phép khách hàng lựa chọn sản phẩm, đặt hàng và nhận thông báo xác nhận đơn hàng một cách tự động và chính xác. Hệ thống bao gồm nhiều microservice tương tác với nhau để thực hiện toàn bộ quy trình đặt hàng từ đầu đến cuối.

## ⚙️ Các dịch vụ chính

| Tên dịch vụ       | Mô tả                                                                   |
| ----------------- | ----------------------------------------------------------------------- |
| `auth-service`    | Xác thực người dùng và quản lý quyền truy cập.                          |
| `cart-service`    | Quản lý giỏ hàng của khách hàng (thêm, xóa sản phẩm).                   |
| `product-service` | Kiểm tra và cập nhật số lượng sản phẩm tồn kho.                         |
| `order-service`   | Xử lý đơn đặt hàng, lưu thông tin đơn hàng vào cơ sở dữ liệu.           |
| `email-service`   | Gửi email xác nhận đơn hàng cho khách hàng sau khi đặt hàng thành công. |

## 🔄 Quy trình nghiệp vụ

1. Khách hàng chọn sản phẩm và xác nhận đặt hàng.
2. Hệ thống xác thực tài khoản người dùng qua `auth-service`.
3. Nhận thông tin người dùng và sản phẩm từ frontend.
4. Kiểm tra tính hợp lệ yêu cầu đặt hàng.
5. Kiểm tra số lượng sản phẩm hiện có qua `product-service`.
6. Nếu không đủ hàng, dừng quy trình và thông báo.
7. Nếu đủ hàng:
   * Lưu đơn hàng qua `order-service`.
   * Cập nhật số lượng tồn kho qua `product-service`.
   * Xóa sản phẩm khỏi giỏ hàng qua `cart-service`.
   * Gửi email xác nhận qua `email-service`.


---

