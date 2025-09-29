# order-service

## Tổng quan
`order-service` là một microservice cung cấp API để đặt hàng, kiểm tra kho, giảm kho, xóa giỏ hàng, và gửi email xác nhận đơn hàng thông qua tích hợp với `email-service`. Dịch vụ được xây dựng với Spring Boot.

## Cài đặt
- **Built using**: File `Dockerfile` trong thư mục `services/order-service`.
- **Source code**: Nằm trong `services/order-service/src/`.
- **Dependencies**:
  - Spring Boot 3.4.5
  - Spring WebFlux
  - Spring Data JPA (để lưu order)
- **Cấu hình**:
  - Cài đặt kết nối tới `auth-service`, `cart-service`, `product-service`, và `email-service` được định nghĩa trong `services/order-service/src/main/resources/application.properties`.

## Phát triển
- **API Specification**:
  - Các API được định nghĩa trong [docs/api-specs/order-service.yaml](../../docs/api-specs/order-service.yaml).
  - Endpoint chính: `POST /orders/place` để xử lý đặt hàng và gửi email xác nhận.
- **Chạy local**:
  - Từ thư mục gốc (`mid-project-485234378`), chạy:
    ```bash
    docker-compose up --build
    ```
  - Service sẽ khả dụng tại `http://localhost:3002` (qua gateway, ánh xạ tới port `8080` của container).
- **Kiểm thử**:
  - Kiểm tra endpoint `POST /orders/place`:
    ```bash
    curl -X POST "http://localhost:3002/orders/place" \
    -H "Authorization: Bearer <your_token_here>" \
    -H "Content-Type: application/json"
    ```
  - Kiểm tra log để debug:
    ```bash
    docker-compose logs order-service
    ```
  - Mong đợi email xác nhận được gửi qua `email-service` với content:
    ```
    Order Confirmation
    Your order with ID <orderId> has been placed successfully.
    ```

## Endpoints
- **Base URL**: `http://localhost:3002/`
- **API Details**: Xem `docs/api-specs/order-service.yaml` để biết đặc tả API đầy đủ.
- **Endpoint chính**:
  - **POST `/orders/place`**
    - **Mục đích**: Xử lý đặt hàng, kiểm tra kho, giảm kho, xóa giỏ hàng, và gửi email xác nhận.
    - **Request Headers**:
      - `Authorization: Bearer <token>` (JWT token từ `auth-service`)
    - **Response**:
      - **Thành công (`200 OK`)**:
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
            {
              "productId": 101,
              "productName": "Product A",
              "quantity": 2,
              "price": 10.0
            },
            {
              "productId": 102,
              "productName": "Product B",
              "quantity": 3,
              "price": 20.0
            }
          ]
        }
        ```
      - **Lỗi (`200 OK` với error object)**:
        ```json
        {
          "status": "ERROR",
          "message": "Cart is empty",
          "orderId": null
        }
        ```

## Lưu ý
- **Cấu hình tích hợp**:
  - Đảm bảo các service liên quan (`auth-service`, `cart-service`, `product-service`, `email-service`) đang chạy:
    ```yaml
    order-service:
      build: ./services/order-service
      container-name: order-service
      ports:
        - "3002:8080"
      depends_on:
        - mysql-order
        - auth-service
        - product-service
        - cart-service
        - email-service
      environment:
        - SPRING_DATASOURCE_URL=jdbc:mysql://mysql-order:3306/order_db?allowPublicKeyRetrieval=true&useSSL=false
        - SPRING_DATASOURCE_USERNAME=root
        - SPRING_DATASOURCE_PASSWORD=123456
        - AUTH_SERVICE_URL=http://auth-service:3000/auth
        - CART_SERVICE_URL=http://cart-service:8080/cart
        - PRODUCT_SERVICE_URL=http://product-service:3000/products
        - EMAIL_SERVICE_URL=http://email-service:8080/email
      networks:
        - micro-net
    ```
- **Xử lý lỗi**:
  - Nếu gặp lỗi `socket hang up` khi gọi `email-service`:
    - Kiểm tra log:
      ```bash
      docker-compose logs order-service
      docker-compose logs email-service
      ```
    - Đảm bảo `email-service` chạy đúng và SMTP credentials được cấu hình:
      ```yaml
      email-service:
        environment:
          - SPRING_MAIL_USERNAME=your-email@gmail.com
          - SPRING_MAIL_PASSWORD=your-app-password
      ```
    - Tăng timeout trong `application.properties` của `email-service`:
      ```properties
      spring.mail.properties.mail.smtp.connectiontimeout=30000
      spring.mail.properties.mail.smtp.timeout=30000
      spring.mail.properties.mail.smtp.writetimeout=30000
      ```
    - Kiểm tra port `3005` (email-service) hoặc `3002` (gateway) có xung đột:
      ```bash
      netstat -an | grep 3005
      netstat -an | grep 3002
      ```
- **Tích hợp**:
  - `order-service` gọi các dịch vụ sau:
    - `auth-service`: Gọi `GET /auth/validate` để xác thực JWT token và lấy thông tin người dùng (user ID, email, username, phone, address).
    - `cart-service`: Gọi `GET /cart/<userId>` để lấy giỏ hàng và `POST /<userId>/clear` để xóa giỏ hàng sau khi đặt hàng.
    - `product-service`: Gọi `POST /products/check-stock` để kiểm tra sản phẩm còn hàng hay không và `POST /products/reduce-stock` để giảm số lượng sản phẩm đó sau khi đặt hàng thành công.
    - `email-service`: Gọi `POST /email/send` để gửi email xác nhận đơn hàng với content:
      ```
      Order Confirmation
      Your order with ID <orderId> has been placed successfully.
      ```
  - Retry mechanism được áp dụng (3 lần, mỗi 5 giây) cho các request tới `auth-service`, `cart-service`, `product-service`, và `email-service` để xử lý lỗi tạm thời.