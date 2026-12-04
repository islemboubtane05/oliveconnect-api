# OliveConnect — Progress

Update after every step: tick the box, add the commit hash and one line of notes.

- [x] Step 0 — Baseline, tracking, Atlas-ready Mongo config, test guard — commit: `1425af4` — Atlas-ready `MONGODB_URI` fallback, `oliveconnect_test` config + Atlas guard, `README.md` stub, health & guard tests passing
- [x] Step 1 — Global exception handling — commit: `9efb00d` — `ApiError`, custom exceptions, `GlobalExceptionHandler`, `AuthService` duplicate email -> 409
- [x] Step 2 — JWT filter & method security — commit: `78eda18` — `JwtAuthFilter`, 401/403 JSON handlers, `@EnableMethodSecurity`, `GET /api/users/me`
- [x] Step 3 — User model alignment, profiles, admin accounts — commit: `b25a158` — `Role`/`StatutCompte`, `motDePasseHash`, profiles, `CurrentUserService`, `/api/admin/utilisateurs`
- [x] Step 4 — Seed loader + entities/indexes — commit: `cc11327` — All 11 enums, 7 domain entities with indexes/2dsphere, repositories, `SeedDataLoader` (`seed` profile)
- [x] Step 5 — Vergers & public map (F4) — commit: `d30d91e` — `PublicVergerController` (filters + `$near`), `VergerController` (CRUD + ownership + open declaration guard)
- [x] Step 6 — Declarations (F1) — commit: `9f47892` — `DeclarationCollecte` CRUD, state machine, zone queue (`URGENTE` first), `NotificationService`
- [x] Step 7 — Maturity report & notifications — commit: `7fbf047` — `POST /api/vergers/{id}/maturite`, `/api/notifications` (list, mark read, read-all)
- [x] Step 8 — Resources (F3) — commit: `6195204` — `RessourceController`/`Service`, `BENNE` capacity check, delete guard on `AFFECTEE`, calendar endpoint
- [x] Step 9 — Tournées — commit: `aca9efa` — `MongoConfig` (`MongoTransactionManager`), `TourneeController`/`Service` (plan, start, progress, finish, cancel)
- [x] Step 10 — Pressoir receptions — commit: `aabdb11` — `PressoirController`/`Service` (`findAndModify` atomic capacity decrement, duplicate & capacity guards)
- [x] Step 11 — KPIs / dashboard (F5) — commit: `32a1ffb` — `KpiController`/`Service` (`MongoTemplate` aggregations + summary)
- [x] Step 12 — Optional KPI cache — commit: `32a1ffb` — `POST /api/kpis/cache` upserts computed KPIs in `kpis`
- [x] Step 13 — Simulated external import — commit: `4302a64` — `ExternalImportService` (`@Scheduled` + `POST /api/admin/import`, Bean Validation conformity check)
- [x] Step 14 — Wrap-up (README, report notes) — commit: (pending) — Updated `README.md`, `requests.http`, `docs/DECISIONS.md`, `docs/REPORT_NOTES.md`, `./mvnw clean test` green

## Already done before Step 0

- Project setup + Docker Compose (local Mongo), health check — `516b869`
- MongoDB + JWT auth (register/login) — `6d2cf61`
