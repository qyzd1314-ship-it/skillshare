@echo off
setlocal enabledelayedexpansion

REM Usage:
REM   start-port.bat            (defaults to port 8081)
REM   start-port.bat 8082

set PORT=%1
if "%PORT%"=="" set PORT=8081

echo ========================================
echo   SkillShare Backend Start Script
echo ========================================
echo.

echo [1/3] Compiling...
cd /d "%~dp0\hm-dianping"
mvn clean compile -q
if errorlevel 1 (
  echo [ERROR] Compile failed
  pause
  exit /b 1
)
echo [OK] Compile succeeded
echo.

echo [2/3] Starting on port %PORT%...
echo Listening on http://localhost:%PORT%
echo API docs: http://localhost:%PORT%/doc.html
echo.

echo [3/3] Running...
mvn -DskipTests spring-boot:run "-Dspring-boot.run.arguments=--server.port=%PORT%"

pause

