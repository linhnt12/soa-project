# Hệ thống Microservices - Phân tích và Thiết kế hệ thống

Tài liệu này trình bày quá trình phân tích logic nghiệp vụ và thiết kế hướng dịch vụ cho quy trình **Đặt hàng** trong hệ thống thương mại điện tử dựa trên kiến trúc hướng dịch vụ (Service-Oriented Architecture - SOA).

## Tham khảo
- *Service-Oriented Architecture: Analysis and Design for Services and Microservices - 2nd Edition*
- *Microservices Patterns: With examples in Java*
- Bài tập - Phát triển phần mềm hướng dịch vụ - Hungdn - 2024

## 1. Mô tả vấn đề
Hệ thống giải quyết quy trình **Đặt hàng** trong một hệ thống thương mại điện tử, cho phép khách hàng chọn sản phẩm, đặt hàng, kiểm tra kho, cập nhật kho, xóa giỏ hàng và nhận email thông báo đặt hàng thành công. Quy trình đảm bảo tính chính xác, tự động hóa, và khả năng mở rộng để xử lý số lượng lớn đơn hàng.

### Yêu cầu nghiệp vụ
- **Xác thực người dùng**: Khách hàng phải đăng nhập để đặt hàng, sử dụng token JWT.
- **Kiểm tra kho**: Xác minh số lượng sản phẩm trước khi thêm vào giỏ hàng hoặc đặt hàng.
- **Xử lý đơn hàng**: Lưu đơn hàng, cập nhật kho, xóa giỏ hàng, và gửi email xác nhận với nội dung:
  ```
  Order Confirmation
  Your order with ID <orderId> has been placed successfully.
  ```
- **Xử lý lỗi**: Dừng quy trình nếu không đủ kho, thông báo lỗi rõ ràng.
- **Hiệu suất và độ tin cậy**: Áp dụng retry mechanism (3 lần, mỗi 5 giây) cho các request tới dịch vụ khác để xử lý lỗi tạm thời.

## 2. Phân tích Hướng dịch vụ
Phân tích quy trình đặt hàng để xác định các chức năng chính và các microservices.

### Các bước nghiệp vụ
1. **Bắt đầu nhận đơn đặt hàng**: Khách hàng chọn sản phẩm từ giỏ hàng và xác nhận đặt hàng.
2. **Kiểm tra người dùng**: Xác minh token JWT để đảm bảo khách hàng đã đăng nhập và có quyền đặt hàng.
3. **Nhận thông tin khách hàng**: Lấy thông tin cá nhân (tên, địa chỉ, email, điện thoại) từ token.
4. **Nhận thông tin sản phẩm**: Lấy danh sách sản phẩm từ giỏ hàng (tên, số lượng, giá).
5. **Kiểm tra yêu cầu từ khách hàng**: Đảm bảo giỏ hàng không rỗng và số lượng sản phẩm hợp lệ.
6. **Xác minh số lượng sản phẩm trong kho**: Kiểm tra kho để đảm bảo đủ số lượng cho tất cả sản phẩm.
7. **Dừng quy trình nếu không đủ kho**: Nếu không đủ kho, thông báo lỗi và dừng quy trình.
8. **Lưu bản ghi đơn hàng**: Lưu thông tin đơn hàng (khách hàng, sản phẩm, trạng thái) vào cơ sở dữ liệu.
9. **Cập nhật số lượng sản phẩm trong kho**: Giảm số lượng kho theo số lượng đặt hàng.
10. **Xóa sản phẩm khỏi giỏ hàng**: Xóa giỏ hàng của khách hàng sau khi đặt hàng thành công.
11. **Gửi email xác nhận**: Gửi email tới khách hàng với nội dung xác nhận đơn hàng.

### Các thực thể liên quan
**1. User**

| Trường       | Kiểu dữ liệu | Mô tả               |
|--------------|--------------|---------------------|
| id           | Number       | Định danh người dùng |
| username     | String       | Tên đăng nhập       |
| email        | String       | Địa chỉ email       |
| password     | String       | Mật khẩu            |
| phone        | String       | Số điện thoại       |
| address      | String       | Địa chỉ             |

**2. Cart**

| Trường       | Kiểu dữ liệu | Mô tả                         |
|--------------|--------------|-------------------------------|
| userId       | Number       | ID của người dùng             |
| items        | Array        | Danh sách sản phẩm trong giỏ  |

**Chi tiết items trong Cart**

| Trường       | Kiểu dữ liệu | Mô tả                     |
|--------------|--------------|---------------------------|
| productId    | Number       | ID sản phẩm               |
| productName  | String       | Tên sản phẩm              |
| quantity     | Number       | Số lượng                  |
| price        | Number       | Giá mỗi sản phẩm          |
| imageUrl     | String       | URL ảnh sản phẩm          |


**3. Product**

| Trường       | Kiểu dữ liệu | Mô tả                |
|--------------|--------------|----------------------|
| id           | Number       | ID sản phẩm          |
| name         | String       | Tên sản phẩm         |
| price        | Number       | Giá bán              |
| stock        | Number       | Số lượng tồn kho     |
| imageUrl     | String       | URL ảnh sản phẩm     |


**4. Order**

| Trường           | Kiểu dữ liệu | Mô tả                          |
|------------------|--------------|--------------------------------|
| id               | Number       | ID đơn hàng                    |
| userId           | Number       | ID người đặt hàng              |
| customerName     | String       | Tên khách hàng                 |
| customerEmail    | String       | Email khách hàng               |
| customerPhone    | String       | Số điện thoại khách hàng       |
| customerAddress  | String       | Địa chỉ giao hàng              |
| orderDate        | Date         | Ngày đặt hàng                  |
| status           | String       | Trạng thái đơn hàng            |
| items            | Array        | Danh sách sản phẩm đã đặt hàng |

**Chi tiết items trong Order**

| Trường       | Kiểu dữ liệu | Mô tả                  |
|--------------|--------------|------------------------|
| productId    | Number       | ID sản phẩm            |
| productName  | String       | Tên sản phẩm           |
| quantity     | Number       | Số lượng               |
| price        | Number       | Giá mỗi sản phẩm       |
| imageUrl     | String       | URL ảnh sản phẩm       |      

**5. Email**

| Trường   | Kiểu dữ liệu | Mô tả                    |
|----------|--------------|--------------------------|
| to       | String       | Địa chỉ email người nhận |
| subject  | String       | Tiêu đề email            |
| content  | String       | Nội dung email           |

### Thách thức và yêu cầu
- **Tính mở rộng**: Hệ thống phải xử lý hàng nghìn đơn hàng đồng thời.
- **Tính độc lập**: Mỗi dịch vụ hoạt động độc lập, giảm thiểu phụ thuộc.
- **Xử lý lỗi**: Retry mechanism để xử lý lỗi tạm thời (timeout, dịch vụ không khả dụng).
- **Hiệu suất**: Kiểm tra kho và gửi email phải nhanh, không làm chậm quy trình.
- **Bảo mật**: Xác thực qua JWT để đảm bảo chỉ người dùng hợp lệ đặt hàng.
- **Tính chính xác**: Đảm bảo kho và đơn hàng được cập nhật đồng bộ, tránh xung đột.

## 3. Thiết kế Hướng Dịch vụ
Thiết kế các microservices để hỗ trợ quy trình đặt hàng.

### Service Candidates

| Service             | Responsibility                                                              |
|---------------------|-----------------------------------------------------------------------------|
| **auth-service**    | Quản lý đăng ký, đăng nhập, và xác thực người dùng                          | 
| **cart-service**    | Quản lý giỏ hàng: thêm sản phẩm (sau khi kiểm tra kho), lấy và xóa giỏ hàng |
| **product-service** | Quản lý sản phẩm, kiểm tra và cập nhật kho                                  |
| **order-service**   | Phối hợp các dịch vụ để xử lý và lưu đơn hàng, gửi email xác nhận           |
| **email-service**   | Gửi email xác nhận đơn hàng                                                 |

### Service Capabilities

| Service               | API Endpoint                  | Mô tả                                                                         |
|-----------------------|-------------------------------|-------------------------------------------------------------------------------|
| **auth-service**      | `POST /auth/register`         | Đăng ký người dùng mới                                                        |
|                       | `POST /auth/login`            | Đăng nhập và trả về JWT token                                                 |
|                       | `GET /auth/validate`          | Xác thực token và trả về thông tin người dùng (userId, email, phone, address) |
| **cart-service**      | `POST /cart/add`              | Thêm sản phẩm vào giỏ hàng sau khi kiểm tra kho                               |
|                       | `GET /cart/{userId}`          | Lấy thông tin giỏ hàng                                                        |
|                       | `POST /cart/{userId}/clear`   | Xóa giỏ hàng                                                                  |
| **product-service**   | `GET /products/{id}`          | Lấy thông tin sản phẩm (name, price)                                          |
|                       | `POST /products/check-stock`  | Kiểm tra kho (`{ id, quantity }` → `"true"` hoặc `"false"`)                   |
|                       | `POST /products/reduce-stock` | Giảm số lượng sản phẩm trong kho                                              |
| **order-service**     | `POST /orders/place`          | Gọi các dịch vụ khác để xử lý đặt hàng, lưu đơn hàng và gửi email xác nhận    |
| **email-service**     | `POST /email/send`            | Gửi email với thông tin `{ to, subject, content }`                            |

### Interactions
Quy trình đặt hàng (`POST /orders/place`) thực hiện 11 bước nghiệp vụ như sau:

1. **Bắt đầu nhận đơn đặt hàng**: Client gửi request `POST /orders/place` qua Gateway tới **order-service**.
2. **Kiểm tra người dùng**: **order-service** gọi `GET /auth/validate` của **auth-service** để xác thực token JWT.
3. **Nhận thông tin khách hàng**: **order-service** lấy thông tin từ response của **auth-service** (userId, email, phone, address).
4. **Nhận thông tin sản phẩm**: **order-service** gọi `GET /cart/{userId}` của **cart-service** để lấy danh sách sản phẩm trong giỏ hàng.
5. **Kiểm tra yêu cầu từ khách hàng**: **order-service** kiểm tra giỏ hàng không rỗng và số lượng sản phẩm hợp lệ.
6. **Xác minh số lượng sản phẩm trong kho**: **order-service** gọi `POST /products/check-stock` của **product-service** cho từng sản phẩm.
7. **Dừng quy trình nếu không đủ kho**: Nếu bất kỳ sản phẩm nào không đủ kho, **order-service** trả về lỗi (`"Insufficient stock for product ID <id>"`).
8. **Lưu bản ghi đơn hàng**: **order-service** lưu đơn hàng vào database (orders table).
9. **Cập nhật số lượng sản phẩm trong kho**: **order-service** gọi `POST /products/reduce-stock` của **product-service**.
10. **Xóa sản phẩm khỏi giỏ hàng**: **order-service** gọi `POST /cart/{userId}/clear` của **cart-service**.
11. **Gửi email xác nhận**: **order-service** gọi `POST /email/send` của **email-service** với nội dung:
    ```
    Order Confirmation
    Your order with ID <orderId> has been placed successfully.
    ```
Mô tả cách các dịch vụ giao tiếp với nhau trong quy trình đặt hàng (`POST /orders/place`).

| Giao tiếp                       | Hình thức | Ghi chú                                                                                                                                                   |
|---------------------------------|-----------|-----------------------------------------------------------------------------------------------------------------------------------------------------------|
| Gateway ⇄ order-service         | REST API | Nhận yêu cầu đặt hàng từ người dùng (`POST /orders/place`, bước 1). Trả về chi tiết đơn hàng hoặc lỗi (giỏ hàng rỗng, không đủ kho).                      |
| order-service ⇄ auth-service    | REST API | Xác thực token JWT và lấy thông tin khách hàng (userId, email, phone, address) (`GET /auth/validate`, bước 2, 3).                                         |
| order-service ⇄ cart-service    | REST API | Lấy thông tin giỏ hàng (`GET /cart/{userId}`, bước 4, 5) và xóa giỏ hàng sau khi đặt hàng thành công (`POST /cart/{userId}/clear`, bước 10).              |
| order-service ⇄ product-service | REST API | Kiểm tra số lượng sản phẩm trong kho (`POST /products/check-stock`, bước 6, 7) và giảm kho sau khi đặt hàng (`POST /products/reduce-stock`, bước 9).      |
| order-service ⇄ email-service   | REST API | Gửi email xác nhận đơn hàng với nội dung: "Order Confirmation\nYour order with ID <orderId> has been placed successfully." (`POST /email/send`, bước 11). |

#### Sơ đồ tương tác (ASCII)
```
[Client] --> [Gateway] --> [order-service]
                             |
                             | [1] Nhận đơn hàng
                             v 
                        [auth-service]
                             |
                             | GET /auth/validate [2,3]
                             v
                        [cart-service]
                             |   
                             | GET /cart/{userId} [4,5]
                             | POST /cart/{userId}/clear [10]
                             v
                       [product-service]
                             |
                             | POST /products/check-stock [6,7]
                             | POST /products/reduce-stock [9]
                             v
                        [email-service]
                             |
                             | POST /email/send [11]
                             v
                        [order-service]
                             |
                             | Save order [8]
                             v
      [Response] <------ [Gateway]
```
### Data Ownership

| Service            | Data Ownership                                                                                      |
|--------------------|-----------------------------------------------------------------------------------------------------|
| **auth-service**    | Sở hữu dữ liệu người dùng (users table: id, username, email, password, phone, address).            |
| **cart-service**    | Sở hữu dữ liệu giỏ hàng (carts table: userId, items).                                               |
| **product-service** | Sở hữu dữ liệu sản phẩm (products table: id, name, price, stock).                                  |
| **order-service**   | Sở hữu dữ liệu đơn hàng (orders table: id, userId, customerName, customerEmail, customerPhone, customerAddress, orderDate, status, items). |
| **email-service**   | Không sở hữu dữ liệu, chỉ xử lý gửi email.                                                          |

## 4. API Specs
API specifications được định nghĩa trong thư mục [docs/api-specs](./api-specs):
- `auth-service.yaml`: Mô tả `POST /auth/register`, `POST /auth/login`, `GET /auth/validate`.
- `cart-service.yaml`: Mô tả `POST /cart/add`, `GET /cart/{userId}`, `POST /cart/{userId}/clear`.
- `product-service.yaml`: Mô tả `GET /products/{id}`, `POST /products/check-stock`, `POST /products/reduce-stock`.
- `order-service.yaml`: Mô tả `POST /orders/place`.
- `email-service.yaml`: Mô tả `POST /email/send`.

Mỗi file tuân theo chuẩn OpenAPI 3.0.3, định nghĩa các endpoint, request/response schemas và tích hợp giữa các dịch vụ.