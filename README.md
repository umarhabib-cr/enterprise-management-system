# Enterprise Management System

A Java-first enterprise management platform built with Java 21 and Spring Boot 3. It combines secure access, workforce administration, project delivery, attendance, leave approvals, reporting and employee self-service.

## Technology stack

- Java 21, Spring Boot 3, Spring Web and Bean Validation
- Spring Security, JWT bearer authentication, BCrypt and role-based authorization
- PostgreSQL, Spring Data JPA, Hibernate and Flyway
- OpenAPI 3 and Swagger UI
- Maven, JUnit 5, Mockito, Spring Boot Test and Testcontainers
- Docker, Docker Compose and GitHub Actions
- Responsive HTML/CSS/JavaScript dashboard served by Spring Boot

## Implemented modules

- Registration and login with signed JWTs; new accounts receive the EMPLOYEE role
- HR/admin employee, department, project and task management
- Employee-to-login account linking controlled by HR/admin
- Employee self-service profile, attendance clock-in/out and leave requests
- HR/admin attendance oversight and leave approval/rejection
- Dashboard aggregates, department headcount, attendance and leave reports
- Date-range CSV exports, request validation, structured API errors and health checks

## Run locally with Docker

Copy `.env.example` to `.env`, change the database password, and set a unique Base64-encoded JWT secret containing at least 32 bytes before encoding.

```bash
docker compose up --build
```

- Dashboard: http://localhost:8080/
- API base URL: http://localhost:8080/api/v1
- Health: http://localhost:8080/actuator/health
- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs

## Windows local startup

On Windows, install Docker Desktop with the WSL 2 backend and start it. Then run this from PowerShell in the repository folder:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\start-local.ps1
```

The helper creates a local `.env` with random credentials when needed, builds the containers and waits for the health endpoint. Open `http://localhost:8080/` when it reports healthy. To stop containers without deleting database data, run:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\stop-local.ps1
```

## Production deployment

A separate production Compose stack is provided with PostgreSQL isolated from the public network, a private API container, and Caddy-managed HTTPS:

```bash
cp .env.production.example .env.production
# Edit .env.production with unique database/JWT secrets, domain and ACME email.
chmod 600 .env.production
docker compose --env-file .env.production -f docker-compose.production.yml up -d --build
```

The production profile disables Swagger/OpenAPI, limits Actuator health details, and configures forwarded HTTPS headers. Caddy handles TLS certificates and baseline security headers. See [Production Deployment](docs/PRODUCTION_DEPLOYMENT.md) for DNS, firewall, backup, recovery and operational instructions. Never commit `.env.production`.

## Production operations scripts

Operational helpers are available under `scripts/`:

- `./scripts/deploy-production.sh` validates production settings and starts or updates the Docker Compose stack.
- `./scripts/backup-production.sh` creates a compressed PostgreSQL logical backup with restrictive local file permissions.
- `./scripts/restore-production.sh path/to/backup.sql.gz` restores a backup after an explicit destructive-operation confirmation.

Read [Production Operations Scripts](scripts/README.md) before using them. Backups must be copied to encrypted off-server storage; rehearse restores in an isolated environment. These scripts do not provision a server, configure DNS/firewalls, or provide managed secret storage.

## Dashboard

The same Spring Boot application serves the responsive browser dashboard; no separate frontend server or external font/CDN dependency is required.

- ADMIN and HR_MANAGER accounts see the management workspace: employees, departments, projects, tasks, attendance, leave and reports.
- EMPLOYEE accounts see a separate self-service workspace with their own profile, attendance history, clock-in/clock-out actions and leave request form.
- The employee dashboard calls identity-scoped endpoints. It does not submit an employee ID, and the API resolves the employee record from the authenticated JWT subject.
- Management data and actions remain restricted to ADMIN and HR_MANAGER roles.

## Authentication and account linking

Register an account using `POST /api/v1/auth/register` with an email and password. Login at `POST /api/v1/auth/login` and send the returned token using the `Authorization: Bearer` header.

New registrations are assigned EMPLOYEE. HR must create the corresponding employee record with the same email address. After the employee has registered, an ADMIN or HR_MANAGER can link the records:

```http
POST /api/v1/employees/{employeeId}/link-account
Authorization: Bearer <HR_OR_ADMIN_TOKEN>
Content-Type: application/json

{"email":"employee@company.com"}
```

The link operation rejects missing or disabled accounts, non-EMPLOYEE roles, mismatched email addresses and attempts to link an employee who is already linked. The database enforces a unique account link. Account linking is not available to employees or public registration.

For local development only, promote a trusted account directly in PostgreSQL:

```sql
UPDATE users SET role = 'ADMIN' WHERE email = 'admin@example.com';
```

Log in again after changing a role so the new JWT contains the updated role. Never expose database credentials or grant administrative roles through public registration.

## Main API endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| POST | /api/v1/auth/register | Register account |
| POST | /api/v1/auth/login | Authenticate |
| GET/POST | /api/v1/departments | List/create departments |
| GET/PUT/DELETE | /api/v1/departments/{id} | Read/update/delete department |
| GET/POST | /api/v1/employees | Search/list/create employees |
| GET/PUT/DELETE | /api/v1/employees/{id} | Read/update/deactivate employee |
| POST | /api/v1/employees/{id}/link-account | HR/admin links a login account |
| GET/POST | /api/v1/projects | List/create projects |
| GET/PUT/DELETE | /api/v1/projects/{id} | Read/update/delete project |
| GET/POST | /api/v1/tasks | List/create tasks |
| GET/PUT/DELETE | /api/v1/tasks/{id} | Read/update/delete task |
| GET | /api/v1/me/profile | Employee's own profile |
| GET | /api/v1/me/attendance | Employee's own attendance |
| POST | /api/v1/me/attendance/clock-in | Employee clocks in for current UTC date |
| POST | /api/v1/me/attendance/{id}/clock-out | Employee clocks out own record |
| GET/POST | /api/v1/me/leave-requests | Employee lists/submits own leave |
| POST | /api/v1/attendance/clock-in | HR/admin records clock-in |
| POST | /api/v1/attendance/{id}/clock-out | HR/admin records clock-out |
| GET | /api/v1/attendance | HR/admin queries attendance |
| GET/POST | /api/v1/leave-requests | HR/admin lists/creates leave requests |
| POST | /api/v1/leave-requests/{id}/review | HR/admin approves or rejects leave |
| GET | /api/v1/reports/dashboard | Workforce and operations summary |
| GET | /api/v1/reports/headcount-by-department | Employee totals by department |
| GET | /api/v1/reports/attendance?from=YYYY-MM-DD&to=YYYY-MM-DD | Attendance totals and daily breakdown (maximum 366 days) |
| GET | /api/v1/reports/leave?from=YYYY-MM-DD&to=YYYY-MM-DD | Leave counts by status for requests overlapping the range (maximum 366 days) |

## Verification

Run the automated suite with:

```bash
mvn --batch-mode verify
```

The suite includes unit tests for domain behavior, JWT handling, reporting, account linking and employee self-service authorization/ownership. A Testcontainers integration test is configured to start PostgreSQL, apply Flyway migrations and verify role-based access. It requires a working Docker daemon and is skipped when Docker is unavailable. GitHub Actions also validates dashboard JavaScript syntax and builds the Docker image.

## Security and production readiness

- Role provisioning is intentionally not exposed as a public API.
- Employee self-service endpoints resolve identity from the authenticated account; employee IDs supplied by clients are not accepted for self-service actions.
- Employees can only clock out attendance records belonging to their own linked employee record.
- Employee accounts must be explicitly linked by HR/admin; unlinked employee logins receive a clear access error.
- Replace all development secrets before deployment. Configure HTTPS, rate limiting, database backups, monitoring and operational access policies.
- Passing CI does not replace end-to-end testing against a running PostgreSQL instance, browser testing or a production security review.

## Project status

The core management modules, employee self-service workflow, Docker-based local setup, production Compose stack, HTTPS reverse proxy, and operational deployment/backup/restore scripts are implemented. GitHub Actions verifies the Java build and tests, dashboard assets, Compose configurations, shell script syntax and Docker image build.

Docker Desktop is required for the one-command Windows local setup and for running the Testcontainers PostgreSQL integration test locally. The Java application can also be run without Docker if Java 21, Maven and PostgreSQL are installed separately.

Still required before a real production launch: deploy to an owner-controlled Linux server and domain, configure unique production secrets, exercise browser workflows for each role, and rehearse encrypted off-server backup restoration. Passing CI is not a substitute for those environment-specific checks.
