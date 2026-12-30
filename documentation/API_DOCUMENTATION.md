# API Documentation

The backend exposes versioned REST endpoints under `/api/v1`. Except for registration, login, and explicitly permitted development/health routes, requests require an `Authorization: Bearer <token>` header.

## Authentication

| Method | Path | Behavior |
|---|---|---|
| POST | `/api/v1/auth/register` | Accepts `email`, `password`, and `fullName`; always creates a `PATIENT` account. Provider onboarding is not implemented. |
| POST | `/api/v1/auth/login` | Accepts `email` and `password`; returns a signed access token and account summary. |

## Account and patient

| Method | Path | Behavior |
|---|---|---|
| GET | `/api/v1/account/me` | Read the authenticated account profile. |
| PUT | `/api/v1/account/me` | Update the account display name. |
| GET | `/api/v1/patients/me` | Read the authenticated patient's profile. |
| PUT | `/api/v1/patients/me` | Update blood group and emergency contact fields. |
| GET | `/api/v1/patients/me/dashboard` | Read a basic patient dashboard summary. |
| GET | `/api/v1/patients/{id}/summary` | Read a limited patient summary for selected roles; consent/verification enforcement is incomplete. |

## Records, consent, emergency, and audit

| Method | Path | Behavior |
|---|---|---|
| POST | `/api/v1/records` | Patient-only multipart upload. Requires `file`, `title`, and `category`; optional fields are `organizationName`, `doctorName`, `documentDate` (ISO date), and `description`. Accepts PDF/JPG/JPEG/PNG up to 10 MB. New uploads are marked `PATIENT_UPLOADED`, not provider verified. |
| GET | `/api/v1/records` | List the authenticated patient's records. Optional query parameters: `q`, `category`, `from`, `to`, and `sort` (`newest` or `oldest`). |
| GET | `/api/v1/records/{id}` | Read an owned record by UUID; cross-patient/provider reads are denied until consent enforcement is implemented. |
| GET | `/api/v1/records/{id}/content` | Read an owned uploaded file inline; add `?download=true` for attachment download. |
| DELETE | `/api/v1/records/{id}` | Permanently delete an owned record and its uploaded file. |
| POST | `/api/v1/consents` | Create a consent request. |
| GET | `/api/v1/consents/pending` | List pending requests for the authenticated patient. |
| GET | `/api/v1/consents/history` | List consent history for the authenticated patient. |
| POST | `/api/v1/consents/{id}/{approve\|reject\|revoke}` | Change consent status; lifecycle enforcement is incomplete. |
| POST | `/api/v1/emergency/qr` | Generate an emergency credential for the authenticated patient. |
| POST | `/api/v1/emergency/identify` | Resolve an emergency credential for an emergency-responder role. |
| GET | `/api/v1/audit/me` | List audit events attributed to the authenticated user. |

## Current limitations

The endpoint list is based on the implemented controllers, not a claim that the workflows are complete. Uploaded files are stored in a private local directory (`healthlocker.storage.local-directory`, default `./data/medical-records`); cloud object storage, malware scanning, versioning, and encrypted-at-rest storage are not implemented. Record responses use a metadata DTO; consent responses still include persistence entities rather than a consistent public DTO schema. Pagination, OpenAPI/Swagger, verified provider onboarding, and consent-enforced record access are not implemented. Use synthetic data only.
