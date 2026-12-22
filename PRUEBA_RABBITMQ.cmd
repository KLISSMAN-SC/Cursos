@echo off
cd /d "%~dp0"
powershell.exe -NoProfile -File "%~dp0Cursos.ps1" ttl
if errorlevel 1 echo Revisa el mensaje de error anterior.
pause
