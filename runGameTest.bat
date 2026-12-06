@echo off
setlocal
echo Running Unified Storage GameTests...
call "%~dp0gradlew.bat" runGameTestServer
if errorlevel 1 (
  echo GameTests failed.
  exit /b 1
)
echo GameTests finished.
endlocal
