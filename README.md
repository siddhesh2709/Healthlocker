# HealthLocker

HealthLocker is a digital health identity and consent-controlled medical record platform.

## Requirements

- Git
- Java 17 or newer
- Node.js 22.12 or newer
- Docker Desktop (optional, for PostgreSQL)

## Clone the project

```powershell
git clone https://github.com/siddhesh2709/Healthlocker.git
cd Healthlocker
```

## Run on one computer (development)

Start the backend in PowerShell window 1:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

The Maven wrapper downloads the required Maven version on first run. The default profile uses a local H2 database in `backend/data/`, so accounts persist across backend restarts on this computer.

Start the frontend in PowerShell window 2:

```powershell
cd frontend
npm ci
npm run dev
```

Open http://localhost:5173. The Vite development server proxies `/api` calls to the backend at http://localhost:8080.

Create an account from the registration screen, then use those credentials to sign in. Accounts are stored in that computer's local database; cloning the repository on another computer does not copy account data. Register a separate local account there, or configure a shared PostgreSQL server if accounts need to be shared between computers.

## Access the development app from another device on your network

Run both services on the host computer using the commands above. On the other device, open `http://<host-computer-LAN-IP>:5173` (find the host IP with `ipconfig`). Allow inbound port 5173 through the host firewall if prompted. The frontend proxies API requests to the backend on the host.

This is for trusted local development only; do not expose the development server to the public internet.

## Run with Docker Compose

With Docker Desktop running:

```powershell
docker compose up --build
```

Open http://localhost:5173. The application uses PostgreSQL in this mode. Stop containers with `Ctrl+C`, or run `docker compose down` in another terminal. The named database volume is retained when containers stop.

The Compose credentials are for local development only. Do not use them in a public deployment.

## Health and tests

- Backend health: http://localhost:8080/actuator/health
- Frontend production build: `cd frontend; npm ci; npm run build`
- Backend tests: `cd backend; .\mvnw.cmd test`

## Core API

- `POST /api/v1/auth/register`
- `POST /api/v1/auth/login`
- `GET /api/v1/account/me`
- `PUT /api/v1/account/me`
- `GET /api/v1/patients/me`
- `PUT /api/v1/patients/me`
- `GET /api/v1/patients/me/dashboard`
- `POST /api/v1/records`
- `GET /api/v1/records`
- `POST /api/v1/consents`
- `GET /api/v1/consents/pending`
- `POST /api/v1/consents/{id}/{approve|reject|revoke}`
- `POST /api/v1/emergency/qr`
- `POST /api/v1/emergency/identify`
- `GET /api/v1/audit/me`

The local H2 and Compose PostgreSQL profiles are development configurations. AWS S3, SMS, email, ABHA/FHIR and WebAuthn integrations are not represented as completed production integrations.
