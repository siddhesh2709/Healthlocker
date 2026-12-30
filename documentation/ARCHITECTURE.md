# Architecture

## Current system

HealthLocker is a modular monolith:

- **Frontend:** React, TypeScript, Vite, React Router, and a single main application module at `frontend/src/App.tsx`.
- **API:** Spring Boot REST controllers under `backend/src/main/java/com/healthlocker/api`.
- **Persistence:** Spring Data JPA entities/repositories. Local development uses file-backed H2; the Compose profile uses PostgreSQL and Flyway migrations.
- **Local API routing:** Vite proxies `/api` to port 8080. The Compose frontend uses Nginx to proxy `/api/` to the backend container.
- **Authentication:** Spring Security with stateless JWT bearer authentication.

## Implemented modules

The backend has controller/entity/repository code for accounts, patients, record metadata, consent requests, emergency tokens, and audit events. This is a package-level organization, not a fully separated service/domain architecture.

## Important boundaries and gaps

- Provider/hospital verification and organization membership are absent.
- Consent status does not authorize or deny record reads.
- Patient-uploaded documents use a private local filesystem adapter; cloud object storage, malware scanning, and encrypted-at-rest storage are not implemented.
- The patient Medical Locker uses record APIs for upload, listing, filtering, preview, download, and deletion. Other patient sharing/emergency screens and provider examples still contain placeholders.
- Persistence entities are returned by record and consent endpoints; explicit API DTO boundaries are still needed.
- H2 schema management uses Hibernate `ddl-auto=update`; PostgreSQL schema management uses Flyway with `ddl-auto=validate`.

Keep the modular-monolith approach. Mobile clients should call the same versioned REST API; no mobile-specific business rules should be added to the frontend.
