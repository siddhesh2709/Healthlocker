CREATE TABLE users (
 id UUID PRIMARY KEY,
 email VARCHAR(255) NOT NULL UNIQUE,
 password_hash VARCHAR(255) NOT NULL,
 full_name VARCHAR(255) NOT NULL,
 role VARCHAR(40) NOT NULL,
 suspended BOOLEAN NOT NULL DEFAULT FALSE,
 created_at TIMESTAMP NOT NULL
);

CREATE TABLE patient_profiles (
 id UUID PRIMARY KEY,
 user_id UUID NOT NULL UNIQUE REFERENCES users(id),
 health_locker_id VARCHAR(64) NOT NULL UNIQUE,
 blood_group VARCHAR(10),
 emergency_contact_name VARCHAR(255),
 emergency_contact_phone VARCHAR(30),
 emergency_profile_active BOOLEAN NOT NULL DEFAULT TRUE,
 created_at TIMESTAMP NOT NULL
);

CREATE TABLE medical_records (
 id UUID PRIMARY KEY,
 patient_id UUID NOT NULL REFERENCES patient_profiles(id),
 created_by UUID NOT NULL REFERENCES users(id),
 title VARCHAR(255) NOT NULL,
 category VARCHAR(100) NOT NULL,
 organization_name VARCHAR(255),
 doctor_name VARCHAR(255),
 storage_key VARCHAR(500),
 verification_state VARCHAR(40) NOT NULL,
 record_date TIMESTAMP,
 created_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_medical_records_patient ON medical_records(patient_id);

CREATE TABLE consent_requests (
 id UUID PRIMARY KEY,
 patient_id UUID NOT NULL REFERENCES patient_profiles(id),
 requester_id UUID NOT NULL REFERENCES users(id),
 purpose VARCHAR(255) NOT NULL,
 record_categories VARCHAR(500),
 status VARCHAR(30) NOT NULL,
 expires_at TIMESTAMP,
 created_at TIMESTAMP NOT NULL
);
