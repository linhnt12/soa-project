# email-service

## Tổng quan
`email-service` là một microservice cung cấp API để gửi email qua SMTP (mặc định sử dụng Gmail) và được `order-service` sử dụng để gửi email xác nhận đơn hàng cho khách hàng. Dịch vụ được xây dựng bằng Spring Boot.

## Cài đặt
- **Built using**: File `Dockerfile` trong thư mục `services/email-service`.
- **Source code**: Nằm trong `services/email-service/src/`.
- **Dependencies**:
    - Spring Boot 3.4.5
    - Spring WebFlux
    - Spring Mail (cho tích hợp SMTP)
- **Cấu hình**:
    - Cài đặt SMTP được định nghĩa trong `services/email-service/src/main/resources/application.properties`.
    - Mặc định sử dụng Gmail SMTP (yêu cầu App Password để xác thực).

## Phát triển
- **Đặc tả API**:
    - Các API được định nghĩa trong [docs/api-specs/email-service.yaml](../../docs/api-specs/email-service.yaml).
    - Endpoint chính: `POST /email/send` để gửi email với payload `{to, subject, content}`.
- **Chạy local**:
    - Từ thư mục gốc (`mid-project-485234378`), chạy:
      ```bash
      docker-compose up --build
      ```
    - Service sẽ khả dụng tại `http://localhost:3005` (ánh xạ tới cổng `8080` của container).
- **Kiểm thử**:
    - Kiểm tra endpoint `POST /email/send`:
      ```bash
      curl -X POST "http://localhost:3005/email/send" \
      -H "Content-Type: application/json" \
      -d '{"to":"linh.nguyn80990@gmail.com","subject":"Order Confirmation","content":"Your order with ID 6 has been placed successfully."}'
      ```
    - Kiểm tra log để debug:
      ```bash
      docker-compose logs email-service
      ```

## Endpoint
- **Base URL**: `http://localhost:3005/`
- **API details**: Xem [docs/api-specs/email-service.yaml](../../docs/api-specs/email-service.yaml) để biết đặc tả API đầy đủ.
- **Endpoint chính**:
    - **POST `/email/send`**
        - **Mục đích**: Gửi email tới người nhận được chỉ định.
        - **Request Body**:
          ```json
          {
            "to": "recipient@example.com",
            "subject": "Tiêu đề email",
            "content": "Nội dung email"
          }
          ```
        - **Response**:
            - `200 OK`: `"Email sent successfully"`
            - `500 Internal Server Error`: `"Failed to send email: <thông báo lỗi>"`

## Lưu ý
- **Cấu hình SMTP**:
    - Cập nhật `SPRING_MAIL_USERNAME` và `SPRING_MAIL_PASSWORD` trong `docker-compose.yml` với thông tin Gmail (sử dụng App Password).
    - Ví dụ:
      ```yaml
      email-service:
        environment:
          - SPRING_MAIL_USERNAME=your-email@gmail.com
          - SPRING_MAIL_PASSWORD=your-app-password
      ```
- **Xử lý lỗi**:
    - Nếu gặp lỗi `socket hang up`, kiểm tra:
        - Log của dịch vụ:
          ```bash
          docker-compose logs email-service
          ```
        - Cấu hình SMTP trong `application.properties` (tăng timeout nếu cần):
          ```properties
          spring.mail.properties.mail.smtp.connectiontimeout=30000
          spring.mail.properties.mail.smtp.timeout=30000
          spring.mail.properties.mail.smtp.writetimeout=30000
          ```
        - Kiểm tra cổng `3005` có xung đột:
          ```bash
          netstat -an | grep 3005
          ```
- **Tích hợp**:
    - `email-service` được gọi bởi `order-service` qua `POST /email/send` để gửi email xác nhận đơn hàng với nội dung:
      ```
      Order Confirmation
      Your order with ID <orderId> has been placed successfully.
      ```