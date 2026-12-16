# Application operations scripts

## Windows local setup

1. Install Docker Desktop with the WSL 2 backend and start Docker Desktop.
2. Open PowerShell in the repository folder.
3. Run:

    powershell -ExecutionPolicy Bypass -File .\scripts\start-local.ps1

The script creates a local .env file with random database and JWT secrets if one does not exist, validates Compose configuration, builds and starts the stack, and waits for the health endpoint. Open http://localhost:8080/ when it reports healthy.

Stop the local stack without deleting database data:

    powershell -ExecutionPolicy Bypass -File .\scripts\stop-local.ps1

Do not delete the PostgreSQL volume unless you intentionally want to erase local application data.

## Linux production deployment

Run these scripts from a cloned repository on the Linux production host.

### Deploy or update

Configure .env.production from .env.production.example, point DNS records at the server, allow inbound TCP ports 80 and 443, then run:

    chmod +x scripts/*.sh
    ./scripts/deploy-production.sh

The deploy script checks required tools, rejects obvious template placeholders, validates Compose configuration, then builds and starts the production stack.

### Database backup

    ./scripts/backup-production.sh

Backups are written to backups/ with restrictive local file permissions. Copy them to encrypted off-server storage and define a retention policy.

### Database restore

    ./scripts/restore-production.sh backups/enterprise-management-YYYYMMDDTHHMMSSZ.sql.gz

Restore is destructive: it drops and recreates the public schema after explicit confirmation. Use a verified backup and keep a separate pre-restore backup. Rehearse restores in an isolated environment, never against the live production database.

These scripts do not configure DNS, firewall, server patching, monitoring, off-site backup storage, or secret management.
