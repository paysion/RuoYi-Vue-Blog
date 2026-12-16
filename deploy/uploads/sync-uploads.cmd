@echo off
rem RuoYi blog upload synchronization entrypoint.
setlocal
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0sync-uploads.ps1" %*
exit /b %ERRORLEVEL%
