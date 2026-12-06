@echo off
setlocal
echo Launching Unified Storage development client...
call "%~dp0gradlew.bat" runClient
if errorlevel 1 (
  echo Client launch failed.
  exit /b 1
)
endlocal
