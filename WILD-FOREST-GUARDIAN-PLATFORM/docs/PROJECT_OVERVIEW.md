# Project Overview

## What it is
WILD-FOREST-GUARDIAN-PLATFORM is a role-based conservation management platform with:
- a Spring Boot REST API (`backend/`)
- a FastAPI analytics/AI service (`ai-service/`)
- a React dashboard (`frontend/`)

## Implemented domains
- Authentication and user management (JWT + RBAC)
- Forest regions, conservation zones, observation points (GeoJSON/PostGIS)
- Wildlife species, observations, camera traps
- Satellite/drone imagery metadata + analysis results
- Fire risk assessments and response actions
- Environmental metrics and vegetation anomaly checks
- Restoration projects/activities and field operations
- Conservation incidents, evidence, investigation notes
- Audit logging

## Current maturity
- Working demo with seeded synthetic data.
- No automated test suite in repository.
- AI endpoints are deterministic heuristics for demonstration; responses include limitation text.


