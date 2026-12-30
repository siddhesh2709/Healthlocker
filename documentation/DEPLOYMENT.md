# Deployment

## Local development on one computer

Use the repository README instructions: run Spring Boot with the Maven wrapper, then run Vite in `frontend`. The default Spring profile uses file-backed H2 at `backend/data/healthlocker`, so accounts persist across backend restarts on that host. Uploaded medical files are stored separately under `backend/data/medical-records` by default; keep this directory private and backed up with the database if retaining local demo data.

## Shared local-network demonstration

Docker Compose starts PostgreSQL, the backend, and the Nginx-served frontend. Copy `.env.example` to `.env`, replace both values with unique private random secrets, and start with `docker compose up --build`. Only the frontend is published to the LAN; use this only on a trusted network. Preserve the named database and medical-document volumes when stopping services; do not use `docker compose down -v` if the data must persist.

## Production status

The current configuration is not production-ready. It lacks private S3 storage, HTTPS/proxy configuration, provider verification, complete consent enforcement, comprehensive audit controls, backups/restore, monitoring, CI/CD, and an operational secret/key-management plan. Do not expose the development setup to the public internet or use real patient information.
