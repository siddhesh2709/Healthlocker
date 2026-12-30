# Security Status

## Implemented controls

- Passwords are stored as BCrypt hashes.
- Access tokens are signed JWTs with a configured 60-minute expiry.
- Suspended users are not authenticated by the JWT filter.
- Public registration creates patient accounts only; provider-role selection was removed.
- Record endpoints return a restricted metadata DTO and only permit the owning patient to read or create records. Provider access fails closed until consent enforcement exists.
- Emergency credentials are generated with `SecureRandom`; their token hash, rather than the raw credential, is stored.
- Compose keeps the PostgreSQL service off host-published ports and binds the backend host port to localhost.

## Known security gaps

- Patient-summary access is role-based rather than consent-based; provider record sharing is unavailable until a complete consent workflow is implemented.
- Consent controllers still return persistence entities; nested account data can include a password hash.
- No doctor/hospital verification, organization-level access controls, or provider activation workflow exists.
- Consent expiry, record scope, status transitions, and revocation are not enforced during record access.
- Emergency reason and the claimed 30-minute authorization window are not enforced; emergency-profile activation is not checked.
- No rate limiting, brute-force protection, password recovery, MFA, refresh-token rotation, or server-side logout/revocation exists.
- The browser stores JWTs in local storage. The local H2 profile has a development fallback JWT secret.
- Audit coverage is incomplete and does not provide tamper-evident storage.
- The frontend includes hardcoded synthetic health examples and must not be treated as a real record system.

## Safe-use rule

Use synthetic data only. Do not deploy publicly or process patient information until the data-boundary findings in `PROJECT_AUDIT.md` are fixed and security/privacy/legal reviews are complete. Development Compose instructions are for trusted local networks only.
