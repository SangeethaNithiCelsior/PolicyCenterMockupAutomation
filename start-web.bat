@echo off
cd /d "%~dp0"

echo =========================================
echo   Automation Agent Web UI
echo =========================================
echo.

REM Kill any existing process on port 8080
for /f "tokens=5" %%a in ('netstat -ano 2^>nul ^| findstr ":8080 " ^| findstr "LISTENING"') do (
    echo Stopping existing server (PID %%a)...
    taskkill /PID %%a /F >nul 2>&1
    timeout /t 1 /nobreak >nul
)

REM Build fat JAR (skip tests)
echo Building...
call mvn package -DskipTests -q
if %ERRORLEVEL% neq 0 (
    echo.
    echo [ERROR] Build failed - see output above.
    pause
    exit /b 1
)

REM Launch
echo Done.
echo.
echo Starting server at http://localhost:8080
echo Press Ctrl+C to stop.
echo.

java -jar target\automation-agent-web.jar
if %ERRORLEVEL% neq 0 (
    echo.
    echo [ERROR] Server failed to start (exit code %ERRORLEVEL%).
    pause
)