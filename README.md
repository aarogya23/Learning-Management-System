# Learning Management System (LMS)

A backend-focused Learning Management System built using **Java Spring Boot** and **PostgreSQL**. The project focuses on implementing secure user management, authentication, and role-based access control.

## 🚀 Project Overview

The Learning Management System provides a secure backend structure for managing users and controlling access to system functionalities.

A key feature is the Admin-controlled user registration system, where only authenticated administrators can create new user accounts.

## 🛠️ Technologies Used

- **Java** – Backend programming language
- **Spring Boot** – Backend application framework
- **Spring Security** – Authentication and authorization
- **Spring Data JPA** – Database operations
- **PostgreSQL** – Relational database
- **BCrypt** – Password encryption
- **Maven** – Dependency management
- **Lombok** – Reducing boilerplate code
- **Postman** – API testing

## ✨ Features

### 1. User Management
- Create new user accounts.
- Store user information in PostgreSQL.
- Manage user roles.
- Assign default `USER` role to newly created accounts.

### 2. Admin-Only User Registration
- Only authenticated administrators can create users.
- Normal users cannot access the user creation endpoint.
- Administrators can create accounts with appropriate roles.

### 3. Authentication and Security
- Spring Security integration.
- Role-based access control.
- BCrypt password encryption.
- Protected API endpoints.

## 👥 User Roles

| Role | Permissions |
|---|---|
| ADMIN | Create and manage user accounts |
| USER | Access permitted user functionalities |

## 📂 Project Structure

```text
LMS/
├── src/
│   └── main/
│       ├── java/com/project/LMS/
│       │   ├── config/
│       │   ├── controller/
│       │   ├── model/
│       │   ├── repository/
│       │   ├── service/
│       │   └── LMSApplication.java
│       │
│       └── resources/
│           └── application.properties
│
├── pom.xml
└── README.md
```

## ⚙️ Installation and Setup

### Prerequisites

- Java JDK 17 or later (matching your project configuration)
- Maven
- PostgreSQL
- IntelliJ IDEA or another Java IDE
- Postman

### 1. Clone the Repository

```bash
git clone YOUR_REPOSITORY_URL
cd LMS
```

### 2. Configure PostgreSQL

Create a PostgreSQL database:

```sql
CREATE DATABASE lms_db;
```

### 3. Configure Application Properties

Update `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/lms_db
spring.datasource.username=postgres
spring.datasource.password=YOUR_DATABASE_PASSWORD

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true

spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect
```

Keep your database credentials private. Do not commit real passwords to GitHub.

### 4. Run the Application

Using Maven:

```bash
./mvnw spring-boot:run
```

Or run the main application class directly from your IDE.

## 🔐 API Endpoints

| Method | Endpoint | Access |
|---|---|---|
| POST | `/api/users` | ADMIN only |
| POST | `/api/auth/login` | Public login |

*The endpoint list can be expanded as additional LMS functionalities are implemented.*

## 🧪 API Testing

Use Postman to test the endpoints.

### Create User

**POST** `/api/users`

Example JSON request:

```json
{
    "fullName": "John Doe",
    "email": "john@example.com",
    "password": "password123",
    "role": "USER"
}
```

Only an authenticated administrator should be able to perform this operation.

## 🔒 Security Considerations

- Passwords are stored using BCrypt hashing.
- User creation is restricted to administrators.
- Protected endpoints require authentication.
- Role-based authorization prevents unauthorized access.

## 📌 Project Status

**Currently in Development**

The project is being developed incrementally, with a focus on backend development, authentication, authorization, and secure user management.

## 👨‍💻 Author

**Aarogya Thapa**

BICT Student | Backend Development Learner

- Java
- Spring Boot
- PostgreSQL
- REST API Development

---

*Learning Management System – Building secure and structured backend applications with Spring Boot.*