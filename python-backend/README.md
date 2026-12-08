# CareerMatch AI Backend — Phase 1

This phase adds the Python service foundation, environment-based MySQL
connectivity, and a health endpoint. Matching, resume analysis, salary
prediction, and recommendations will be added in later phases.

## Workspace findings

- The Java service is in `backend-java/` and currently uses a file-backed H2
  database.
- An empty `backend-python/` directory skeleton already exists; it was left
  untouched. This requested service lives in `python-backend/`.
- No MySQL schema or credentials were found in the workspace. This service does
  not create tables; the database health check only runs `SELECT 1`.

## Requirements

- Python 3.11 or newer
- MySQL connection details for an existing database (optional for the initial
  health endpoint)

## Windows PowerShell setup

From the repository root:

```powershell
cd D:\careermatch\python-backend
py -3.11 -m venv .venv
.\.venv\Scripts\python.exe -m pip install --upgrade pip
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
```

Set `MYSQL_HOST`, `MYSQL_PORT`, `MYSQL_USER`, `MYSQL_PASSWORD`, and
`MYSQL_DATABASE` in the local `.env` file only when you have credentials for the
existing MySQL database. Never commit `.env` or share its secrets.

Start the API:

```powershell
.\.venv\Scripts\python.exe -m uvicorn app.main:app --reload --host 127.0.0.1 --port 8001
```

The Java backend uses port 8080, so the Python service uses port 8001.

## Verify the health endpoint

Open Swagger UI at <http://127.0.0.1:8001/docs>. You can run
`GET /api/ai/health` and `POST /api/ai/match-jobs`.
Alternatively:

```powershell
Invoke-RestMethod http://127.0.0.1:8001/api/ai/health
```

With no MySQL settings, the API responds with HTTP 200 and reports
`{"status":"degraded","database":"not_configured"}`. With valid settings and a
reachable MySQL instance, it reports `{"status":"ok","database":"connected"}`.
An unreachable configured database is reported as `unavailable`; credentials
and exception details are not returned.

Run the phase tests with:

```powershell
.\.venv\Scripts\python.exe -m pytest
```

## AI endpoints

- `POST /api/ai/match-jobs`
- `POST /api/ai/analyze-resume`
- `POST /api/ai/skill-gap`
- `POST /api/ai/salary-prediction`
- `POST /api/ai/career-recommendations`
- `GET /api/ai/health`

Set `AI_API_KEY` and send `X-API-Key` to protect non-health endpoints in
deployed environments. CORS is disabled unless `CORS_ORIGINS` contains allowed
browser origins. Server-to-server Java integration does not require CORS.

No browser CORS policy is enabled in this phase because Java-to-Python
communication is server-to-server. Add an explicit allowlist only if a browser
will call this API directly.
