# OliveConnect — Testing & Runbook

## 1. Running the Full Stack (Docker Compose)

```powershell
cd C:\Users\MSI\Desktop\java\project\oliveconnect-api
docker compose up --build -d
docker compose ps
```

- **Frontend UI**: http://localhost:3080/index.html
- **API Health**: http://localhost:8092/api/health
- **MongoDB**: `localhost:27018` (`oliveconnect_db`, replica set `rs0`)

To stop all containers:
```powershell
docker compose down
```

---

## 2. Viewing Container Logs

```powershell
# All services (live)
docker compose logs -f

# API only
docker compose logs -f api

# Frontend (Nginx) only
docker compose logs -f frontend

# MongoDB only
docker compose logs -f mongodb
```

---

## 3. Running Automated Tests

### Offline Unit & MockMvc Tests (43 tests, no database required)
```powershell
.\mvnw.cmd clean test
```

### MongoDB Integration Tests (3 tests, requires Docker Mongo on `localhost:27018`)
Targets `oliveconnect_test` only and aborts if an Atlas URI (`mongodb.net`) is detected:
```powershell
.\mvnw.cmd test "-Dtest=*IT"
```

---

## 4. Manual Walkthrough in the Browser

1. Open **http://localhost:3080/index.html** to view the public interactive map and test zone/variety/radius filters.
2. Open **http://localhost:3080/login.html** and sign in with any seeded account (password: `Password123!`):
   - **Agriculteur**: `ahmed@olive.tn`
   - **Resp. Collecte**: `sami@coop.tn`
   - **Chef d'équipe**: `ali@coop.tn`
   - **Resp. Logistique**: `karim@coop.tn`
   - **Resp. Pressoir**: `moez@coop.tn`
   - **Admin**: `admin@coop.tn`
3. Test each workflow across pages:
   - **Farmer**: `vergers.html` (create orchard, report maturity) → `declarations.html` (submit declaration).
   - **RC**: `declarations.html` (validate declaration) → `tournees.html` (plan tournée).
   - **Chef**: `tournees.html` (start → update progress → finish).
   - **Pressoir**: `pressoir.html` (record reception, verify capacity decreases).
   - **RC / Pressoir / Admin**: `kpis.html` (compute KPIs for `2023-11` or `2026-12`).
   - **Admin**: `admin.html` (activate pending users, create staff, trigger external import).

You can also run the full API scenario directly from [../requests.http](../requests.http) in IntelliJ IDEA or VS Code (REST Client).

---

## 5. Troubleshooting

- **`502 Bad Gateway` on `http://localhost:3080/api/...` after rebuilding `api`**:
  Nginx cached the old `api` container IP. Run:
  ```powershell
  docker compose restart frontend
  ```
- **Atlas SSL `internal_error` when running locally with `.env`**:
  Your public IP is not in the MongoDB Atlas Network Access allowlist. Add your IP in Atlas, or clear `MONGODB_URI` in PowerShell to fall back to local Docker Mongo (`localhost:27018`).
- **Port conflict (`8092`, `3080`, or `27018` already allocated)**:
  Stop any local `.\mvnw.cmd spring-boot:run` process before running `docker compose up`.
