# OliveConnect — Manual Setup Guide

Follow these steps to configure, build, run, and verify OliveConnect locally using Docker Compose.

---

## 1. Prerequisites

- **Docker** and **Docker Compose** installed and running (no local Java, Maven, Node.js, or MongoDB installation is required).
  ```bash
  docker --version
  docker compose version
  ```
- Free host ports **`3080`** (frontend) and **`8092`** (backend), or custom ports configured in `.env`.

---

## 2. Clone the Repository

```bash
git clone https://github.com/islemboubtane05/oliveconnect-api.git oliveconnect
cd oliveconnect
```

---

## 3. Configure Environment Variables (`.env`)

Create `.env` from `.env.example`:

- **Linux / macOS (Bash):**
  ```bash
  cp .env.example .env
  ```
- **Windows (PowerShell):**
  ```powershell
  Copy-Item .env.example .env
  ```

Edit `.env` and replace all placeholder values with strong credentials:

| Variable | Requirement | Example / Notes |
|---|---|---|
| `MONGODB_URI` | Keep default | `mongodb://mongo:27017/oliveconnect_db?replicaSet=rs0` |
| `SERVER_PORT` | Host port for backend | `8092` |
| `JWT_SECRET` | **At least 32 characters** | Random string (see generators below) |
| `JWT_EXPIRATION_MS` | Token TTL in ms | `86400000` (24 hours) |
| `LOG_LEVEL` | Backend log level | `INFO` |
| `ADMIN_EMAIL` | Initial admin email | `admin@your-domain.local` |
| `ADMIN_PASSWORD` | Strong admin password | Created on first startup if absent |
| `ADMIN_NAME` | Admin display name | `Administrateur OliveConnect` |
| `FRONTEND_PORT` | Host port for frontend | `3080` |

### Generate a strong `JWT_SECRET` (optional helper)

- **Linux / macOS (Bash):**
  ```bash
  openssl rand -base64 48 | tr -d '/+='
  ```
- **Windows (PowerShell):**
  ```powershell
  $b = New-Object byte[] 48; [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b) -replace '[+/=]', ''
  ```

> **Important:** Never commit `.env` to version control (it is listed in `.gitignore`).

---

## 4. Build and Start the Full Stack

```bash
docker compose up -d --build --wait
```

This command builds the Spring Boot backend and Angular/Nginx frontend images, initializes the MongoDB 7.0 single-node replica set (`rs0`), runs the database init script, bootstraps the initial `ADMINISTRATEUR` user, and waits until all health checks pass.

---

## 5. Verify Services and Endpoints

1. Check that all three containers report **`healthy`**:
   ```bash
   docker compose ps
   ```

2. Check the backend health endpoint:
   - **Bash:**
     ```bash
     curl -fsS http://localhost:8092/actuator/health
     ```
   - **PowerShell:**
     ```powershell
     Invoke-RestMethod http://localhost:8092/actuator/health
     ```
   Expected response: `{"status":"UP"}`.

3. Open the web interfaces in your browser:
   - **Frontend (OliveConnect UI):** http://localhost:3080
   - **Backend Swagger UI (OpenAPI):** http://localhost:8092/swagger-ui.html
   - **Backend Health Check:** http://localhost:8092/actuator/health

4. Verify the bootstrapped administrator login at **http://localhost:3080/auth/login** using `ADMIN_EMAIL` and `ADMIN_PASSWORD` from `.env`, or via API:
   - **Bash:**
     ```bash
     curl -fsS -X POST http://localhost:8092/api/auth/login \
       -H "Content-Type: application/json" \
       -d '{"email":"<ADMIN_EMAIL>","password":"<ADMIN_PASSWORD>"}'
     ```
   - **PowerShell:**
     ```powershell
     Invoke-RestMethod -Method POST -Uri http://localhost:8092/api/auth/login `
       -ContentType "application/json" `
       -Body '{"email":"<ADMIN_EMAIL>","password":"<ADMIN_PASSWORD>"}'
     ```

---

## 6. Seed Sample Data for Manual Testing (Optional)

To populate sample farmers, managers, orchards, declarations, logistics resources, tours, press receptions, and KPIs, see **[SETUP_DATA.md](SETUP_DATA.md)**.

---

## 7. Logs, Stopping, and Resetting

- **Inspect backend logs:**
  ```bash
  docker compose logs --tail=100 backend
  ```
- **Follow all logs live:**
  ```bash
  docker compose logs -f
  ```
- **Stop containers (keeps MongoDB data):**
  ```bash
  docker compose down
  ```
- **Stop containers and wipe all database data:**
  ```bash
  docker compose down -v
  ```
  *(On the next `docker compose up -d --wait`, the database and initial admin account will be recreated from `.env`.)*

---

## 8. Troubleshooting

- **Port already in use (`3080` or `8092`):** Change `FRONTEND_PORT` or `SERVER_PORT` in `.env`, then re-run `docker compose up -d --wait`.
- **`JWT_SECRET must be set in .env`:** Ensure `.env` exists in the repository root and `JWT_SECRET` is non-empty and at least 32 characters long.
- **Admin login fails after changing `.env`:** The initial admin is only created if no `ADMINISTRATEUR` exists in MongoDB. If you changed `ADMIN_EMAIL` or `ADMIN_PASSWORD` after the first startup, either wipe the volume (`docker compose down -v && docker compose up -d --wait`) or log in with the original credentials.
