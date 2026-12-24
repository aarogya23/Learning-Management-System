# Learning Management System (LMS)

A Spring Boot REST API for a learning management system. It uses PostgreSQL for persistence, Spring Security for authentication and role-based access, and JWT access and refresh tokens.

## Stack

- Java 17 and Spring Boot
- Spring Data JPA and Hibernate
- PostgreSQL 16
- Spring Security and JWT
- Maven

## Run with Docker Compose

From the project directory, start the backend and database:

```bash
docker compose up --build -d
```

Check service status and logs:

```bash
docker compose ps
docker compose logs -f app
docker compose logs -f database
```

Stop the services (the database volume is kept):

```bash
docker compose down
```

The API is available at `http://localhost:8084`. Compose connects the backend to PostgreSQL at `database:5432` on its internal network. PostgreSQL is published on host port `5433` because host port `5432` may already be in use.

### PostgreSQL connection details

For a database client running on your computer, use:

| Setting | Value |
|---|---|
| Host | `localhost` |
| Port | `5433` |
| Database | `studentdb` |
| Username | `postgres` |
| Password | `123456789` |

These are local development credentials from `compose.yaml`; change them before using this setup in a shared or production environment.

To inspect rows from a terminal:

```bash
docker compose exec database psql -U postgres -d studentdb
```

At the `psql` prompt:

```sql
\dt
SELECT id, full_name, email, role, created_at FROM users;
```

Exit with `\q`. Docker Desktop's **Volumes** view shows PostgreSQL's internal storage files, not readable table rows. Use `psql` or a PostgreSQL client to inspect data.

## Authentication and user setup

On first startup, the application creates a default admin account if its email is not already in the database. The defaults are configured in `src/main/resources/application.properties`:

| Field | Default |
|---|---|
| Email | `admin@lms.com` |
| Password | `admin123` |

Set `ADMIN_EMAIL`, `ADMIN_PASSWORD`, and optionally `ADMIN_FULL_NAME` in the app environment to customize these values. Treat the defaults as development-only credentials.

### Log in with Postman

1. Create a `POST` request to `http://localhost:8084/api/auth/login`.
2. Select **Body → raw → JSON** and send:

```json
{
  "email": "admin@lms.com",
  "password": "admin123"
}
```

3. Copy `accessToken` from the response. For protected requests, select **Authorization → Bearer Token** in Postman and paste the token.

### Create a student

Send `POST http://localhost:8084/api/admin/students` with the admin bearer token and this JSON body:

```json
{
  "fullName": "John Doe",
  "email": "john@example.com",
  "password": "password123"
}
```

### Create a teacher

Send `POST http://localhost:8084/api/admin/teachers` with the same fields and an admin bearer token.

### Create a user with a selected role

Send `POST http://localhost:8084/api/admin/users` with an admin bearer token:

```json
{
  "fullName": "Jane Doe",
  "email": "jane@example.com",
  "password": "password123",
  "role": "TEACHER"
}
```

Valid roles are `ADMIN`, `TEACHER`, and `STUDENT`. If the role is omitted, the account is created as `STUDENT`.

## API endpoints

| Method | Path | Access |
|---|---|---|
| `POST` | `/api/auth/login` | Public |
| `POST` | `/api/auth/refresh` | Public; provide `refreshToken` in JSON |
| `POST` | `/api/auth/logout` | Public; accepts bearer access token and optional `refreshToken` |
| `GET` | `/api/auth/me` | Authenticated |
| `POST` | `/api/admin/students` | Admin |
| `POST` | `/api/admin/teachers` | Admin |
| `POST` | `/api/admin/users` | Admin |
| `GET` | `/api/admin/users` | Admin |
| `GET` | `/api/admin/users/{id}` | Admin |
| `PUT` | `/api/admin/users/{id}` | Admin |
| `DELETE` | `/api/admin/users/{id}` | Admin |
| `POST` | `/api/admin/courses` | Admin |

Protected endpoints require `Authorization: Bearer <accessToken>`. The password is write-only in the API model and is stored as a BCrypt hash.

## Run without Docker

If running the backend directly with Maven, configure a reachable PostgreSQL database in `src/main/resources/application.properties`, then run:

```bash
./mvnw spring-boot:run
```

## Project layout

```text
src/main/java/com/project/LMS/
├── config/       # Security and startup configuration
├── controller/   # REST endpoints
├── model/        # JPA entities and roles
├── repository/   # Spring Data repositories
├── security/     # JWT handling and request filter
└── services/     # Business logic
src/main/resources/application.properties
compose.yaml
Dockerfile
```
