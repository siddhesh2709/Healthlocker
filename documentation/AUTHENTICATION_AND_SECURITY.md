# Authentication and Security

Passwords are BCrypt-hashed. JWT access tokens are signed with an application secret and include user identity and role. CORS is restricted to the development frontend origin. Sensitive endpoints require authentication and role/resource checks must be enforced in services/controllers.
