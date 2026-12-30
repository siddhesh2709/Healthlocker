# Implementation Progress

**Updated:** 2026-12-30

## Milestone 2 — Patient Medical Locker

**Status: Implemented and validated locally**

- Added private local file storage for PDF/JPG/JPEG/PNG uploads (10 MB maximum), generated storage keys, file metadata, and a PostgreSQL migration.
- Added patient-only multipart upload, owner-only content retrieval/download, search/category/date filtering, sorting, and deletion APIs. Uploads are labelled `PATIENT_UPLOADED`; they do not imply medical verification.
- Replaced the patient's mock medical-record list with an API-backed Medical Locker UI: upload form, drag-and-drop selection, filters, preview, download, delete confirmation, and loading/error/empty states.
- Replaced the patient overview's sample record rows with API-backed records and profile values.

### Validation

- `cd backend; .\mvnw.cmd test` — 6 tests passed, 0 failures.
- `cd frontend; npm run build` — TypeScript check and Vite production build passed.

### Remaining limitations

- Local filesystem storage is not encrypted at rest and has no malware scanning, cloud storage, versioning, or retention policy.
- Provider verification and consent-enforced provider access are not implemented; provider access remains denied.
- Consent and emergency screens still include static prototype content. The demo accounts from chat have not been seeded into the local database.

## Milestone 1 — Repository audit and registration hardening

**Status: Complete**

- Inspected the frontend, backend, persistence model/migrations, current tests, environment/deployment configuration, and existing documentation.
- Added `PROJECT_AUDIT.md` with verified feature status, security/data-boundary findings, validation results, and recommended next milestones.
- Restricted public registration to patient accounts. The backend ignores role assignment and creates the patient profile transactionally; the frontend no longer offers unverified provider roles.
- Changed record responses to a limited metadata DTO, restricted record creation and list access to patients, and made record reads owner-only until consent access is implemented.
- Updated authentication and API documentation to describe current behavior and limitations.

### Files changed or created in this milestone

- Changed `backend/src/main/java/com/healthlocker/api/AuthController.java`.
- Changed `backend/src/main/java/com/healthlocker/api/RecordController.java`.
- Changed `backend/src/test/java/com/healthlocker/HealthLockerApplicationTests.java`.
- Changed `frontend/src/App.tsx`.
- Changed `documentation/PROJECT_AUDIT.md`.
- Changed `documentation/AUTHENTICATION_AND_SECURITY.md`.
- Changed `documentation/API_DOCUMENTATION.md`.
- Added `documentation/ARCHITECTURE.md`.
- Added `documentation/DATABASE_DESIGN.md`.
- Added `documentation/SECURITY.md`.
- Added `documentation/DEPLOYMENT.md`.
- Added `documentation/IMPLEMENTATION_PROGRESS.md`.

The earlier `/error` security matcher fix is also present in `SecurityConfig.java`; it restores the intended HTTP status for authentication errors.

### Validation

- `cd backend; .\mvnw.cmd test` — 5 tests passed, 0 failures at the time of this milestone.
- `cd frontend; npm run build` — TypeScript check and Vite production build passed at the time of this milestone.

### Remaining limitations

- The demo accounts from chat have not been seeded into the local database.
- Provider verification and provider onboarding are not implemented.
- Records and consents still need DTO responses and complete ownership/consent enforcement.
- Provider dashboards and consent/emergency screens still contain hardcoded prototype content; the patient Medical Locker is now API-backed.
- Notifications, comprehensive audit coverage, and production security remain incomplete.

## Next milestone

Complete consent as an authorization boundary: use DTOs, enforce provider roles and request ownership, validate expiry and transitions, and add tests for cross-patient isolation and revocation. Keep provider record access denied until consent is actually enforced on every read.
