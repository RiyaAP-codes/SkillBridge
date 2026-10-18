@echo off
setlocal
set "ROOT=%~dp0"
set "API_PORT=8081"

if not exist "%ROOT%frontend\node_modules\vite" (
  echo Frontend dependencies are missing. Run: cd frontend ^&^& npm install
  exit /b 1
)

start "SkillBridge API" cmd /k "cd /d ""%ROOT%"" && call mvnw.cmd -Dspring-boot.run.arguments=--server.port=%API_PORT% spring-boot:run"
start "SkillBridge Frontend" cmd /k "cd /d ""%ROOT%frontend"" && set VITE_API_BASE_URL=http://localhost:%API_PORT% && npm run dev"
timeout /t 3 /nobreak >nul
start "" http://127.0.0.1:5173
