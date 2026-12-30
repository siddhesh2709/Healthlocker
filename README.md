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

## Shared setup for teammates on the same network

Run one shared instance on a host computer; teammates should connect to that instance rather than starting separate copies. This makes registration, login, and account data use the same PostgreSQL database.

On the host computer, with Docker Desktop running, create a local `.env` from the example and replace both values with unique random secrets. Keep `.env` private and do not commit it:

```powershell
Copy-Item .env.example .env
```

Then start the shared app:

```powershell
docker compose up --build
```

On the host, open http://localhost:5173. Find the host's LAN IPv4 address with `ipconfig`, then have teammates on the same trusted Wi-Fi/LAN open `http://<host-computer-LAN-IP>:5173`. Allow inbound TCP port 5173 through the host firewall if prompted. Each teammate should register their own account on this shared site, then use that account to log in from their device.

The PostgreSQL data is kept in a named Docker volume across restarts. Stop the app with `Ctrl+C` or `docker compose down`; do not add `-v` if you want to keep the data. PostgreSQL and the backend are bound to localhost; only the frontend is exposed to the LAN. Use this setup only on a trusted local network and do not expose it to the public internet.

If teammates run the app from their own clones instead, each clone has its own database and accounts; those accounts are not shared.

## Run locally for individual development

For one-computer development without Docker, start the H2 backend and Vite frontend using the commands above. This uses `backend/data/` on that computer and does not share accounts with other installations.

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
