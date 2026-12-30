@echo off
powershell.exe -NoProfile -File "%~dp0firebird.ps1" -Mode Setup %*
exit /b %errorlevel%
