# Enterprise Management System

A Java-first enterprise management platform built with Java 21 and Spring Boot 3. The REST API provides account authentication and core workforce management for departments and employees.

## Technology stack
- **Language:** Java 21
- **Backend:** Spring Boot 3, Spring Web, Bean Validation
- **Security:** Spring Security, JWT bearer authentication, BCrypt password hashing
- **Persistence:** PostgreSQL, Spring Data JPA, Hibernate, Flyway
- **Build:** Maven
- **Testing:** JUnit 5, Mockito, Spring Boot Test
- **Operations:** Docker, Docker Compose, GitHub Actions

## Implemented API modules
- Account registration and login
- JWT-protected API endpoints
- Department create, read, update and delete
- Employee create, read, update and delete
- Employee pagination, text search and status filtering
- Request validation and consistent API error responses
- Actuator health endpoint

## Run with Docker
Copy `.env.example` to `.env`, set your own database password and a strong Base64-encoded JWT secret (at least 32 bytes before encoding), then run:

```bash
docker compose up --build
```

API base URL: `http://localhost:8080/api/v1`  
Health: `http://localhost:8080/actuator/health`

## Authentication
Create an account:

```http
POST /api/v1/auth/register
Content-Type: application/json

{"email":"user@example.com","password":"a-strong-password"}
```

Log in at `POST /api/v1/auth/login` using the same JSON fields. Send the returned access token on protected requests:

```http
Authorization: Bearer <accessToken>
```

New registrations receive the `EMPLOYEE` role by default. Administrative role provisioning and fine-grained authorization policies are part of the remaining security work. The default Compose JWT secret is intended only for local development; replace it before any shared or production deployment.

## Project status
The Java backend foundation, authentication flow, and initial employee/department modules are implemented. Automated build/test results and remaining module work are tracked through GitHub Actions and subsequent commits. Do not treat this project as production-ready until authorization policies, remaining business modules, and deployment hardening are complete.
