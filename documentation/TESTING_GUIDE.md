# Testing Guide

Run frontend `npm run build` and backend `mvn test`. Critical tests should cover cross-patient access, revoked consent, expired/revoked QR credentials, invalid uploads, signed URL authorisation and audit events. Testcontainers and a PostgreSQL test profile can be added for database-specific verification.
