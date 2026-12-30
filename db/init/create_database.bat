@echo off
powershell.exe -NoProfile -File "%~dp0firebird.ps1" -Mode Create %*
exit /b %errorlevel%
