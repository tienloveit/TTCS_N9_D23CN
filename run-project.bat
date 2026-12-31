@echo off
setlocal EnableExtensions DisableDelayedExpansion
set "PROJECT_ROOT=%~dp0"

if "%~1"=="" goto launch
if /i "%~1"=="all" goto launch
if /i "%~1"=="backend" goto backend
if /i "%~1"=="frontend" goto frontend
if /i "%~1"=="check" goto check
if /i "%~1"=="--help" goto help
if /i "%~1"=="/?" goto help
echo [ERROR] Unknown option. Use: run-project.bat [all^|backend^|frontend^|check]
exit /b 2

:launch
call :check
if errorlevel 1 goto launch_failed
echo.
echo Starting MoviePTIT in two separate windows...
echo MySQL and Redis must already be running. See docs/01-getting-started/run-local.md.
echo Stop each server with Ctrl+C in its window.
start "MoviePTIT - Backend" /D "%PROJECT_ROOT%backend" "%ComSpec%" /d /k call "%~f0" backend
if errorlevel 1 goto launch_failed
start "MoviePTIT - Frontend" /D "%PROJECT_ROOT%frontend" "%ComSpec%" /d /k call "%~f0" frontend
if errorlevel 1 goto launch_failed
echo.
echo Backend:  http://localhost:8081/api
echo Frontend: open the Local URL printed by Vite, normally http://localhost:5173
echo Windows opened. Check their logs to confirm the servers are ready.
exit /b 0

:check
call :check_backend
if errorlevel 1 exit /b 1
call :check_frontend
if errorlevel 1 exit /b 1
echo [OK] Java/JDK, Node.js, npm and project files were found.
echo [INFO] This check does not connect to MySQL, Redis or external services.
if not exist "%PROJECT_ROOT%backend\.env" echo [INFO] No backend/.env found. Configure environment variables before starting.
exit /b 0

:check_backend
if not exist "%PROJECT_ROOT%backend\mvnw.cmd" (
    echo [ERROR] Missing backend/mvnw.cmd. Keep this script in the project root.
    exit /b 1
)
set "PROJECT_JAVA=java.exe"
set "PROJECT_JAVAC=javac.exe"
if defined JAVA_HOME set "PROJECT_JAVA=%JAVA_HOME%\bin\java.exe"
if defined JAVA_HOME set "PROJECT_JAVAC=%JAVA_HOME%\bin\javac.exe"
"%PROJECT_JAVA%" -version >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Java is unavailable. Install JDK 21 and check JAVA_HOME or PATH.
    exit /b 1
)
"%PROJECT_JAVAC%" -version >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Java compiler is unavailable. JAVA_HOME must point to a JDK, not a JRE.
    exit /b 1
)
exit /b 0

:check_frontend
if not exist "%PROJECT_ROOT%frontend\package.json" (
    echo [ERROR] Missing frontend/package.json. Keep this script in the project root.
    exit /b 1
)
if not exist "%PROJECT_ROOT%frontend\package-lock.json" (
    echo [ERROR] Missing frontend/package-lock.json, required by npm ci.
    exit /b 1
)
node.exe --version >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Node.js is unavailable. Install Node.js and reopen your terminal.
    exit /b 1
)
where npm.cmd >nul 2>&1
if errorlevel 1 (
    echo [ERROR] npm.cmd is unavailable. Check your Node.js installation and PATH.
    exit /b 1
)
exit /b 0

:backend
call :check_backend
if errorlevel 1 exit /b 1
pushd "%PROJECT_ROOT%backend"
if errorlevel 1 exit /b 1
echo Starting Spring Boot. MySQL, Redis and backend environment must be configured.
call ".\mvnw.cmd" spring-boot:run
set "PROJECT_EXIT=%errorlevel%"
popd
if not "%PROJECT_EXIT%"=="0" echo [ERROR] Backend stopped with exit code %PROJECT_EXIT%. Check the log above.
exit /b %PROJECT_EXIT%

:frontend
call :check_frontend
if errorlevel 1 exit /b 1
pushd "%PROJECT_ROOT%frontend"
if errorlevel 1 exit /b 1
if not exist "node_modules\.bin\vite.cmd" (
    echo Installing frontend dependencies with npm ci...
    call npm.cmd ci
    if errorlevel 1 goto frontend_install_failed
)
echo Starting Vite. Open the Local URL printed below.
call npm.cmd run dev
set "PROJECT_EXIT=%errorlevel%"
popd
if not "%PROJECT_EXIT%"=="0" echo [ERROR] Frontend stopped with exit code %PROJECT_EXIT%. Check the log above.
exit /b %PROJECT_EXIT%

:frontend_install_failed
echo [ERROR] npm ci failed. Check your network, Node.js version and the log above.
popd
exit /b 1

:launch_failed
echo.
echo [ERROR] Could not start both servers. Resolve the error above and try again.
pause
exit /b 1

:help
echo Usage: run-project.bat [all^|backend^|frontend^|check]
echo.
echo   all       Open backend and frontend in separate windows. This is the default.
echo   backend   Run only Spring Boot in the current window.
echo   frontend  Run only Vite; install dependencies first if Vite is missing.
echo   check     Check local tools and project files without starting servers.
echo.
echo Requirements: JDK 21, supported Node.js/npm, configured environment, MySQL and Redis.
echo See docs/01-getting-started/run-local.md for setup and database migration behavior.
exit /b 0
