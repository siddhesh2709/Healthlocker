# Database Design

## Current relational model

The current JPA model and PostgreSQL migrations define:

- `users`: UUID, unique email, BCrypt password hash, name, role, suspended flag, and creation time.
- `patient_profiles`: one-to-one user relation, unique HealthLocker ID, blood group, emergency contact fields, and emergency-profile flag.
- `medical_records`: patient and creator relations, record metadata, storage key, verification state, and timestamps.
- `consent_requests`: patient and requester relations, purpose, category string, status, expiry, and creation time.
- `emergency_tokens`: patient relation, unique credential hash, expiry, creation time, and revoked flag.
- `audit_logs`: actor email, action, resource description, outcome, and timestamp.

UUID primary keys and several foreign keys/unique constraints are present. PostgreSQL migrations are under `backend/src/main/resources/db/migration`.

## Runtime schema behavior

- The default local H2 database is file-backed at `backend/data/healthlocker`; Hibernate updates its schema at startup and Flyway is disabled.
- The PostgreSQL profile enables Flyway and validates the schema with Hibernate.
- Existing user data should not be deleted or reset during future migrations.

## Missing model areas

There are no persisted doctor, hospital, staff, verification, notification, record-version, access-request, consent-record association, refresh-token/session, or data-retention entities. `record_categories` is stored as a string rather than a normalized association. Audit rows do not contain request metadata or a tamper-evident mechanism.

## Required follow-up

Before production, define migrations and rollback/backup procedures, model provider verification and organization membership, and normalize document/consent scope. Do not store document bytes in the database; a future private storage adapter should store object keys with authorization checks.
