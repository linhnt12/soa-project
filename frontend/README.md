
# 🛒 Giao Diện Người Dùng – Hệ Thống Đặt Hàng Trực Tuyến

Đây là phần giao diện người dùng (**Frontend**) của hệ thống đặt hàng trực tuyến, được xây dựng bằng **ReactJS**, sử dụng **Tailwind CSS** để thiết kế giao diện hiện đại, và **React Router** để điều hướng giữa các trang.

## 🚀 Công nghệ sử dụng

| Công nghệ      | Mô tả                                                                 |
|----------------|----------------------------------------------------------------------|
| ReactJS        | Thư viện xây dựng giao diện người dùng.                             |
| Vite           | Công cụ build nhanh, tối ưu cho React.                              |
| Tailwind CSS   | Framework CSS tiện lợi, thiết kế giao diện nhanh chóng.             |
| React Router   | Quản lý điều hướng, định tuyến giữa các trang trong ứng dụng.       |
| Axios          | Gửi yêu cầu HTTP đến các API backend (các dịch vụ microservice).    |


## 🔗 Các tính năng chính

- 🧾 Hiển thị danh sách sản phẩm
- 🛒 Quản lý giỏ hàng (thêm, xóa sản phẩm)
- 🔐 Đăng nhập người dùng
- 📦 Đặt hàng và xem thông tin đơn hàng
- ✅ Nhận xác nhận đặt hàng sau khi hoàn tất

## 🧪 Tích hợp backend

Frontend kết nối với các dịch vụ backend thông qua các API như:

* `auth-service` – xác thực người dùng
* `cart-service` – quản lý giỏ hàng
* `product-service` – lấy thông tin sản phẩm
* `order-service` – đặt hàng
* `email-service` – nhận phản hồi xác nhận


---
