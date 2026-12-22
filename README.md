# HealthLocker

HealthLocker is a digital health identity and consent-controlled medical record platform.

## Stack

- React, TypeScript, Vite, Tailwind CSS
- Spring Boot, Spring Security, Spring Data JPA
- PostgreSQL / H2 development database
- JWT authentication and BCrypt passwords
- Docker Compose

## Run locally

### Frontend

```powershell
cd frontend
npm install
npm run dev
```

Open http://localhost:5173.

### Backend

```powershell
cd backend
..\tools\apache-maven-3.9.9\bin\mvn.cmd spring-boot:run
```

Open http://localhost:8080/actuator/health.

### Docker

```powershell
docker compose up --build
```

Frontend: http://localhost:5173  
Backend: http://localhost:8080  
PostgreSQL: localhost:5432

## Core API

- `POST /api/v1/auth/register`
- `POST /api/v1/auth/login`
- `GET /api/v1/patients/me`
- `GET /api/v1/patients/me/dashboard`
- `POST /api/v1/records`
- `GET /api/v1/records`
- `POST /api/v1/consents`
- `GET /api/v1/consents/pending`
- `POST /api/v1/consents/{id}/{approve|reject|revoke}`
- `POST /api/v1/emergency/qr`
- `POST /api/v1/emergency/identify`
- `GET /api/v1/audit/me`

## Test

```powershell
cd frontend
npm run build

cd ..\backend
..\tools\apache-maven-3.9.9\bin\mvn.cmd test
```

The H2 profile is for local development. AWS S3, SMS, email, ABHA/FHIR and WebAuthn integrations are isolated adapter points and are not represented as production integrations.
