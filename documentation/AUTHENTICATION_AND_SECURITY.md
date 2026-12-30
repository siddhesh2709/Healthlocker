# Authentication and Security

## Implemented

- Passwords are BCrypt-hashed.
- Login returns an HMAC-signed JWT with a 60-minute expiry.
- Protected API requests use a bearer token; the backend loads the account and rejects suspended users.
- Public registration always creates a `PATIENT` account and patient profile. A caller-supplied role is not used.
- CORS allows the local Vite origin. The H2 console and error dispatch are enabled for development.

## Not implemented

- Email or phone verification, provider verification, password reset/recovery, rate limiting, brute-force protection, MFA, refresh-token rotation, or server-side token revocation.
- Provider access approval or patient-consent checks on record reads.
- A production-safe default-secret policy for the local H2 profile; configure a private `HEALTHLOCKER_JWT_SECRET` outside local development.

The browser stores the access token in local storage and logout only clears it from that browser. Do not treat this as a production session-management design. Do not use real patient information until provider authorization, consent enforcement, DTO-based responses, and deployment security have been completed and reviewed.
