@echo off
rem RuoYi blog database migration entrypoint.
setlocal
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0migrate-db.ps1" %*
exit /b %ERRORLEVEL%
