# Enterprise Management System

A Java-first enterprise management platform built with Java 21 and Spring Boot 3. It provides secure REST APIs for employees, departments, projects, tasks, attendance, and leave requests.

## Stack
- Java 21, Spring Boot 3, Spring Web and Validation
- Spring Security, JWT, PostgreSQL, Spring Data JPA, Hibernate, Flyway
- Maven, JUnit 5, Mockito, Docker, Docker Compose, GitHub Actions

## Run with Docker
Copy `.env.example` to `.env`, change the local passwords/secrets, then run:

```bash
docker compose up --build
```

API: `http://localhost:8080/api/v1`  
Health: `http://localhost:8080/actuator/health`

## Status
The backend foundation and business modules are being implemented incrementally. Features are only marked complete after implementation and verification.
