# CareerMatch

## Current runnable application

The implemented application in this workspace is the Spring Boot backend in
`backend-java`. It serves a small status page at `/` and a JSON health endpoint
at `/api/health`. The `backend-python` and `frontend` directories currently
contain no source files or package manifests, and `database` is empty; those
components are not implemented or started by the backend.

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

The script selects Java 25 (even if an older Java is earlier on `PATH`) and
starts Spring Boot on port 8080. Open:

- http://localhost:8080/ — backend status page
- http://localhost:8080/api/health — backend health JSON

To run the backend tests instead:

```powershell
.\run.cmd test
```

You can also run Maven commands directly from the backend directory after
setting `JAVA_HOME` to JDK 25:

```powershell
cd .\backend-java
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```
