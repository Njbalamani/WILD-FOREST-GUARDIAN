# Security Policy

## Supported version
The `main` branch is the active development line.

## Reporting a vulnerability
Do not open a public issue with exploit details. Report privately to the repository owner with:
- affected component and version/commit
- reproduction steps or proof of concept
- impact assessment

## Security notes for this project
- Never commit secrets (`.env`, JWT secrets, DB passwords, tokens). Use `.env.example` as a template.
- Demo seed passwords are for local development only; change them outside local demos.
- JWT secret must be at least 32 bytes and rotated for real deployments.
- Uploaded files are stored on disk; validate type/size and serve with least privilege.
- The AI endpoints are illustrative heuristics, not validated detection models; do not use for real-world safety-critical decisions.
- Protect sensitive wildlife/location data; apply role-based access and avoid exposing precise coordinates unnecessarily.
