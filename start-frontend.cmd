@echo off
setlocal
if exist "%~dp0.tools\node-v22.16.0-win-x64\node.exe" set "PATH=%~dp0.tools\node-v22.16.0-win-x64;%PATH%"
cd /d "%~dp0frontend"
where npm.cmd >nul 2>nul
if errorlevel 1 (
  echo Node.js 22.12+ et npm sont necessaires.
  exit /b 1
)
if not exist node_modules (
  call npm.cmd ci
  if errorlevel 1 exit /b 1
)
call npm.cmd run dev