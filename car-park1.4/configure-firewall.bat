@echo off
chcp 65001 >nul
setlocal enabledelayedexpansion

echo ========================================
echo   Firewall Configuration Helper
echo ========================================
echo.
echo This script will check and configure Windows Firewall
echo to allow access to ports 5173 (HTTPS) and 5174 (HTTP)
echo.
echo NOTE: You may need to run this as Administrator
echo.

REM Check if running as administrator
net session >nul 2>&1
if %errorlevel% neq 0 (
    echo WARNING: Not running as Administrator
    echo Some firewall commands may fail
    echo.
    echo To run as Administrator:
    echo   Right-click on this file and select "Run as administrator"
    echo.
    pause
)

echo [1/3] Checking current firewall rules...
echo.

REM Check if rules already exist
netsh advfirewall firewall show rule name="Vite Dev Server HTTPS (TCP 5173)" >nul 2>&1
if %errorlevel% equ 0 (
    echo ✓ Firewall rule for port 5173 already exists
) else (
    echo Port 5173: No rule found - will create one
)

netsh advfirewall firewall show rule name="Vite Dev Server HTTP (TCP 5174)" >nul 2>&1
if %errorlevel% equ 0 (
    echo ✓ Firewall rule for port 5174 already exists
) else (
    echo Port 5174: No rule found - will create one
)

echo.
echo [2/3] Creating firewall rules...
echo.

REM Add firewall rules
netsh advfirewall firewall add rule name="Vite Dev Server HTTPS (TCP 5173)" dir=in action=allow protocol=TCP localport=5173 profile=any >nul 2>&1
if %errorlevel% equ 0 (
    echo ✓ Created rule for port 5173 (HTTPS)
) else (
    echo ✗ Failed to create rule for port 5173
    echo   Try running this script as Administrator
)

netsh advfirewall firewall add rule name="Vite Dev Server HTTP (TCP 5174)" dir=in action=allow protocol=TCP localport=5174 profile=any >nul 2>&1
if %errorlevel% equ 0 (
    echo ✓ Created rule for port 5174 (HTTP)
) else (
    echo ✗ Failed to create rule for port 5174
    echo   Try running this script as Administrator
)

echo.
echo [3/3] Verifying configuration...
echo.

REM Verify rules were created
netsh advfirewall firewall show rule name="Vite Dev Server HTTPS (TCP 5173)" | findstr "Enabled" >nul 2>&1
if %errorlevel% equ 0 (
    echo ✓ Port 5173 is now allowed through firewall
) else (
    echo ⚠ Could not verify port 5173 rule
)

netsh advfirewall firewall show rule name="Vite Dev Server HTTP (TCP 5174)" | findstr "Enabled" >nul 2>&1
if %errorlevel% equ 0 (
    echo ✓ Port 5174 is now allowed through firewall
) else (
    echo ⚠ Could not verify port 5174 rule
)

echo.
echo ========================================
echo   Firewall Configuration Complete!
echo ========================================
echo.
echo Current IP Address:
ipconfig | findstr /i "IPv4"
echo.
echo Next Steps:
echo   1. Run 'npm run dev' to start the server
echo   2. Share your IP URL with team members
echo   3. If still can't connect, check:
echo      - Team members are on the same network
echo      - Router doesn't block client isolation
echo.

pause
