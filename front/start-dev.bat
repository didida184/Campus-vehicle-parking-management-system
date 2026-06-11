@echo off
chcp 65001 >nul

echo ========================================
echo   Starting Development Environment
echo ========================================
echo.

REM Check if certificate files exist
echo [1/1] Checking SSL certificates...
set CERT_EXISTS=0
for %%f in (*+3.pem) do set CERT_EXISTS=1
for %%f in (*+3-key.pem) do set CERT_EXISTS=1

if %CERT_EXISTS%==0 (
    echo No SSL certificate found. Generating new one...
    echo.
    powershell -ExecutionPolicy Bypass -File "%~dp0generate-cert.ps1"
    echo.
) else (
    echo ✓ SSL certificates found
)
echo.

echo Starting Vite HTTPS server...
echo.

REM Start Vite with host access enabled
D:\nodejs\npm.cmd run dev:https -- --host

echo.
echo Server stopped.
