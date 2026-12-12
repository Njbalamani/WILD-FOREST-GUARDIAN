# Security

## Implemented controls (code-observed)
- **Authentication**: JWT bearer tokens (`/api/auth/login`, `JwtService`, `JwtAuthenticationFilter`).
- **Authorization**: stateless Spring Security config + role-based route restrictions; admin/auditor UI guards.
- **Password hashing**: BCrypt (`PasswordEncoder`).
- **CORS**: configured allowed origins/methods/headers via properties.
- **Security headers**: frame deny, content-type options, no-referrer policy.
- **Upload handling**: multipart size limits in config; storage path controlled by `WFG_STORAGE_DIR`.
- **Sensitive data handling**: observation location masking for sensitive species / non-privileged roles.
- **Audit logging**: audit records for system/user actions.

## Configuration safety
- `.env.example` contains placeholders only.
- `application.yml` reads secrets/passwords from environment variables.
- Do not commit `.env`, tokens, DB credentials, or private wildlife location datasets.

## Known risks / limitations
- Demo seed can create default users when enabled on an empty DB; disable/change passwords outside local demo.
- No automated security test suite or dependency scanning configured.
- Redis is configured but not used as an auth/session security control.
- AI service has no auth layer (assumed internal/local in demo).

## Reporting
See root [SECURITY.md](../../SECURITY.md).

