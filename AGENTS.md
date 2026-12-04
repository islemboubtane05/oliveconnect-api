# OliveConnect — workspace rules

Read `OLIVECONNECT_AGENT_SPEC.md` completely before any action. It is the single source of truth.

- Keep it simple. Follow the design; do not add modules, frameworks or patterns that are not in the spec.
- Work ONE step at a time (spec section 11). After each step STOP and report: diff summary, test results, commit hash. Wait for approval before the next step.
- One step = one git commit (Conventional Commits). Run `./mvnw test` first; never commit a red build.
- Add small tests at every step (happy path + one failure case).
- Update `PROGRESS.md` after every step (tick, commit hash, one-line note). Keep `git status` clean.
- Scope: Java + MongoDB API + multi-page Frontend (`frontend/`) + Dockerization (`Dockerfile`, `docker-compose.yml`).
- Secrets: a local `.env` (git-ignored) holds the real values. Load it only to run the app; never print its contents, copy values into code/docs/commits, or commit it. Check `.env` is ignored before every commit. Tests never run against Atlas.
- Never run destructive Mongo commands (dropDatabase, deleteMany on shared collections) on Atlas.
- Ask before running any terminal command that deletes files or rewrites git history.
