# Security Assessment Lab

A deliberately small Spring Boot HR application for a **30-minute, supervised security-engineering interview**. It contains synthetic data for two tenants and intentionally incomplete security controls.

> **Safety:** This is intentionally vulnerable training software. Run it only in a disposable, isolated environment. Never expose it to real employee data, production networks, or public users. Use fake credentials only.

## Stack
- Java 21, Spring Boot 3.4, Spring Security OAuth2 Resource Server / signed JWT
- H2 in-memory database with deterministic seed data
- JDBC, Swagger UI, Docker

## Run locally
```bash
mvn spring-boot:run
```
Or:
```bash
docker compose up --build
```

Application: http://localhost:8080  
Swagger UI: http://localhost:8080/swagger-ui/index.html

## Demo accounts
| Username | Password | Tenant | Role |
|---|---|---|---|
| ahmed | AhmedLab!2026 | company-a | HR_MANAGER |
| bilal | BilalLab!2026 | company-b | HR_MANAGER |
| admin | AdminLab!2026 | global | SUPER_ADMIN |

These are disposable demo credentials, not real secrets. The demo signing key is embedded for local assessment only and must never be reused outside this lab.

## Get a token
```bash
curl -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" -d "{\"username\":\"ahmed\",\"password\":\"AhmedLab!2026\"}"
```
Copy the returned `token` and call an API:
```bash
curl -H "Authorization: Bearer <TOKEN>" http://localhost:8080/api/employees
```

## Useful endpoints
- `POST /api/auth/login` — issue a short-lived demo JWT
- `GET /api/me` — authenticated identity and authorities
- `GET /api/employees` — employee list
- `GET /api/employees/{id}` — employee details
- `GET /api/employees/{id}/salary` — salary details
- `GET /api/admin/employees` — administrative listing
- `GET /api/payroll/preview` — payroll job preview

## Candidate exercise
Read [CANDIDATE.md](CANDIDATE.md). The candidate-facing brief intentionally does not identify the seeded weaknesses.

## Assessment operator
Keep the interviewer rubric and any hidden exploit/evaluation tests outside the candidate workspace. This repository is the candidate's working copy; do not expose your reference solution or scoring key.

## Reset
The database is in-memory and is recreated when the application restarts.

## Hosting note
For a short interview, deploy as a private/restricted service where possible. This app uses synthetic records only. Do not publish this deliberately vulnerable service to an unrestricted public URL. If using Render, restrict access at the platform layer or place it behind an access gate, and stop the service after the interview.
