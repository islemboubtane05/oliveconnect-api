# OliveConnect — How to Run and Test Everything

This guide explains how to configure, run, inspect, and test the **OliveConnect** platform (Spring Boot API, static multi-page frontend, local Docker MongoDB, and MongoDB Atlas).

---

## 1. Prerequisites

- **Java 21** (for running Maven locally)
- **Docker & Docker Compose** (for the containerized stack and local MongoDB integration tests)
- **`.env` file** at the repository root (never committed to Git). Required variables:
  - `MONGODB_URI` — MongoDB Atlas connection string (`mongodb+srv://...`) or local MongoDB URI.
  - `JWT_SECRET` — Secret key (at least 32 characters) used to sign JWT tokens.
  - `SPRING_PROFILES_ACTIVE` — Set to `seed` on first boot to populate sample data, or leave empty / `default` afterwards.

> **Important (MongoDB Atlas):** Ensure your Atlas cluster has Network Access configured for your IP (or `0.0.0.0/0` for development) and that the database user credentials in `MONGODB_URI` are valid.

---

## 2. Running the Full Stack (Docker Compose)

Docker Compose starts three main services plus a one-shot replica-set initializer:

| Service | Container Name | Port | Purpose |
| :--- | :--- | :--- | :--- |
| `frontend` | `oliveconnect-front-3080` | `http://localhost:3080` | Nginx serving `frontend/*.html` and proxying `/api/*` to `api:8092` |
| `api` | `oliveconnect-api-8092` | `http://localhost:8092` | Spring Boot 4.1.3 REST API (connects to `MONGODB_URI` from `.env`) |
| `mongodb` | `oliveconnect-db-8092` | `localhost:27018` | Local MongoDB 9.0 (`rs0`), used for local fallback and `*IT` tests |

### Common Docker Commands (PowerShell)

```powershell
# Start everything (rebuild images if code changed)
docker compose up --build -d

# Check running containers
docker compose ps

# Follow API logs (check Atlas connection and SeedDataLoader)
docker compose logs -f api

# Stop and remove containers + network (keeps volumes)
docker compose down

# Stop and also wipe local MongoDB volume (does NOT affect Atlas)
docker compose down -v
```

---

## 3. Running the API Locally Without Docker (Maven)

If you want to run the Spring Boot API directly on your host machine (e.g. for fast iteration):

```powershell
# 1. Stop the Docker API container so port 8092 is free
docker compose stop api

# 2. Load environment variables from .env into the current PowerShell session
Get-Content .env | ForEach-Object {
  if ($_ -match '^\s*([^#][^=]+)=(.*)$') {
    [Environment]::SetEnvironmentVariable($matches[1].Trim(), $matches[2].Trim(), 'Process')
  }
}

# 3. Run the API with the seed profile
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=seed"
```

---

## 4. Running Automated Tests

The test suite is split into **offline unit/MockMvc tests** (`*Test.java`) and **MongoDB integration tests** (`*IT.java`).

### 4.1 Offline Unit & Controller Tests (`43` tests)
Does **not** require MongoDB or Atlas:
```powershell
.\mvnw.cmd clean test
```

### 4.2 MongoDB Integration Tests (`3` tests)
Runs `SeedDataLoaderIT` and `KpiAggregationIT` against the local Docker MongoDB database (`oliveconnect_test` on `localhost:27018`), **never** against Atlas. Make sure the `mongodb` container is up first:
```powershell
docker compose up -d mongodb mongo-init-replica
.\mvnw.cmd test "-Dtest=*IT"
```

### 4.3 Run Everything (Unit + Integration)
```powershell
.\mvnw.cmd clean verify
```

---

## 5. Testing Connectivity & API Endpoints

You can test the live API through the frontend Nginx proxy (`http://localhost:3080/api/...`) or directly (`http://localhost:8092/api/...`).

### 5.1 Quick PowerShell Smoke Test

```powershell
# 1. Health check
Invoke-RestMethod http://localhost:3080/api/health

# 2. Public endpoints (no login required)
Invoke-RestMethod http://localhost:3080/api/public/vergers

# 3. Login as Admin and call protected endpoints
$login = Invoke-RestMethod -Method Post -Uri "http://localhost:3080/api/auth/login" `
  -ContentType "application/json" `
  -Body '{"email":"admin@coop.tn","motDePasse":"Password123!"}'

$headers = @{ Authorization = "Bearer $($login.token)" }

# Current user profile
Invoke-RestMethod -Uri "http://localhost:3080/api/users/me" -Headers $headers

# KPI summary for 2023-11
Invoke-RestMethod -Uri "http://localhost:3080/api/kpis/summary?periode=2023-11" -Headers $headers
```

### 5.2 Seeded Test Accounts

All seeded accounts use the password **`Password123!`**:

| Email | Role | Primary Responsibilities |
| :--- | :--- | :--- |
| `ahmed@olive.tn` | `AGRICULTEUR` | Manage own orchards (`vergers`), submit harvest `declarations` |
| `sami@coop.tn` | `RESPONSABLE_COLLECTE` | Review/validate/reject harvest declarations, view KPIs |
| `ali@coop.tn` | `CHEF_EQUIPE` | View/update assigned harvest `tournees` |
| `karim@coop.tn` | `RESPONSABLE_LOGISTIQUE` | Manage `ressources` (vehicles/teams) and schedule `tournees` |
| `moez@coop.tn` | `RESPONSABLE_PRESSOIR` | Record olive press `receptions` and recalculate `kpis` |
| `admin@coop.tn` | `ADMINISTRATEUR` | Manage users/roles/statuses and monitor system |

For full REST scenarios, open [requests.http](requests.http) in VS Code (REST Client) or IntelliJ IDEA.

---

## 6. Testing the Web UI (Browser)

Open **`http://localhost:3080`** in your browser. Available pages:

| Page | URL | Purpose |
| :--- | :--- | :--- |
| Home | `http://localhost:3080/index.html` | Public overview and navigation |
| Login | `http://localhost:3080/login.html` | Sign in with any seeded account |
| Orchards | `http://localhost:3080/vergers.html` | Public & farmer orchard management |
| Declarations | `http://localhost:3080/declarations.html` | Harvest declarations & validation |
| Resources | `http://localhost:3080/ressources.html` | Trucks, equipment, and team resources |
| Tours | `http://localhost:3080/tournees.html` | Collection tour scheduling & status updates |
| Press | `http://localhost:3080/pressoir.html` | Olive press receptions & oil yield tracking |
| KPIs | `http://localhost:3080/kpis.html` | Cooperative KPI summaries & recalculation |
| Notifications | `http://localhost:3080/notifications.html` | Role/user notifications |
| Admin | `http://localhost:3080/admin.html` | User account administration |

---

## 7. Related Documentation

- [docs/README.md](docs/README.md) — Team documentation index
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) — System architecture, security, and MongoDB schema
- [docs/PROJECT_STRUCTURE.md](docs/PROJECT_STRUCTURE.md) — Folder and package breakdown
- [docs/TESTING_AND_RUNBOOK.md](docs/TESTING_AND_RUNBOOK.md) — Extended runbook and troubleshooting
