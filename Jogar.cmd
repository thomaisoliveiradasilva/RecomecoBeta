@echo off
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0Jogar.ps1" %*
set "jogo_status=%ERRORLEVEL%"
if not "%jogo_status%"=="0" if "%~1"=="" pause
exit /b %jogo_status%
