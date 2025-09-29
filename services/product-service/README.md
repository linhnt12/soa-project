# 🛒 Product Service

Dịch vụ quản lý sản phẩm và tồn kho cho hệ thống e-commerce.

## 📌 Chức năng chính

- Thêm, cập nhật, xoá sản phẩm
- Xem chi tiết hoặc toàn bộ danh sách sản phẩm
- Kiểm tra và cập nhật số lượng tồn kho

## 🚀 Cài đặt & Chạy local

```bash
npm install
npm run start:dev
```

Server chạy tại: `http://localhost:3001`

## 🌐 API Endpoints

### `GET /products`

Trả về toàn bộ danh sách sản phẩm

---

### `GET /products/:id`

Lấy chi tiết một sản phẩm theo `id`

---

### `POST /products`

Tạo mới sản phẩm

#### Request body:

```json
{
  "name": "Sản phẩm A",
  "price": 100000,
  "stock": 20,
  "imageUrl": "https://example.com/product.jpg"
}
```

#### Response:
```json
{
  "id": 1,
  "name": "Sản phẩm A",
  "price": 100000,
  "stock": 20,
  "imageUrl": "https://example.com/product.jpg"
}
```

---

### `PUT /products/:id`

Cập nhật thông tin sản phẩm theo ID

---

### `DELETE /products/:id`

Xoá sản phẩm

---

### `POST /products/check-stock`

Kiểm tra xem sản phẩm có đủ tồn kho không

#### Request body:

```json
{
  "id": 1,
  "quantity": 5
}
```

#### Response:

```json
{
  "available": true,
  "currentStock": 20
}
```

---

### `POST /products/reduce-stock`

Giảm số lượng tồn kho khi đơn hàng thành công

```json
{
  "id": 1,
  "quantity": 2
}
```

#### Response:

```json
{
  "message": "Stock updated successfully"
}
```

---

## 🛠 Công nghệ sử dụng

- NestJS
- TypeORM
- MySQL
- Swagger (OpenAPI 3.0)

---

## 🔁 Kiến trúc

Được thiết kế dạng microservice, có thể giao tiếp với `order-service` hoặc các service khác để kiểm tra/tính toán tồn kho theo real-time.
