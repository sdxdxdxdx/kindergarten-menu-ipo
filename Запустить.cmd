@echo off
powershell.exe -NoLogo -NoProfile -ExecutionPolicy RemoteSigned -File "%~dp0run-demo.ps1" %*
if errorlevel 1 pause
