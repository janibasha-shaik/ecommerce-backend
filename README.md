# 🛒 E-Commerce Backend API

A production-style **Spring Boot REST API** for an e-commerce platform featuring **JWT authentication**, **role-based authorization**, **product management**, **shopping cart**, **order management**, and comprehensive **unit**, **controller**, and **integration testing**.

---

## 🚀 Features

### 🔐 Authentication & Authorization

- User Registration
- User Login
- JWT Authentication
- Role-Based Authorization (USER / ADMIN)
- BCrypt Password Encoding
- Stateless Authentication using Spring Security

### 📦 Product Management

- Create Product
- Get All Products
- Get Product By ID
- Update Product
- Delete Product
- Pagination & Sorting

### 🛒 Cart Management

- Add Product to Cart
- View Cart
- Update Cart Item Quantity
- Remove Cart Item

### 📋 Order Management

- Place Order
- View User Orders
- View Order By ID
- Admin: View All Orders
- Admin: Update Order Status

### ✅ Validation & Exception Handling

- Bean Validation
- Global Exception Handling
- Custom Exception Classes
- Meaningful Error Responses

### 🧪 Testing

- Unit Tests (Mockito)
- Controller Tests (`@WebMvcTest`)
- Integration Tests (`@SpringBootTest` + MockMvc + H2 Database)

### 📖 API Documentation

- Swagger / OpenAPI Integration

---

# 🛠 Tech Stack

- Java 17
- Spring Boot 3
- Spring Security
- Spring Data JPA (Hibernate)
- MySQL
- H2 Database (Testing)
- JWT (JJWT)
- Maven
- Lombok
- Swagger / OpenAPI
- JUnit 5
- Mockito
- MockMvc

---

# 🏗 Architecture

```
                Client
                   │
                   ▼
        Spring Security (JWT Filter)
                   │
                   ▼
             REST Controller
                   │
                   ▼
               Service Layer
                   │
                   ▼
        Spring Data JPA Repository
                   │
                   ▼
               MySQL Database
```

---

# 📂 Project Structure

```
src
├── main
│   ├── java
│   │   └── com.basha.ecommerce
│   │       ├── config
│   │       ├── controller
│   │       ├── dto
│   │       ├── entity
│   │       ├── enums
│   │       ├── exception
│   │       ├── repository
│   │       ├── security
│   │       └── service
│   └── resources
│
└── test
    ├── controller
    ├── integration
    ├── security
    └── service
```

---

# 📌 API Endpoints

## Authentication

| Method | Endpoint | Description |
|---------|----------|-------------|
| POST | `/api/auth/register` | Register a new user |
| POST | `/api/auth/login` | Login and receive access and refresh tokens |
| POST | `/api/auth/refresh` | Generate a new access token using a valid refresh token |

---

## Products

| Method | Endpoint | Description |
|---------|----------|-------------|
| POST | `/api/products` | Create Product (ADMIN) |
| GET | `/api/products` | Get All Products |
| GET | `/api/products/{id}` | Get Product By ID |
| PUT | `/api/products/{id}` | Update Product (ADMIN) |
| DELETE | `/api/products/{id}` | Delete Product (ADMIN) |

---

## Cart

| Method | Endpoint | Description |
|---------|----------|-------------|
| POST | `/api/cart` | Add Item to Cart |
| GET | `/api/cart` | View Cart |
| PUT | `/api/cart/items/{id}` | Update Cart Item Quantity |
| DELETE | `/api/cart/items/{id}` | Remove Cart Item |

---

## Orders

| Method | Endpoint | Description |
|---------|----------|-------------|
| POST | `/api/orders` | Place Order |
| GET | `/api/orders` | Get User Orders |
| GET | `/api/orders/{id}` | Get Order By ID |

---

## Admin

| Method | Endpoint | Description |
|---------|----------|-------------|
| GET | `/api/admin/orders` | View All Orders |
| PATCH | `/api/admin/orders/{id}/status` | Update Order Status |

---

# 🔒 Security

- JWT-based Authentication
- Stateless Session Management
- BCrypt Password Encryption
- Role-Based Authorization
- Custom JWT Authentication Filter
- Spring Security Configuration

---

# 🧪 Testing

The project contains three levels of testing.

### Unit Tests

- Service Layer
- Mockito

### Controller Tests

- `@WebMvcTest`
- MockMvc
- MockBean

### Integration Tests

- `@SpringBootTest`
- MockMvc
- H2 In-Memory Database
- Complete API Flow Testing

Run all tests:

```bash
mvn test
```

---

# ⚙️ How To Run

## 1. Clone Repository

```bash
git clone https://github.com/<your-username>/ecommerce-backend.git
```

## 2. Create MySQL Database

```sql
CREATE DATABASE ecommerce;
```

## 3. Configure Environment Variables

Set the following environment variables:

```
DB_URL
DB_USERNAME
DB_PASSWORD
JWT_SECRET
JWT_EXPIRATION
```

Or configure them in your local profile (`application-local.yml`).

## 4. Run the Application

```bash
mvn spring-boot:run
```

---

# 📖 API Documentation

After starting the application, Swagger UI is available at:

```
http://localhost:8080/swagger-ui/index.html
```

---

# 🚀 Future Enhancements

- Docker
- Testcontainers
- Redis Caching
- Email Notifications
- Kafka Integration
- Microservices Architecture
- CI/CD using GitHub Actions
- Kubernetes Deployment

---

# 👨‍💻 Author

**Jani Basha**

If you found this project helpful, feel free to ⭐ the repository.
