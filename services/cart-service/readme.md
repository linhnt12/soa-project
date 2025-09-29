# cart-service

## Tổng quan
`cart-service` là một microservice cung cấp API để thêm sản phẩm vào giỏ hàng, lấy thông tin giỏ hàng, và xóa giỏ hàng sau khi đặt hàng. Service được xây dựng với Spring Boot.

## Cài đặt
- **Built using**: File `Dockerfile` trong thư mục `services/cart-service`.
- **Source code**: Nằm trong `services/cart-service/src/`.
- **Dependencies**:
  - Spring Boot 3.4.5
  - Spring WebFlux
  - Spring Data JPA (cho lưu trữ giỏ hàng)
- **Cấu hình**:
  - Cài đặt kết nối tới `auth-service` và `product-service` được định nghĩa trong `services/cart-service/src/main/resources/application.properties`.
  - Dịch vụ chạy trên port `8080` trong container, ánh xạ tới `http://localhost:3004` qua gateway.

## Phát triển
- **API Specification**:
  - Các API được định nghĩa trong [docs/api-specs/cart-service.yaml](../../docs/api-specs/cart-service.yaml).
  - Endpoint chính: `POST /cart/add` để thêm sản phẩm vào giỏ hàng, `GET /cart/<userId>` để lấy giỏ hàng, và `POST /cart/<userId>/clear` để xóa giỏ hàng.
- **Chạy local**:
  - Từ thư mục gốc (`mid-project-485234378`), chạy:
    ```bash
    docker-compose up --build
    ```
  - Dịch vụ sẽ khả dụng tại `http://localhost:3004` (qua gateway, ánh xạ tới port `8080` của container).
- **Kiểm thử**:
  - Kiểm tra endpoint `POST /cart/add`:
    ```bash
    curl -X POST "http://localhost:3004/cart/add" \
    -H "Authorization: Bearer <your_token_here>" \
    -H "Content-Type: application/json" \
    -d '[{"productId": 101, "quantity": 2}]'
    ```
  - Kiểm tra log để debug:
    ```bash
    docker-compose logs cart-service
    ```

## Endpoints
- **Base URL**: `http://localhost:3004/`
- **API Details**: Xem [docs/api-specs/cart-service.yaml](../../docs/api-specs/cart-service.yaml) để biết đặc tả API đầy đủ.
- **Endpoints chính**:
  - **POST `/cart/add`**
    - **Mục đích**: Thêm sản phẩm vào giỏ hàng sau khi kiểm tra kho.
    - **Request Headers**:
      - `Authorization: Bearer <token>` (JWT token từ `auth-service`)
    - **Request Body**:
      ```json
      [
        {
          "productId": 101,
          "quantity": 2
        }
      ]
      ```
    - **Response**:
      - **Thành công (`200 OK`)**:
        ```json
        {
          "status": "SUCCESS",
          "message": "Products added to cart successfully"
        }
        ```
      - **Lỗi (`200 OK` với error object)**:
        ```json
        {
          "status": "ERROR",
          "message": "Product ID 101 is out of stock or insufficient quantity"
        }
        ```
  - **GET `/cart/{userId}`**
    - **Mục đích**: Lấy thông tin giỏ hàng của người dùng.
    - **Response**:
      ```json
      {
        "userId": 1,
        "items": [
          {
            "productId": 101,
            "productName": "Product A",
            "quantity": 2,
            "price": 10.0
          }
        ]
      }
      ```
  - **POST `/cart/{userId}/clear`**
    - **Mục đích**: Xóa giỏ hàng của người dùng.
    - **Response**: `200 OK` (no content).

## Lưu ý
- **Cấu hình tích hợp**:
  - Đảm bảo các dịch vụ liên quan (`auth-service`, `product-service`) đang chạy:
    ```yaml
    cart-service:
      build: ./services/cart-service
      environment:
        - SPRING_DATASOURCE_URL=jdbc:mysql://mysql-cart:3306/cart_db?allowPublicKeyRetrieval=true&useSSL=false
        - SPRING_DATASOURCE_USERNAME=root
        - SPRING_DATASOURCE_PASSWORD=123456
        - AUTH_SERVICE_URL=http://auth-service:3000/auth
        - PRODUCT_SERVICE_URL=http://product-service:3000/products
      ports:
        - "3004:8080"
      depends_on:
        - mysql-cart
        - auth-service
        - product-service
      networks:
        - micro-net
    ```
- **Xử lý lỗi**:
  - Nếu gặp lỗi khi gọi `product-service`:
    - Kiểm tra log:
      ```bash
      docker-compose logs cart-service
      docker-compose logs product-service
      ```
    - Đảm bảo `product-service` chạy đúng và URL trong `environment` khớp.
    - Kiểm tra port `3004` (gateway) có xung đột:
      ```bash
      netstat -an | grep 3004
      ```
- **Tích hợp**:
  - `cart-service` gọi các dịch vụ sau:
    - `auth-service`: Gọi `GET /auth/validate` để xác thực JWT token và lấy user ID.
    - `product-service`: 
      - Gọi `GET /products/<productId>` để lấy thông tin sản phẩm (tên, giá).
      - Gọi `POST /products/check-stock` để kiểm tra kho trước khi thêm sản phẩm vào giỏ hàng.
  - Retry mechanism được áp dụng (3 lần, mỗi 5 giây) cho các request tới `product-service` để xử lý lỗi tạm thời.