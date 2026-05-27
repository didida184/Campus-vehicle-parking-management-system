@echo off
echo Starting SSL certificate generator...
echo.
powershell -ExecutionPolicy Bypass -File "%~dp0generate-cert.ps1"
