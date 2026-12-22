# Database Schema

Initial entities include users, patient_profiles, medical_records, consent_requests, emergency_tokens and audit_logs. The production schema is managed with Flyway migrations. UUIDs are used for primary keys and foreign keys enforce ownership relationships.
