# Tổng quan Kiến trúc Hệ thống

Tài liệu này cung cấp cái nhìn tổng quan về kiến trúc của một hệ thống thương mại điện tử được xây dựng dựa trên **Kiến trúc Hướng Dịch vụ (SOA)** với các microservices. Hệ thống được thiết kế để xử lý quy trình **Đặt hàng**, đảm bảo khả năng mở rộng, độ tin cậy và tách biệt rõ ràng giữa các chức năng. Hệ thống bao gồm năm microservices chính: `auth-service`, `cart-service`, `product-service`, `order-service` và `email-service`, mỗi dịch vụ chịu trách nhiệm cho một lĩnh vực cụ thể.

---

## Mục lục
1. [Giới thiệu Hệ thống](#giới-thiệu-hệ-thống)
2. [Yêu cầu Nghiệp vụ](#yêu-cầu-nghiệp-vụ)
3. [Kiến trúc Microservices](#kiến-trúc-microservices)
   - [Trách nhiệm của Dịch vụ](#trách-nhiệm-của-dịch-vụ)
   - [Quyền sở hữu Dữ liệu](#quyền-sở-hữu-dữ-liệu)
   - [Các API Endpoint](#các-api-endpoint)
4. [Quy trình Đặt hàng](#quy-trình-đặt-hàng)
   - [Luồng Tương tác](#luồng-tương-tác)
   - [Sơ đồ ASCII](#sơ-đồ-ascii)
5. [Công nghệ Sử dụng](#công-nghệ-sử-dụng)
6. [Triển khai](#triển-khai)
   - [Docker và Docker Compose](#docker-và-docker-compose)
   - [Cấu hình Môi trường](#cấu-hình-môi-trường)
7. [Các Yếu tố Thiết kế](#các-yếu-tố-thiết-kế)
   - [Hiệu suất](#hiệu-suất)
   - [Tính Nhất quán Dữ liệu](#tính-nhất-quán-dữ-liệu)
   - [Concurrency](#concurrency)
   - [Bảo mật](#bảo-mật)
   - [Xử lý Lỗi](#xử-lý-lỗi)
8. [Kiểm thử](#kiểm-thử)
9. [Giám sát và Ghi log](#giám-sát-và-ghi-log)
10. [Cải tiến trong Tương Lai](#cải-tiến-trong-tương-lai)
11. [Tài liệu Tham khảo](#tài-liệu-tham-khảo)

---

## Giới thiệu Hệ thống

Hệ thống thương mại điện tử được thiết kế để hỗ trợ quy trình **Đặt hàng**, cho phép khách hàng chọn sản phẩm, đặt hàng, kiểm tra kho, cập nhật kho, xóa giỏ hàng và nhận email xác nhận đơn hàng. Hệ thống sử dụng kiến trúc microservices, với các dịch vụ giao tiếp qua **REST API** và được triển khai bằng **Docker**. Mỗi microservices hoạt động độc lập, đảm bảo khả năng bảo trì và mở rộng.

Các tính năng chính:
- **Xác thực Người dùng**: Chỉ người dùng đã đăng nhập (qua JWT token) mới có thể đặt hàng.
- **Quản lý Kho**: Kiểm tra và cập nhật kho theo thời gian thực để tránh bán quá số lượng.
- **Xử lý Đơn hàng**: Điều phối quy trình đặt hàng, tích hợp nhiều dịch vụ.
- **Thông báo Email**: Gửi email xác nhận đơn hàng cho khách hàng.
- **Khả năng Mở rộng**: Xử lý hàng nghìn đơn hàng đồng thời với độ trễ tối thiểu.

---

## Yêu cầu Nghiệp vụ

Hệ thống đáp ứng các yêu cầu nghiệp vụ sau:
1. **Xác thực Người dùng**: Khách hàng phải đăng nhập để đặt hàng, sử dụng JWT token.
2. **Kiểm tra Kho**: Xác minh số lượng sản phẩm trước khi thêm vào giỏ hàng hoặc đặt hàng.
3. **Xử lý Đơn hàng**:
   - Lưu thông tin đơn hàng (thông tin khách hàng, sản phẩm, trạng thái) vào cơ sở dữ liệu.
   - Cập nhật kho bằng cách giảm số lượng sản phẩm đã đặt.
   - Xóa giỏ hàng của khách hàng sau khi đặt hàng thành công.
   - Gửi email xác nhận với nội dung:
     ```
     Order Confirmation
     Your order with ID <orderId> has been placed successfully.
     ```
4. **Xử lý Lỗi**: Dừng quy trình và trả về thông báo lỗi rõ ràng nếu:
   - Giỏ hàng rỗng.
   - Không đủ kho cho bất kỳ sản phẩm nào.
   - Một dịch vụ (ví dụ: `auth-service`, `email-service`) không hoạt động.
5. **Hiệu suất và Độ tin cậy**:
   - Xử lý hàng nghìn đơn hàng đồng thời.
   - Áp dụng cơ chế thử lại (3 lần, mỗi lần cách nhau 5 giây) cho các lỗi tạm thời.
6. **Bảo mật**: Bảo vệ dữ liệu nhạy cảm (mật khẩu, thông tin SMTP) và đảm bảo chỉ người dùng hợp lệ thực hiện hành động.

---

## Kiến trúc Microservices

Hệ thống bao gồm năm microservices, mỗi dịch vụ được thiết kế để triển khai độc lập và mở rộng dễ dàng. Dưới đây là chi tiết về trách nhiệm, quyền sở hữu dữ liệu và các API endpoint.

### Trách nhiệm của Dịch vụ

| **Dịch vụ**           | **Trách nhiệm**                                                                 |
|-----------------------|---------------------------------------------------------------------------------|
| **auth-service**      | Quản lý đăng ký, đăng nhập và xác thực người dùng bằng JWT.                     |
| **cart-service**      | Quản lý giỏ hàng: thêm sản phẩm (sau khi kiểm tra kho), lấy và xóa giỏ hàng.    |
| **product-service**   | Quản lý danh mục sản phẩm và kho, bao gồm kiểm tra và cập nhật số lượng tồn kho.|
| **order-service**     | Điều phối quy trình đặt hàng, tích hợp với các dịch vụ khác.                    |
| **email-service**     | Gửi email xác nhận đơn hàng qua SMTP (mặc định: Gmail).                         |

### Quyền sở hữu Dữ liệu

Mỗi dịch vụ sở hữu dữ liệu riêng, đảm bảo ranh giới rõ ràng và giảm xung đột dữ liệu:

| **Dịch vụ**           | **Dữ liệu Sở hữu**                                                                 |
|-----------------------|-----------------------------------------------------------------------------------|
| **auth-service**      | Bảng users: `id`, `username`, `email`, `password` (mã hóa bằng bcrypt), `phone`, `address`. |
| **cart-service**      | Bảng carts: `userId`, `items` (mảng `{ productId, productName, quantity, price, imageUrl }`). |
| **product-service**   | Bảng products: `id`, `name`, `price`, `stock`, `imageUrl`.                        |
| **order-service**     | Bảng orders: `id`, `userId`, `customerName`, `customerEmail`, `customerPhone`, `customerAddress`, `orderDate`, `status`, `items` (mảng `{ productId, productName, quantity, price, imageUrl }`). |
| **email-service**     | Không lưu dữ liệu; chỉ xử lý yêu cầu gửi email (`to`, `subject`, `content`).       |

### Các API Endpoint

Dưới đây là tóm tắt các API endpoint chính của từng dịch vụ, được định nghĩa trong các file OpenAPI 3.0.3 tại `docs/api-specs/*.yaml`.

| **Dịch vụ**           | **Endpoint**                     | **Mô tả**                                                                 |
|-----------------------|----------------------------------|---------------------------------------------------------------------------|
| **auth-service**      | `POST /auth/register`            | Đăng ký người dùng mới.                                                  |
|                       | `POST /auth/login`               | Đăng nhập và trả về JWT token.                                           |
|                       | `GET /auth/validate`             | Xác thực token và trả về thông tin người dùng (`id`, `email`, `username`, `phone`, `address`). |
| **cart-service**      | `POST /cart/add`                 | Thêm sản phẩm vào giỏ hàng sau khi kiểm tra kho.                         |
|                       | `GET /cart/{userId}`             | Lấy thông tin giỏ hàng của người dùng.                                   |
|                       | `POST /cart/{userId}/clear`      | Xóa giỏ hàng của người dùng.                                             |
| **product-service**   | `GET /products`                  | Lấy danh sách tất cả sản phẩm.                                           |
|                       | `GET /products/{id}`             | Lấy chi tiết sản phẩm theo ID.                                           |
|                       | `POST /products`                 | Tạo sản phẩm mới.                                                        |
|                       | `PUT /products/{id}`             | Cập nhật sản phẩm.                                                       |
|                       | `DELETE /products/{id}`          | Xóa sản phẩm.                                                            |
|                       | `POST /products/check-stock`     | Kiểm tra số lượng tồn kho (`{ id, quantity }`).                          |
|                       | `POST /products/reduce-stock`    | Giảm số lượng tồn kho (`{ id, quantity }`).                              |
| **order-service**     | `POST /orders/place`             | Xử lý đặt hàng, tích hợp với các dịch vụ khác.                           |
| **email-service**     | `POST /email/send`               | Gửi email (`{ to, subject, content }`).                                  |

---

## Quy trình Đặt hàng

Quy trình đặt hàng (`POST /orders/place`) là luồng nghiệp vụ cốt lõi, liên quan đến tất cả năm microservices. Dưới đây là mô tả chi tiết các bước và tương tác.

### Luồng Tương tác

1. **Khách hàng Bắt đầu Đặt hàng**:
   - Client gửi yêu cầu `POST /orders/place` đến API Gateway với JWT token trong header `Authorization`.
   - Gateway chuyển tiếp yêu cầu đến `order-service` (port `3002`).

2. **Xác thực Người dùng**:
   - `order-service` gọi `GET /auth/validate` của `auth-service` để xác thực token và lấy thông tin người dùng (`userId`, `email`, `phone`, `address`).

3. **Lấy Giỏ hàng**:
   - `order-service` gọi `GET /cart/{userId}` của `cart-service` để lấy giỏ hàng, bao gồm danh sách sản phẩm (`items: [{ productId, productName, quantity, price, imageUrl }]`).
   - Nếu giỏ hàng rỗng, `order-service` trả về lỗi: `{ "status": "ERROR", "message": "Cart is empty" }`.

4. **Kiểm tra Giỏ hàng**:
   - `order-service` kiểm tra giỏ hàng không rỗng và số lượng sản phẩm hợp lệ (`quantity > 0`).

5. **Kiểm tra Kho**:
   - Với mỗi sản phẩm trong giỏ hàng, `order-service` gọi `POST /products/check-stock` của `product-service` với `{ id, quantity }`.
   - Nếu bất kỳ sản phẩm nào không đủ kho, `order-service` trả về lỗi: `{ "status": "ERROR", "message": "Insufficient stock for product ID <id>" }`.

6. **Lưu Đơn hàng**:
   - `order-service` lưu đơn hàng vào cơ sở dữ liệu (`bảng orders`), bao gồm thông tin khách hàng, ngày đặt hàng, trạng thái (`PLACED`) và danh sách sản phẩm.

7. **Giảm Kho**:
   - Với mỗi sản phẩm, `order-service` gọi `POST /products/reduce-stock` của `product-service` để cập nhật số lượng kho.

8. **Xóa Giỏ hàng**:
   - `order-service` gọi `POST /cart/{userId}/clear` của `cart-service` để xóa tất cả sản phẩm trong giỏ hàng.

9. **Gửi Email Xác nhận**:
   - `order-service` gọi `POST /email/send` của `email-service` với:
     ```json
     {
       "to": "<customerEmail>",
       "subject": "Order Confirmation",
       "content": "Your order with ID <orderId> has been placed successfully."
     }
     ```

10. **Trả về Kết quả**:
    - `order-service` trả về response thành công cho client qua Gateway:
      ```json
      {
        "id": 123,
        "userId": 1,
        "customerName": "user1",
        "customerEmail": "user@example.com",
        "customerPhone": "123456789",
        "customerAddress": "123 Street",
        "orderDate": "2025-05-05T12:34:56",
        "status": "PLACED",
        "items": [
          { "productId": 101, "productName": "Product A", "quantity": 2, "price": 10.0 },
          { "productId": 102, "productName": "Product B", "quantity": 3, "price": 20.0 }
        ]
      }
      ```

### Sơ đồ ASCII

```
[Client] --> [Gateway] --> [order-service]
                             |
                             | [1] POST /orders/place
                             v 
                        [auth-service]
                             |
                             | GET /auth/validate [2]
                             v
                        [cart-service]
                             |   
                             | GET /cart/{userId} [3,4]
                             | POST /cart/{userId}/clear [8]
                             v
                       [product-service]
                             |
                             | POST /products/check-stock [5]
                             | POST /products/reduce-stock [7]
                             v
                        [email-service]
                             |
                             | POST /email/send [9]
                             v
                        [order-service]
                             |
                             | Lưu đơn hàng [6]
                             v
      [Response] <------ [Gateway] [10]
```

---

## Công nghệ Sử dụng

Hệ thống sử dụng các công nghệ hiện đại để đảm bảo hiệu suất, khả năng bảo trì và dễ phát triển:

| **Thành phần**        | **Công nghệ**                              |
|-----------------------|---------------------------------------------|
| **Framework Backend** | NestJS (`auth-service`, `product-service`), Spring Boot 3.4.5 (`cart-service`, `order-service`, `email-service`) |
| **Cơ sở Dữ liệu**     | PostgreSQL (`auth-service`, `product-service`), MySQL (`cart-service`, `order-service`) |
| **ORM**               | TypeORM (`auth-service`, `product-service`), Spring Data JPA (`cart-service`, `order-service`) |
| **Xác thực**          | JWT (jsonwebtoken trong NestJS, Spring Security trong Spring Boot) |
| **Gửi Email**         | Spring Mail (`email-service`, SMTP qua Gmail) |
| **Tài liệu API**      | Swagger (OpenAPI 3.0.3)                     |
| **Containerization**  | Docker, Docker Compose                      |
| **Mạng**              | Mạng Docker tùy chỉnh (`micro-net`)         |

---

## Triển khai

### Docker và Docker Compose

Hệ thống được đóng gói bằng **Docker** và điều phối bằng **Docker Compose** để phát triển và kiểm thử cục bộ. Mỗi dịch vụ có file `Dockerfile` riêng và được định nghĩa trong file `docker-compose.yml` tại thư mục gốc (`mid-project-485234378`).

Để chạy hệ thống cục bộ:
```bash
# Di chuyển đến thư mục gốc
cd mid-project-485234378

# Build và chạy tất cả dịch vụ
docker-compose up --build
```

Cổng của các dịch vụ (được ánh xạ qua Gateway):
- `auth-service`: `http://localhost:3000` (nội bộ: `8080`)
- `cart-service`: `http://localhost:3004` (nội bộ: `8080`)
- `product-service`: `http://localhost:3001` (nội bộ: `3001`)
- `order-service`: `http://localhost:3002` (nội bộ: `8080`)
- `email-service`: `http://localhost:3005` (nội bộ: `8080`)

### Cấu hình Môi trường

Các biến môi trường quan trọng được định nghĩa trong `docker-compose.yml` và `application.properties` của từng dịch vụ. Ví dụ:

- **auth-service**:
  ```properties
  # services/auth-service/src/main/resources/application.properties
  database.url=jdbc:postgresql://postgres-auth:5432/auth_db
  database.username=admin
  database.password=secret
  jwt.secret=your_jwt_secret
  ```

- **cart-service**:
  ```yaml
  # docker-compose.yml
  cart-service:
    environment:
      - SPRING_DATASOURCE_URL=jdbc:mysql://mysql-cart:3306/cart_db?allowPublicKeyRetrieval=true&useSSL=false
      - SPRING_DATASOURCE_USERNAME=root
      - SPRING_DATASOURCE_PASSWORD=123456
      - AUTH_SERVICE_URL=http://auth-service:3000/auth
      - PRODUCT_SERVICE_URL=http://product-service:3000/products
  ```

- **email-service**:
  ```yaml
  email-service:
    environment:
      - SPRING_MAIL_USERNAME=your-email@gmail.com
      - SPRING_MAIL_PASSWORD=your-app-password
  ```

**Lưu ý**: Dữ liệu nhạy cảm (như thông tin đăng nhập cơ sở dữ liệu, mật khẩu SMTP) nên được lưu trong trình quản lý bí mật (AWS Secrets Manager, HashiCorp Vault) trong môi trường production.

---

## Các Yếu tố Thiết kế

### Hiệu suất
- **Tối ưu hóa Gọi API**:
  - Giảm số lượng gọi HTTP bằng cách hỗ trợ xử lý hàng loạt (batch processing) cho `POST /products/check-stock` và `POST /products/reduce-stock`:
    ```json
    [
      { "id": 1, "quantity": 2 },
      { "id": 2, "quantity": 3 }
    ]
    ```
  - Cache dữ liệu tĩnh (thông tin người dùng từ `GET /auth/validate`, sản phẩm từ `GET /products/{id}`) bằng Redis để giảm truy vấn cơ sở dữ liệu.
- **Phân trang**:
  - Thêm phân trang cho `GET /products` để tránh trả về quá nhiều dữ liệu:
    ```json
    {
      "data": [...],
      "meta": {
        "page": 1,
        "limit": 10,
        "total": 100
      }
    }
    ```
- **Tăng Timeout SMTP**:
  - Đảm bảo cấu hình timeout hợp lý cho `email-service` để tránh lỗi `socket hang up`:
    ```properties
    spring.mail.properties.mail.smtp.connectiontimeout=30000
    spring.mail.properties.mail.smtp.timeout=30000
    spring.mail.properties.mail.smtp.writetimeout=30000
    ```

### Tính Nhất quán Dữ liệu
- **Kiểm tra Tuần tự**:
  - Quy trình đặt hàng thực hiện các bước tuần tự (xác thực → lấy giỏ hàng → kiểm tra kho → lưu đơn hàng → giảm kho → xóa giỏ hàng → gửi email). Nếu một bước thất bại, dừng quy trình và trả về lỗi:
    - Ví dụ: Nếu `POST /products/check-stock` trả về `available: false`, `order-service` dừng và trả về lỗi.
  - Để đảm bảo nhất quán, thực hiện rollback thủ công nếu cần:
    - Nếu `POST /products/reduce-stock` thất bại, không lưu đơn hàng và giữ nguyên giỏ hàng.
- **Atomic Operations**:
  - Đảm bảo `POST /products/reduce-stock` là atomic bằng cách sử dụng **optimistic locking** trong TypeORM/Spring Data JPA:
    ```typescript
    await this.productRepository
      .createQueryBuilder()
      .setLock('optimistic', product.version)
      .update(Product)
      .set({ stock: () => `stock - ${quantity}` })
      .where('id = :id AND stock >= :quantity', { id, quantity })
      .execute();
    ```

### Concurrency
- **Optimistic Locking**:
  - Thêm cột `version` vào bảng `products` để kiểm tra xung đột khi cập nhật kho, ngăn chặn race condition khi nhiều đơn hàng truy cập cùng sản phẩm.
- **Kiểm tra Kho Trước khi Giảm**:
  - Trong `POST /products/reduce-stock`, luôn kiểm tra `stock >= quantity` trước khi cập nhật để tránh kho âm.

### Bảo mật
- **Xác thực JWT**:
  - Tất cả các endpoint nhạy cảm (như `POST /orders/place`, `POST /products/reduce-stock`) yêu cầu JWT token hợp lệ, được xác thực qua `GET /auth/validate`.
  - Kiểm tra vai trò (role) trong payload JWT để hạn chế quyền (ví dụ: chỉ admin được gọi `POST /products` hoặc `DELETE /products/{id}`).
- **Kiểm tra Dữ liệu Đầu vào**:
  - Sử dụng `class-validator` (NestJS) hoặc Bean Validation (Spring) để kiểm tra dữ liệu:
    - `quantity` phải là số dương.
    - `email` phải hợp lệ.
    - `imageUrl` phải là URL hợp lệ.
- **Quản lý Bí mật**:
  - Lưu thông tin nhạy cảm (JWT secret, mật khẩu SMTP) trong biến môi trường hoặc trình quản lý bí mật.
- **Giới hạn Tốc độ (Rate Limiting)**:
  - Áp dụng giới hạn tốc độ cho các endpoint công khai (như `GET /products`, `POST /orders/place`) để ngăn chặn lạm dụng.

### Xử lý Lỗi
- **Cơ chế Thử lại**:
  - Áp dụng thử lại (3 lần, cách nhau 5 giây) cho các lỗi tạm thời (timeout, dịch vụ không khả dụng) khi gọi HTTP giữa các dịch vụ.
- **Phản hồi Lỗi Chuẩn hóa**:
  - Chuẩn hóa phản hồi lỗi trên tất cả các dịch vụ:
    ```json
    {
      "status": "ERROR",
      "message": "Không đủ kho cho sản phẩm ID 101",
      "error": "Unprocessable Entity",
      "statusCode": 422
    }
    ```
  - Sử dụng mã trạng thái HTTP phù hợp:
    - `400 Bad Request`: Dữ liệu đầu vào không hợp lệ.
    - `401 Unauthorized`: Token JWT không hợp lệ.
    - `422 Unprocessable Entity`: Giỏ hàng rỗng hoặc không đủ kho.
    - `503 Service Unavailable`: Dịch vụ phụ thuộc bị lỗi.

---

## Kiểm thử

- **Kiểm thử Đơn vị (Unit Test)**:
  - Viết unit test cho logic service và controller bằng Jest (NestJS) hoặc JUnit/Mockito (Spring).
  - Ví dụ: Kiểm thử logic giảm kho trong `product-service` với cơ sở dữ liệu giả lập.
- **Kiểm thử Tích hợp (Integration Test)**:
  - Sử dụng **Testcontainers** để chạy cơ sở dữ liệu Dockerized (PostgreSQL, MySQL) và dịch vụ giả lập (như GreenMail cho `email-service`).
  - Kiểm thử toàn bộ quy trình đặt hàng bằng cách mô phỏng các cuộc gọi giữa các dịch vụ.
- **Kiểm thử Tải (Load Test)**:
  - Sử dụng công cụ như **k6** hoặc **JMeter** để mô phỏng hàng nghìn yêu cầu `POST /orders/place` đồng thời.
  - Kiểm tra hành vi hệ thống dưới tải cao, tập trung vào cập nhật kho và hiệu suất cơ sở dữ liệu.
- **Lệnh Kiểm thử**:
  - Ví dụ cho `order-service`:
    ```bash
    curl -X POST "http://localhost:3002/orders/place" \
      -H "Authorization: Bearer <your_token_here>" \
      -H "Content-Type: application/json"
    ```
  - Kiểm tra log để debug:
    ```bash
    docker-compose logs order-service
    ```

---

## Giám sát và Ghi log

- **Ghi log Có Cấu trúc**:
  - Sử dụng Winston (NestJS) hoặc Logback (Spring) với định dạng JSON cho log.
  - Ví dụ log:
    ```json
    {
      "event": "order_placed",
      "orderId": 123,
      "userId": 1,
      "status": "success",
      "timestamp": "2025-05-06T12:00:00Z"
    }
    ```
- **Giám sát**:
  - Tích hợp Prometheus và Grafana để theo dõi:
    - Tỷ lệ yêu cầu (`POST /orders/place`, `POST /products/reduce-stock`).
    - Tỷ lệ lỗi (lỗi kho, lỗi gửi email).
    - Độ trễ của các cuộc gọi giữa các dịch vụ.
  - Sử dụng `@nestjs/prometheus` hoặc Spring Boot Actuator.
- **Cảnh báo**:
  - Cấu hình cảnh báo (qua Slack, PagerDuty) cho các sự cố nghiêm trọng:
    - Dịch vụ ngừng hoạt động (ví dụ: `product-service` không khả dụng).
    - Tồn kho thấp (ví dụ: `stock < 5` cho bất kỳ sản phẩm nào).
    - Lỗi gửi email.

---

## Cải tiến trong Tương Lai

1. **Tính năng Email Nâng cao**:
   - Hỗ trợ template email HTML bằng Thymeleaf (Spring) hoặc Handlebars (NestJS) để hiển thị chi tiết đơn hàng đẹp hơn.
   - Chuyển sang nhà cung cấp email chuyên dụng (SendGrid, Amazon SES) để vượt qua giới hạn của Gmail SMTP.
2. **Tìm kiếm và Lọc**:
   - Mở rộng `GET /products` với tính năng tìm kiếm và lọc (`?search=keyword&minPrice=10000&maxPrice=50000`).
   - Tích hợp Elasticsearch để tìm kiếm toàn văn trên tên và mô tả sản phẩm.
3. **Cảnh báo Tồn kho**:
   - Thông báo cho admin (qua `email-service` hoặc Slack) khi tồn kho giảm xuống dưới ngưỡng (ví dụ: < 10 đơn vị).
4. **Triển khai Kubernetes**:
   - Chuyển từ Docker Compose sang Kubernetes cho môi trường production, hỗ trợ tự động mở rộng và tự phục hồi.
5. **Lịch sử Đơn hàng**:
   - Thêm endpoint cho `order-service`:
     - `GET /orders/{orderId}`: Lấy chi tiết đơn hàng.
     - `GET /orders/user/{userId}`: Lấy lịch sử đơn hàng của người dùng.

---

## Tài liệu Tham khảo

- *Service-Oriented Architecture: Analysis and Design for Services and Microservices - 2nd Edition*
- *Microservices Patterns: With examples in Java*
- Khóa học: *Phát triển phần mềm hướng dịch vụ* - Hungdn - 2024
- Tài liệu API: `docs/api-specs/*.yaml`
- Mã nguồn dự án: `services/*/src/`

---

Kiến trúc này cung cấp một nền tảng mạnh mẽ, có thể mở rộng cho hệ thống thương mại điện tử, với hướng dẫn rõ ràng về phát triển, triển khai và bảo trì. Để biết thêm chi tiết, tham khảo các README riêng của từng dịch vụ hoặc tài liệu API.