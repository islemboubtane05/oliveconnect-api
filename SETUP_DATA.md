# OliveConnect — Sample Data Setup Guide

Use the provided seed scripts to populate OliveConnect with realistic users, orchards, harvest declarations, logistics resources, collection tours, press receptions, and KPIs for manual testing.

---

## 1. Prerequisites

1. The OliveConnect stack must be running and healthy (see [SETUP.md](SETUP.md)):
   ```bash
   docker compose ps
   ```
2. Your `.env` file must exist in the repository root with `ADMIN_EMAIL` and `ADMIN_PASSWORD` matching the bootstrapped administrator account.

---

## 2. Run the Seed Script

- **Windows (PowerShell):**
  ```powershell
  powershell -ExecutionPolicy Bypass -File .\scripts\seed-data.ps1
  ```

- **Linux / macOS (Bash):**
  ```bash
  chmod +x ./scripts/seed-data.sh
  ./scripts/seed-data.sh
  ```
  *(Requires `curl` and `python3`.)*

> The scripts are safe to run multiple times: existing demo accounts are reused automatically, and new orchards, declarations, resources, tours, and KPIs are added cleanly.

---

## 3. Demo Accounts Created

All seeded accounts use the password **`Test1234!`** (except the bootstrapped `ADMINISTRATEUR`, which uses `ADMIN_PASSWORD` from `.env`).

| Role | Email | Status | What to Test |
|---|---|---|---|
| `ADMINISTRATEUR` | `ADMIN_EMAIL` in `.env` | `ACTIF` | Approve pending users (`/admin`), recompute/export KPIs (`/dashboard`) |
| `AGRICULTEUR` | `farmer1@olive.tn` | `ACTIF` | Manage Sfax orchards (`/vergers`), submit declarations (`/declarations`) |
| `AGRICULTEUR` | `farmer2@olive.tn` | `ACTIF` | Manage Sousse orchards, view harvest history |
| `AGRICULTEUR` | `farmer3@olive.tn` | `ACTIF` | Manage Kairouan / Mahdia orchards |
| `AGRICULTEUR` | `pending@olive.tn` | `EN_ATTENTE` | Test admin activation workflow in `/admin` |
| `RESPONSABLE_COLLECTE` | `collecte@olive.tn` | `ACTIF` | Validate/refuse declarations, plan collection tours (`/tours`) |
| `RESPONSABLE_LOGISTIQUE` | `logistique@olive.tn` | `ACTIF` | Create/update fleet and equipment (`/resources`) |
| `CHEF_EQUIPE` | `chef@olive.tn` | `ACTIF` | Start and complete assigned tours (`/tours`) |
| `RESPONSABLE_PRESSOIR` | `pressoir@olive.tn` | `ACTIF` | Record press weighings & oil quality |

---

## 4. What Gets Seeded

- **6 Orchards** across Sfax, Sousse, Kairouan, and Mahdia (`Chemlali`, `Chetoui`, `Oueslati`) with varied harvest statuses.
- **6 Declarations** covering `SOUMISE`, auto-prioritized `URGENTE` (`OPTIMALE`/`DEPASSEE` maturity), `VALIDEE`, and `REFUSEE`.
- **7 Logistics Resources** (`BENNE`, `TRACTEUR`, `MATERIEL`, `OUVRIER`, including one `HORS_SERVICE` unit).
- **3 Collection Tours** (`TERMINEE` with an `EXTRA_VIERGE` press reception, `EN_COURS`, and `PLANIFIEE`).
- **KPIs** recomputed for the current `YYYY-MM` period.

---

## 5. Resetting Test Data

To wipe all seeded data and start fresh:

```bash
docker compose down -v
docker compose up -d --wait
```

Then re-run the seed script whenever you want fresh sample data.
