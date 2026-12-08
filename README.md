# FixLoop

Smart product repair and lifespan management. Java 17, Spring Boot 3, MySQL 8, Flyway, JWT.

Customers register products and track warranties, request repairs, approve estimates and rate technicians.
Technicians quote and complete jobs. Admins assign work, manage technicians and see analytics.
A rule-based engine says "repair or replace", and a daily job warns about warranties that are about to end.

## Architecture

```
Java Swing Desktop UI (Auth, Customer, Technician, Admin panels — com.fixloop.ui)
   | HTTP/JSON + JWT
Spring Boot
   JwtAuthFilter -> Controller -> Service -> Repository -> MySQL (Flyway migrations)
   Scheduler (warranty alerts)   File storage (invoices)   SMTP (password reset)   Gemini AI
```

Packages: `ui` (Java Swing desktop frontend), `controller` (HTTP), `service` (business rules), `repository` (database), `entity` (tables),
`dto` (request/response shapes), `security` (JWT, rate limiting), `exception` (one error format), `config`.

## Run it locally (dev profile)

1. MySQL: `CREATE DATABASE fixloop CHARACTER SET utf8mb4;`
   (If you used the earlier starter, drop the old database first so Flyway can create the schema.)
2. Set your password: create a file named `.env` next to `pom.xml` containing `DB_PASSWORD=your_mysql_password`
   (and `DB_USERNAME=...` if it is not `root`, plus optional `GEMINI_API_KEY=...` to enable AI invoice scanning and repair triage).
3. Double-click `FixLoop.lnk` (or run `.\run.cmd`) in the repository root — this opens the FixLoop desktop splash screen, starts the packaged backend on port 8080, and opens the Swing desktop application without a console window. (Use `.\run.cmd -Dev` to run via `mvn spring-boot:run`.)
4. Sign in with your `ADMIN_EMAIL` / `ADMIN_PASSWORD` from `.env` (or sign up as a new customer; admin creates technician accounts inside the Admin panel).
5. API docs: http://localhost:8080/swagger-ui.html

Run the tests with `mvn test`.

## Run it like production (Docker)

```
cp .env.example .env        # then fill in every value
docker compose up --build
```

Open http://localhost:8080 and sign in with ADMIN_EMAIL / ADMIN_PASSWORD from your `.env`.
Demo accounts do not exist in this mode. Generate JWT_SECRET with `openssl rand -base64 48`.

## Production checklist

- Put it behind HTTPS (Caddy, Nginx or your cloud load balancer). The app trusts `X-Forwarded-*` headers in the prod profile.
- Use a managed MySQL with automatic backups, or schedule `mysqldump`. Back up the `uploads` volume too.
- Use a MySQL user that owns only the `fixloop` database, never `root`.
- Never commit `.env`. Keep secrets in your host's secret store.
- Change the schema only with new Flyway files: `V2__add_something.sql`, `V3__...`. Never edit `V1`.
- The login rate limiter is in memory. If you run several servers, move it to Redis.

## API summary

| Area | Endpoints |
|---|---|
| Auth | `POST /api/auth/register`, `/login`, `/refresh`, `/forgot-password`, `/reset-password` |
| Me | `GET/PUT /api/me`, `PUT /api/me/skills`, `PUT /api/me/password` |
| Products (customer) | `GET/POST /api/products`, `PUT/DELETE /api/products/{id}`, `GET .../recommendation?cost=`, `POST/GET .../invoice` |
| Repairs | `GET /api/repairs`, `POST /api/repairs`, `PUT /api/repairs/{id}/assign` `reject` `estimate` `approve` `cancel` `start` `complete`, `POST .../feedback` |
| Notifications | `GET /api/notifications`, `POST /api/notifications/read-all` |
| AI (Gemini) | `POST /api/ai/extract-invoice` (PDF/image auto-fill), `POST /api/ai/diagnose` (repair triage) |
| Admin | `GET /api/admin/analytics`, `GET/POST /api/admin/technicians`, `PUT /api/admin/technicians/{userId}/block`, `GET /api/admin/customers`, `PUT /api/admin/customers/{userId}/block` |

Repair flow: REQUESTED -> ASSIGNED -> ESTIMATE_SENT -> APPROVED -> IN_PROGRESS -> COMPLETED
(a technician can send an assigned job back to REQUESTED; a customer or admin can cancel before work starts).

## Not built yet

- Email verification on sign-up
- Email notifications (alerts are in-app only; password reset uses SMTP)
- PDF repair receipts
- Integration tests against a real MySQL (Testcontainers)
