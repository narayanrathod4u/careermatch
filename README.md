# CareerMatch

## Current runnable application

The implemented application in this workspace is the Spring Boot backend in
`backend-java`, with the Python AI service in `python-backend`. The Java
application serves the CareerMatch website and all public APIs on port 8080;
it starts the Python AI service as a private local worker on port 8001 and
proxies AI requests. Users and browsers only need the Java application port.
Saved jobs, applications, job listings, and the career catalog use one local,
file-backed H2 database. Python AI requests are stateless and do not write to a
separate database.

When Adzuna credentials are configured, search calls its live job-search API
across the configured supported markets. Search by profession, skill, company,
location, description, or listed skills; database-backed sample search covers
those same text fields. Results link to the original Adzuna listing for applications.
Adzuna's results are not exhaustive of every vacancy or every country. Without
credentials, the site explicitly identifies its six illustrative database
roles as samples.

Liquibase also seeds a career catalog in the same H2 SQL database. It includes
the requested industry categories, role titles, skills, experience levels,
employment types, and work styles. The site exposes these as autocomplete and
browsable search suggestions; catalog entries are not represented as active
vacancies.

Saved jobs are associated with a browser-generated visitor ID; this is not
authentication. The local demo application form remains available for sample
roles only. It validates email and phone numbers and stores the applicant name,
email, phone, optional portfolio and cover letter, and optional PDF CV in the
file-backed H2 SQL database. The CV is stored as a BLOB. This local database is
not encrypted. Do not enter real personal information or expose the demo to a
public or shared network.

The `backend-python` and `frontend` directories currently contain no source
files or package manifests.

## Requirements

- JDK 25 or newer. If it is not installed in `C:\Program Files\Java\jdk-25`,
  set `JAVA_HOME` to your JDK installation directory.
- Internet access the first time you use the Maven Wrapper, to download Maven
  and project dependencies.

Maven is provided by the checked-in wrapper; a global Maven installation is
not required.

## Run the backend on Windows

From the repository root in PowerShell:

```powershell
.\run.cmd
```

The script selects Java 25 (even if an older Java is earlier on `PATH`),
starts the Python AI worker if it is not already running, and starts Spring
Boot on port 8080. The application opens or creates the H2 database at
`database/careermatch.mv.db` and applies pending Liquibase migrations
automatically. Open:

- http://localhost:8080/ — CareerMatch
- http://localhost:8080/api/health — service and database health (`UP` when
  the database is reachable)
- http://localhost:8080/api/ai/health — Python AI service health through the
  same public port
- http://localhost:8080/api/jobs — sample job search API
- http://localhost:8080/api/career-catalog — database-backed career catalog

## Enable live job listings

Create an Adzuna API account to obtain an app ID and app key. In PowerShell,
set them for the current terminal session before starting the application:

```powershell
$env:ADZUNA_APP_ID = "your-app-id"
$env:ADZUNA_APP_KEY = "your-app-key"
.\run.cmd
```

Do not commit these values or paste the app key into chat. The default market
set is `au,at,be,br,ca,de,es,fr,gb,in,it,mx,nl,nz,pl,ru,sg,za,us`. Override it
with comma-separated Adzuna country codes using `ADZUNA_COUNTRIES`. The global
search makes requests to each configured market; availability and coverage are
limited to Adzuna's data and supported countries. Live listings retain their
original source link and are cached locally for saved-job details.

To run both backend test suites:

```powershell
.\run.cmd test
```

## API overview

- `GET /api/jobs` — search roles; supports `query`, `location`, `category`,
  `sort`, `page`, and `size`. Database-backed keyword search includes listed
  skills, full descriptions, experience, employment type, and work style.
  Live listings search across configured Adzuna markets; workplace and
  experience filters are available for sample data only.
- `GET /api/career-catalog` — list database-seeded industries, job titles,
  skills, experience levels, employment types, and work styles for browsing
  and search suggestions.
- `GET /api/ai/health` and the `POST /api/ai/*` endpoints — access the Python
  AI service through the same public Java port.
- `GET /api/jobs/{jobId}` — role details.
- `GET /api/saved-jobs` — list saved roles; requires the `X-Visitor-Id` header.
- `PUT /api/saved-jobs/{jobId}` and `DELETE /api/saved-jobs/{jobId}` — save or
  remove a role for that visitor ID.
- `POST /api/jobs/{jobId}/applications` — validate and store a demo application
  for sample roles only. Accepts JSON without a CV or multipart form data with
  an optional PDF CV (maximum 5 MB); email and phone are required. Live role
  applications must be made through the original listing link.

The Python worker binds only to `127.0.0.1:8001`; do not expose that port to
the network. To run Maven commands directly from the backend directory after
setting `JAVA_HOME` to JDK 25:

```powershell
cd .\backend-java
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```
