# Production deployment

This deployment runs PostgreSQL and the Spring Boot API on a private Docker network and puts Caddy in front of the API for automatic HTTPS certificates and renewal.

## Requirements

- A Linux server with Docker Engine and the Docker Compose plugin.
- A domain whose DNS A/AAAA records point to the server.
- Inbound TCP ports 80 and 443 allowed by the server firewall.
- A secure method to store and back up the production environment file.

## Configure

1. Clone the repository onto the server.
2. Copy the production template: `cp .env.production.example .env.production`.
3. Set a long, unique database password.
4. Generate a unique JWT key with `openssl rand -base64 48` and set it as `JWT_SECRET`.
5. Set `DOMAIN` and `ACME_EMAIL` to values you control.
6. Restrict the environment file: `chmod 600 .env.production`.
7. Confirm the DNS records resolve to the server before starting Caddy.

Do not commit `.env.production`, share it in support requests, or reuse the example values.

## Start and operate

Run from the repository directory:

```bash
docker compose --env-file .env.production -f docker-compose.production.yml up -d --build
docker compose --env-file .env.production -f docker-compose.production.yml ps
docker compose --env-file .env.production -f docker-compose.production.yml logs -f api caddy
```

The application is served at `https://DOMAIN/`. The API is available under `https://DOMAIN/api/v1`. PostgreSQL is not published to the host and the API port is only exposed to the internal Compose network.

The production Spring profile disables Swagger/OpenAPI endpoints and limits Actuator exposure to a detail-free health endpoint. Caddy terminates TLS and adds baseline browser security headers. The database and application containers restart unless stopped.

## Backups and recovery

Back up the PostgreSQL database regularly and store backups encrypted, off-server, and access-controlled. A basic logical backup command is:

```bash
docker compose --env-file .env.production -f docker-compose.production.yml exec -T db sh -c 'pg_dump -U "$POSTGRES_USER" "$POSTGRES_DB"' > enterprise-management-$(date +%F).sql
```

Protect the resulting dump as sensitive data. Define a retention policy and periodically perform a restore rehearsal in an isolated environment; an untested backup is not a verified recovery plan.

Preserve the named volumes `postgres_data`, `caddy_data`, and `caddy_config` when recreating containers. Do not run `docker compose down -v` on a production installation.

## Before opening access

- Create the first trusted administrator using the documented controlled provisioning procedure; never make public registration grant ADMIN or HR_MANAGER.
- Confirm that the JWT secret and database password are unique production values.
- Configure server firewall, SSH access, patching, monitoring, alerting and backup retention.
- Decide how user registration is controlled for the organization. The application currently assigns EMPLOYEE to public registrations.
- Review privacy, data-retention and employment-record obligations for the deployment jurisdiction.
- Complete browser-based role testing, load testing, restore rehearsal and a security review before treating the service as production-approved.

This configuration provides a deployment foundation, not managed hosting or a guarantee of production security. The server owner remains responsible for infrastructure, secrets, backups, monitoring and operational access.
