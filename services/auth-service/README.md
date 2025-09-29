# 🛡️ Auth Service

Dịch vụ xác thực và phân quyền người dùng, sử dụng JWT để xác thực người dùng giữa các microservices.

## 📌 Chức năng chính

- Đăng ký người dùng mới (register)
- Đăng nhập và nhận JWT token (login)
- Xác thực JWT token (validate)

## 🚀 Cài đặt & Chạy local

```bash
# Cài dependencies
npm install

# Chạy server local (port mặc định: 3000)
npm run start:dev
```

## 🌐 API

### `POST /auth/register`

**Đăng ký người dùng mới**

#### Request body:

```json
{
  "username": "example_user",
  "email": "user@example.com",
  "password": "securepassword",
  "phone": "0123456789",
  "address": "123 Example Street"
}
```

#### Response:
```json
{
  "message": "Register successful"
}
```

---

### `POST /auth/login`

**Đăng nhập và nhận JWT token**

#### Request body:

```json
{
  "email": "user@example.com",
  "password": "securepassword"
}
```

#### Response:
```json
{
  "accessToken": "<JWT_TOKEN>"
}
```

---

### `GET /auth/validate`

**Xác thực JWT token**

Yêu cầu header:
```
Authorization: Bearer <JWT_TOKEN>
```

#### Response:
```json
{
  "id": 1,
  "email": "user@example.com",
  "username": "example_user"
}
```

---

## 🛠 Công nghệ sử dụng

- NestJS
- JWT (jsonwebtoken)
- TypeORM (MySQL)
- Class-validator

---

## 🔒 Ghi chú bảo mật

- Mật khẩu người dùng được hash bằng `bcrypt`
- Token nên được lưu ở phía client (localStorage / cookie) và gửi trong header Authorization
