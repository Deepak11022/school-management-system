# Docker (new MySQL + backend + frontend)

This setup creates a **new, dockerised MySQL 8.4** database (fresh volume) plus the Spring Boot backend and the React/Nginx frontend. It does **not** touch any existing MySQL container/volume.

## 1) Configure env (no secrets in git)
```powershell
cd C:\Users\DELL\Downloads\school-management\school-management
Copy-Item .env.example .env
# Edit .env: set MYSQL_PASSWORD, MYSQL_ROOT_PASSWORD, DB_PASSWORD (same as MYSQL_PASSWORD),
# and a long random JWT_SECRET (>= 32 chars). Keep DB_USERNAME aligned with MYSQL_USER.
```

## 2) Build and start
```powershell
docker compose up -d --build
```
Services:
- Frontend (Nginx, serves SPA + proxies `/api`): http://localhost:3000
- Backend (Spring Boot): http://localhost:8080
- MySQL (new): localhost:3307 (container 3306), volume `school_management_mysql_data`

The backend connects to MySQL via the Docker service name `mysql` (not localhost). Flyway runs migrations on startup against this new DB (`spring.flyway.baseline-on-migrate=true`).

## 3) Verify
```powershell
docker compose ps
docker compose logs -f backend
```
Then open http://localhost:3000 and sign in / register (public register creates a STUDENT).

## 4) Stop / rebuild (data is preserved)
```powershell
docker compose stop                 # stop, keep data
docker compose up -d --build        # rebuild/restart
docker compose down                 # remove containers/network, KEEP volume/data
```

## Important safety notes
- **Do NOT run** `docker compose down -v` — that would delete the MySQL volume/data.
- Never commit `.env` (it is gitignored). `.env.example` is the template.
- This creates a NEW database. It does not migrate data from your old MySQL container. Your existing container (host port 3307 mapping from before) is untouched; note this compose also maps 3307 — change `MYSQL_PORT` in `.env` if the old container is still running on 3307.
- Backend env is wired for the compose MySQL service (`DB_URL=jdbc:mysql://mysql:3306/...`).

## Local (non-docker) dev
Frontend dev server: keep `frontend/.env` with `VITE_API_BASE_URL=http://localhost:8080` and run `npm run dev` (Vite proxies only in the docker/nginx build; direct dev uses the base URL). Backend: run with the same env vars pointing at your chosen DB.
