@echo off
powershell.exe -NoProfile -File "%~dp0firebird.ps1" -Mode Migrate %*
exit /b %errorlevel%
