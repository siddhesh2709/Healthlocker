# HealthLocker Project Audit

**Reviewed:** 2026-12-30
**Scope:** Current repository source, configuration, migrations, tests, and existing documentation.

## Executive summary

HealthLocker is a runnable development prototype built with React, TypeScript, Vite, Spring Boot, and JPA. The frontend production build succeeds and the backend suite has six passing tests. Public registration creates patient accounts only. The patient Medical Locker now uploads and stores files in a private local directory and supports owner-only retrieval/deletion; provider access remains unavailable until consent enforcement is implemented. The project is **not ready for real patient data or production use**: several user-facing portals are static mockups, local file storage lacks production protections, and important consent guarantees described in the documentation are not enforced by the backend.

## Feature status

| Area | Status | Evidence |
|---|---|---|
| Local development setup | COMPLETE for development | H2-backed Spring Boot and Vite instructions in `README.md`; Compose PostgreSQL setup is also present. |
| Authentication | PARTIALLY COMPLETE | Registration and password-hashed login issue signed JWTs (`backend/src/main/java/com/healthlocker/api/AuthController.java`). Public registration now creates patients only. Email/mobile verification, recovery, rate limiting, MFA, refresh-token rotation, provider verification, and server-side logout/revocation are absent. |
| Patient identity/profile | PARTIALLY COMPLETE | A patient profile and unique HealthLocker ID are created on registration; profile read/update endpoints exist. Identity verification is not implemented, and dashboard/profile UI includes hardcoded data. |
| Medical locker | PARTIALLY COMPLETE | Patient upload, list/filter/sort, preview/download, and delete work through owner-checked APIs and private local file storage. Uploads are marked patient-submitted, not verified. There is no malware scanning, encrypted-at-rest storage, cloud adapter, or versioning. |
| Medical history/timeline | PARTIALLY COMPLETE | The patient overview lists recent API-backed records; a dedicated timeline API and chronological clinical view are not implemented. |
| Doctor and hospital workflows | NOT IMPLEMENTED | Roles and portal routes exist, but no doctor/hospital entities, verification, staff management, or functional provider dashboards. |
| Consent and record sharing | PARTIALLY COMPLETE | Consent rows can be created and their status changed. Expiry and record-category scope are not enforced by record access; notifications and access-request review are absent. |
| Emergency identification | PARTIALLY COMPLETE | Patient QR credentials use random values and store a SHA-256 hash; identify requires an emergency-responder role. The UI is static, the supplied emergency reason is ignored, patient emergency activation is not checked, and the reported 30-minute access window is not enforced. |
| Audit | PARTIALLY COMPLETE | Emergency QR generation and successful identification are logged. Login attempts, record access, consent actions, denials, and most profile changes are not logged. |
| Notifications | NOT IMPLEMENTED | UI placeholders only; no notification persistence, email, or SMS adapter. |
| PostgreSQL | PARTIALLY COMPLETE | Compose and Flyway migrations exist. No PostgreSQL integration test, backup/restore procedure, or production operational setup is present. |
| Frontend tests | NOT IMPLEMENTED | No frontend test script or component tests are configured. |
| Backend tests | PARTIALLY COMPLETE | Six Spring Boot integration tests cover registration/login, patient profile access/update, public role assignment, and record upload/content/filter/delete/ownership; critical consent cases are untested. |
| External standards/integrations | NOT IMPLEMENTED | No working S3, ABHA/ABDM, FHIR, email/SMS, WebAuthn, or passkey integration. |
| Mobile, CI/CD, monitoring | NOT IMPLEMENTED | No mobile app or repository CI workflow is present. |

## High-priority findings

### 1. Public registration role escalation

**Mitigated in the first implementation milestone.** Registration no longer accepts a role, always creates a patient profile, and the frontend no longer exposes provider role selection. A regression test submits a `DOCTOR` role and asserts that registration still returns `PATIENT`.

There is still no provider or organization verification workflow, so verified provider account provisioning remains unimplemented.

**Status:** Public self-assignment blocked; provider verification remains high priority.

### 2. Record access is not consent-controlled

Record reads are now restricted to the owning patient; provider access is intentionally unavailable until an approved, active consent or emergency authorization is enforced. `PatientController.summary` still returns limited patient information based only on role. Consent state is not consulted by record endpoints.

**Impact:** provider sharing is not functional, and summary access is not consent-controlled. Do not enable provider data access until the full server-side checks exist.

**Status:** Cross-patient record reads blocked; consent-controlled provider sharing remains critical.

### 3. Controllers serialize persistence entities

Consent endpoints still return JPA entities directly. Their relationships expose `UserAccount` entities, which have a public `getPasswordHash()` accessor. Record endpoints now return an explicit metadata DTO without nested account data or storage keys.

**Impact:** consent responses may serialize password hashes and unnecessary nested account data.

**Priority:** Critical; convert consent responses to explicit DTOs.

### 4. Consent lifecycle is incomplete

Consent creation accepts arbitrary patient IDs and expiry values. Approval/rejection/revocation updates status, but transitions and expiry are not validated. No record read checks status, expiry, category, or revocation; no download permission exists.

**Impact:** the UI and documentation imply a security boundary that is not implemented.

**Priority:** Critical before enabling provider access.

### 5. Emergency workflow does not enforce its stated access conditions

`EmergencyController.identify` checks role, token hash, revocation, and token expiry, but does not check `emergencyProfileActive` or use the supplied reason. The response includes `accessExpiresMinutes: 30`, but no 30-minute grant is persisted or enforced. There is no API to revoke a token.

**Impact:** the returned duration is informational only; it is not an authorization boundary.

**Priority:** High; do not treat this as a clinical emergency-access system.

### 6. Frontend contains hardcoded personal-health examples and nonfunctional workflows

The patient Medical Locker and recent-record overview use the API, but consent rows, emergency details, provider metrics, and the emergency resolution result remain hardcoded in `frontend/src/App.tsx`. Several navigation actions only switch labels or show placeholders; notification preferences are stored in browser local storage and do not send notifications.

**Impact:** screens can appear to show real activity while disconnected from backend state. Keep synthetic data clearly labelled and do not use it as evidence that workflows work.

**Priority:** High for correctness and user trust.

### 7. Authentication/session protections are incomplete

JWTs are stored in browser local storage and have a fixed 60-minute expiry, with no refresh/revocation mechanism. Login has no rate limiting or brute-force protection. The local profile uses a development fallback JWT secret. `JwtAuthenticationFilter` catches every exception silently.

**Impact:** tokens cannot be revoked server-side, browser script compromise can expose tokens, and authentication failures are difficult to diagnose. Current settings are development-only.

**Priority:** High before production.

## Database and architecture notes

- JPA entities use UUID primary keys and several ownership foreign keys. H2 uses Hibernate `ddl-auto=update`; PostgreSQL uses Flyway with `ddl-auto=validate`.
- Migrations currently define users, patient profiles, medical-record metadata, consent requests, emergency tokens, and audit rows. There are no doctor, hospital, staff, notification, verification, or refresh-token tables.
- No migration rollback, backup, restore, retention, or deletion policy is documented.
- The Compose deployment keeps PostgreSQL data in a named volume and exposes the frontend to the LAN, while binding the backend to localhost. It is documented for trusted local networks, not public deployment.
- Existing architecture/security/consent/emergency documents describe intended controls that are not all implemented. They should be treated as design notes until verified against code.

## Validation performed

- `cd frontend; npm run build` — passed (TypeScript check and Vite production build).
- `cd backend; .\mvnw.cmd test` — passed (6 tests, 0 failures), including public-role assignment and patient record upload/content/filter/delete/ownership checks.
- Source inspection covered the React app, Spring controllers, entities/repositories, security configuration, migrations, build/deployment configuration, and existing documentation.
- No real patient information or production credentials were used.

## Recommended implementation order

1. Convert consent responses to DTOs and implement/test the complete consent lifecycle.
2. Add verified provider provisioning; only then enable provider record reads through approved consent and emergency rules.
3. Harden local document storage and add malware scanning, encryption, and backup/retention controls before handling anything beyond synthetic demo data.
4. Replace hardcoded portal data with API-backed loading, empty, success, and error states.
5. Add notifications, audit coverage, and authentication hardening.
6. Add PostgreSQL, frontend, security, and end-to-end test coverage; then address deployment/mobile integrations.

## Usage warning

This repository is suitable for local development with synthetic data only. Do not store or process real patient records until authorization, consent enforcement, storage, auditing, and operational security are implemented and independently reviewed.
