# Changelog

## [Unreleased]

### Added
- Added the full DelverLab REST API covering Definitions (`/api/v1/templates`, `/api/v1/variables`, `/api/v1/schemas`, `/api/v1/builds`), Design (`/api/v1/experiments`, `/api/v1/designs`, recursive value cascade, locking, activation), deterministic Plan Engine (`/api/v1/plans/preview`, SplitMix64), and Execution (`/api/v1/participants`, `/api/v1/devices`, `/api/v1/sessions` with balanced condition assignment, idempotent ingestion and SSE live status, `/api/v1/files` with local SHA-256 verified blob storage, and `/api/v1/exports` for JSON/CSV/ZIP), backed by Flyway migrations, PostgreSQL immutability triggers, RFC 9457 `ProblemDetail` errors, and OpenAPI/Swagger UI documentation.

## [0.1.0] - 2026-11-18

### Added
- Added a server container and separate liveness and database-aware readiness probes for self-hosted installations.