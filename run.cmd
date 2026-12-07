@echo off
setlocal
if not defined JAVA_HOME set "JAVA_HOME=C:\Program Files\Java\jdk-25"
if exist "%JAVA_HOME%\javac.exe" for %%I in ("%JAVA_HOME%\..") do set "JAVA_HOME=%%~fI"
if not exist "%JAVA_HOME%\bin\javac.exe" set "JAVA_HOME=C:\Program Files\Java\jdk-25"
if not exist "%JAVA_HOME%\bin\javac.exe" (
    echo A JDK 25 or newer is required. Set JAVA_HOME to the JDK installation directory.
    exit /b 1
)
 "%JAVA_HOME%\bin\javac.exe" -version 2>&1 | findstr /R /C:"javac 2[5-9]" >nul
if errorlevel 1 set "JAVA_HOME=C:\Program Files\Java\jdk-25"
"%JAVA_HOME%\bin\javac.exe" -version 2>&1 | findstr /R /C:"javac 2[5-9]" >nul
if errorlevel 1 (
    echo A JDK 25 or newer is required. Set JAVA_HOME to the JDK installation directory.
    exit /b 1
)
set "PATH=%JAVA_HOME%\bin;%PATH%"
cd /d "%~dp0backend-java"
if /I "%~1"=="test" (
    call mvnw.cmd test
) else (
    call mvnw.cmd spring-boot:run
)
exit /b %ERRORLEVEL%
