# Enterprise Management System

A Java-first enterprise management REST API built with Java 21 and Spring Boot 3. It brings together secure access, workforce administration, project delivery, attendance tracking and leave approvals.

## Technology stack
- Java 21; Spring Boot 3; Spring Web; Bean Validation
- Spring Security; JWT bearer authentication; BCrypt; role-based authorization
- PostgreSQL; Spring Data JPA; Hibernate; Flyway
- OpenAPI 3; Swagger UI
- Maven; JUnit 5; Mockito; Spring Boot Test
- Docker; Docker Compose; GitHub Actions

## Implemented modules
- Registration and login with signed JWTs
- Department and employee management, including pagination and search
- Project lifecycle management
- Task assignment, priority and workflow status
- Attendance clock-in and clock-out records
- Leave requests with approval/rejection workflow
- Management dashboard aggregates and department headcount reporting
- Role protection for administrative APIs (ADMIN, HR_MANAGER)
- Request validation, structured error responses and health checks

## Run locally with Docker
Copy .env.example to .env, change the database password, and set a unique Base64-encoded JWT secret containing at least 32 bytes before encoding.

```bash
docker compose up --build
```

API base URL: http://localhost:8080/api/v1
Health: http://localhost:8080/actuator/health
Swagger UI: http://localhost:8080/swagger-ui.html
OpenAPI JSON: http://localhost:8080/v3/api-docs

## Web dashboard
The application includes a responsive browser-based admin dashboard served by the same Spring Boot application at `http://localhost:8080/`. It provides a sign-in screen, workforce and project summary cards, task status breakdown, employee directory search/filtering/pagination, and create/edit/deactivate workflows for employees. It also includes department management, project lifecycle management, task assignment/status/priority workflows, attendance record creation and clock-out, leave request creation with approval/rejection and status filtering, plus a reports workspace with department headcount, date-range attendance/leave summaries and CSV exports. The dashboard uses the existing JWT-protected REST APIs; access to management data requires an ADMIN or HR_MANAGER account. Static dashboard assets are served by Spring Boot and do not require a separate frontend server or external font/CDN dependency. The Reports workspace supports date-filtered attendance and leave summaries and client-side CSV exports for department headcount, daily attendance totals and leave status counts.

Attendance and leave screens use the existing HR/admin-protected endpoints, including date/status filters and confirmation prompts before clock-out or leave decisions. The dashboard uses modal forms and the existing REST API validations. Employee deactivation preserves the employee record; department/project deletion may be rejected by the database when related records still depend on them.

## Authentication
Register an account using POST /api/v1/auth/register with email and password. Login at POST /api/v1/auth/login and send the returned token with protected requests using the Authorization: Bearer header.

New registrations are assigned the EMPLOYEE role. Administrative API modules require ADMIN or HR_MANAGER. For a local development environment, promote a trusted account directly in PostgreSQL:

```sql
UPDATE users SET role = 'ADMIN' WHERE email = 'admin@example.com';
```

Log in again after changing a role so the returned token reflects the new role. Never expose database credentials or grant administrative roles through public registration.

## Main endpoints
| Method | Endpoint | Purpose |
|---|---|---|
| POST | /api/v1/auth/register | Register account |
| POST | /api/v1/auth/login | Authenticate |
| GET/POST | /api/v1/departments | List/create departments |
| GET/PUT/DELETE | /api/v1/departments/{id} | Read/update/delete department |
| GET/POST | /api/v1/employees | Search/list/create employees |
| GET/PUT/DELETE | /api/v1/employees/{id} | Read/update/deactivate employee |
| GET/POST | /api/v1/projects | List/create projects |
| GET/PUT/DELETE | /api/v1/projects/{id} | Read/update/delete project |
| GET/POST | /api/v1/tasks | List/create tasks |
| GET/PUT/DELETE | /api/v1/tasks/{id} | Read/update/delete task |
| POST | /api/v1/attendance/clock-in | Record clock-in |
| POST | /api/v1/attendance/{id}/clock-out | Record clock-out |
| GET | /api/v1/attendance | Query attendance |
| GET/POST | /api/v1/leave-requests | List/create leave requests |
| POST | /api/v1/leave-requests/{id}/review | Approve or reject leave |
| GET | /api/v1/reports/dashboard | Workforce and operations summary |
| GET | /api/v1/reports/headcount-by-department | Employee totals by department |\n| GET | /api/v1/reports/attendance?from=YYYY-MM-DD&to=YYYY-MM-DD | Attendance totals and daily breakdown (maximum 366 days) |\n| GET | /api/v1/reports/leave?from=YYYY-MM-DD&to=YYYY-MM-DD | Leave request counts by status for requests overlapping the date range (maximum 366 days) |

## Verification
Run the automated suite with `mvn --batch-mode verify`. Unit tests cover domain behavior, reporting and JWT handling. A Testcontainers integration test is configured to start PostgreSQL, apply Flyway migrations and verify role-based access. It requires a working Docker daemon and is skipped when Docker is unavailable; the current GitHub runner skipped this integration test because no Docker environment was detected.

## Current scope and security notes
Attendance and leave operations are currently HR/admin-managed; employee self-service identity linking is not yet implemented. Role provisioning is intentionally not exposed as a public API. The default Compose JWT secret is for local development only: replace it before sharing or deploying the service. Review environment secrets, database backups, HTTPS, rate limiting and operational policies before production use.

## Project status
Core backend modules are implemented and automated checks run through GitHub Actions. The project is still under active development; passing CI does not replace end-to-end testing against a running PostgreSQL instance or a production security review.