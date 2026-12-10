# CareerMatch AI Backend

The Python service provides job matching, resume analysis, skill-gap analysis,
salary prediction, and career recommendations.

## How it runs

The Spring Boot app in `backend-java/` serves the website, public APIs, and
file-backed H2 application database on port 8080. It starts this Python AI
service as a private worker on `127.0.0.1:8001` and proxies its routes, so
browsers and users only need port 8080. AI requests are stateless; the Java
application is the single source of persistent application data.

The optional MySQL settings only enable a connection health probe. AI features
do not require MySQL, and this service does not create or modify MySQL tables.

## Setup on Windows

From the repository root:

```powershell
cd D:\careermatch\python-backend
py -3.11 -m venv .venv
.\.venv\Scripts\python.exe -m pip install --upgrade pip
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
```

Then start the complete application from the repository root:

```powershell
cd D:\careermatch
.\run.cmd
```

The public AI health route is <http://localhost:8080/api/ai/health>. Direct
access to the worker on port 8001 is for local service-to-service use only; do
not expose it to the network.

With no MySQL settings, the AI service reports
`{"status":"ok","database":"not_configured"}` because the optional database
probe is not needed for AI requests. A configured but unreachable MySQL
instance is reported as `unavailable`.

## Tests

Run both Java and Python test suites from the repository root:

```powershell
.\run.cmd test
```

## AI routes

- `POST /api/ai/match-jobs`
- `POST /api/ai/analyze-resume`
- `POST /api/ai/skill-gap`
- `POST /api/ai/salary-prediction`
- `POST /api/ai/career-recommendations`
- `GET /api/ai/health`

Java proxies these routes on port 8080. Set `AI_API_KEY` for the Python worker
and `CAREERMATCH_AI_API_KEY` to the same value for Java-to-Python requests when
enabling API-key protection.
