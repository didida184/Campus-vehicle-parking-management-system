@echo off
chcp 65001 >nul

echo ========================================
echo   Network Diagnostics Tool
echo ========================================
echo.

echo [1/5] Your Network Configuration
echo -----------------------------------
ipconfig | findstr /i "IPv4 Subnet Gateway"
echo.

echo [2/5] Checking if ports are in use
echo -----------------------------------
netstat -ano | findstr ":5173" >nul 2>&1
if %errorlevel% equ 0 (
    echo Port 5173: IN USE
    netstat -ano | findstr ":5173"
) else (
    echo Port 5173: AVAILABLE
)

netstat -ano | findstr ":5174" >nul 2>&1
if %errorlevel% equ 0 (
    echo Port 5174: IN USE
    netstat -ano | findstr ":5174"
) else (
    echo Port 5174: AVAILABLE
)
echo.

echo [3/5] Firewall Rules Check
echo -----------------------------------
netsh advfirewall firewall show rule name="Vite Dev Server HTTPS (TCP 5173)" | findstr "Name Enabled" 
echo.
netsh advfirewall firewall show rule name="Vite Dev Server HTTP (TCP 5174)" | findstr "Name Enabled"
echo.

echo [4/5] Network Connectivity Test
echo -----------------------------------
echo Testing if other devices can reach you...
echo.
echo Your accessible IP addresses:
for /f "tokens=2 delims=:" %%a in ('ipconfig ^| findstr /i "IPv4"') do (
    set IP=%%a
    set IP=!IP:~1!
    if not "!IP!"=="127.0.0.1" (
        echo   - https://!IP!:5173/
    )
)
echo.

echo [5/5] Common Issues Checklist
echo -----------------------------------
echo □ Are you and team members on the SAME WiFi/network?
echo □ Is Windows Firewall allowing ports 5173 and 5174?
echo □ Is your router blocking client-to-client communication?
echo □ Are team members using https:// (not http://)?
echo □ Have team members installed mkcert CA certificate?
echo.

echo ========================================
echo   Troubleshooting Commands
echo ========================================
echo.
echo To configure firewall automatically:
echo   configure-firewall.bat
echo.
echo To view full network details:
echo   ipconfig /all
echo.
echo To test connectivity from another PC:
echo   ping YOUR_IP_ADDRESS
echo   telnet YOUR_IP_ADDRESS 5173
echo.

pause
