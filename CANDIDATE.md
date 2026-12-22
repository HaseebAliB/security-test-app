# Security Engineer — 30-minute practical exercise

## Scenario
You are reviewing a small HR application used by two companies. Each company manages its own employee and salary information. The application is already running and contains synthetic data.

Your task is to assess the security implementation, demonstrate a concrete issue, and make or describe a safe correction.

## Suggested timing
- **0–5 minutes — Understand:** Explain how authentication, authorization, roles, and tenant identity are represented in the application.
- **5–12 minutes — Investigate:** Use the provided accounts and APIs to investigate whether one company can access another company's employee or salary information. Demonstrate any issue you find.
- **12–22 minutes — Remediate:** Make a code change or clearly guide the interviewer through the exact change. Preserve legitimate access.
- **22–27 minutes — Verify:** Demonstrate that the original access attempt is blocked while same-tenant access still works.
- **27–30 minutes — New scenario:** Explain how you would secure a scheduled payroll job that processes records for multiple tenants without an interactive user session.

## Questions to consider
1. What establishes the identity of the caller, and what does a valid JWT prove?
2. Where does the tenant identifier come from? Can the client choose it?
3. Is authorization checked for the specific employee record, or only for the endpoint?
4. How should background processing establish and enforce tenant scope?
5. What should be logged for security investigations?

## Demo accounts
| Username | Password | Company / role |
|---|---|---|
| ahmed | AhmedLab!2026 | Company A — HR Manager |
| bilal | BilalLab!2026 | Company B — HR Manager |
| admin | AdminLab!2026 | Global administrator |

## APIs
Open Swagger UI at `/swagger-ui/index.html`. Obtain a JWT from `POST /api/auth/login`, then use Swagger's **Authorize** control with `Bearer <token>`.

## Deliverables
- Demonstrate at least one security weakness with an API request.
- Explain its root cause and impact.
- Implement or describe a concrete server-side remediation.
- Demonstrate both denied unauthorized access and successful legitimate access.
- Briefly describe remaining risks.

You may use IDE assistance and documentation. You must be able to explain and defend every change you make. Do not use real personal data or attempt to access systems outside this lab.
