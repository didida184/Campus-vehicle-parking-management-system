# SSL Certificate Auto-Generator using mkcert
# This script detects the local IP and generates a trusted certificate using mkcert

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  SSL Certificate Auto-Generator" -ForegroundColor Cyan
Write-Host "  Using mkcert for trusted certs" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# Step 1: Detect IPv4 address
Write-Host "[1/5] Detecting local IPv4 address..." -ForegroundColor Yellow

# First, try to get physical network adapters (WiFi or Ethernet)
$ipAddress = Get-NetIPAddress -AddressFamily IPv4 | Where-Object {
    $_.IPAddress -ne '127.0.0.1' -and 
    $_.PrefixOrigin -ne 'WellKnown' -and
    $_.PrefixOrigin -ne 'Random' -and
    $_.InterfaceAlias -notlike '*Loopback*' -and
    $_.InterfaceAlias -notlike '*vEthernet*' -and
    $_.InterfaceAlias -notlike '*Hyper-V*' -and
    $_.InterfaceAlias -notlike '*VMware*' -and
    $_.InterfaceAlias -notlike '*VirtualBox*' -and
    ($_.IPAddress -like '192.168.*' -or 
     $_.IPAddress -like '10.*' -or 
     $_.IPAddress -like '172.16.*' -or
     $_.IPAddress -like '172.17.*' -or
     $_.IPAddress -like '172.18.*' -or
     $_.IPAddress -like '172.19.*' -or
     $_.IPAddress -like '172.2*.' -or
     $_.IPAddress -like '172.30.*')
} | Sort-Object InterfaceAlias | Select-Object -First 1 -ExpandProperty IPAddress

if (-not $ipAddress) {
    # Fallback: try any non-loopback, non-virtual IPv4
    $ipAddress = Get-NetIPAddress -AddressFamily IPv4 | Where-Object {
        $_.IPAddress -ne '127.0.0.1' -and
        $_.InterfaceAlias -notlike '*vEthernet*' -and
        $_.InterfaceAlias -notlike '*Hyper-V*'
    } | Select-Object -First 1 -ExpandProperty IPAddress
}

if (-not $ipAddress) {
    # Last resort: any non-loopback IPv4
    $ipAddress = Get-NetIPAddress -AddressFamily IPv4 | Where-Object {
        $_.IPAddress -ne '127.0.0.1'
    } | Select-Object -First 1 -ExpandProperty IPAddress
}

if (-not $ipAddress) {
    Write-Host "ERROR: Could not detect IPv4 address" -ForegroundColor Red
    Read-Host "Press Enter to exit"
    exit 1
}

Write-Host "✓ Detected IPv4: $ipAddress" -ForegroundColor Green
Write-Host ""

# Step 2: Define certificate filenames
$certFile = "${ipAddress}+3.pem"
$keyFile = "${ipAddress}+3-key.pem"

Write-Host "[2/5] Checking for old certificate files..." -ForegroundColor Yellow
Get-ChildItem -Filter "*+3.pem" -ErrorAction SilentlyContinue | Where-Object { $_.Name -ne $certFile } | Remove-Item -Force
Get-ChildItem -Filter "*+3-key.pem" -ErrorAction SilentlyContinue | Where-Object { $_.Name -ne $keyFile } | Remove-Item -Force
Write-Host "Old certificates removed." -ForegroundColor Gray
Write-Host ""

# Step 3: Check if mkcert is installed
Write-Host "[3/5] Checking mkcert installation..." -ForegroundColor Yellow
$mkcertPath = Get-Command mkcert -ErrorAction SilentlyContinue

if (-not $mkcertPath) {
    Write-Host "ERROR: mkcert not found in PATH" -ForegroundColor Red
    Write-Host "Please install mkcert first:" -ForegroundColor Yellow
    Write-Host "  1. Download from: https://github.com/FiloSottile/mkcert/releases" -ForegroundColor Gray
    Write-Host "  2. Place mkcert.exe in C:\Windows\System32 or add to PATH" -ForegroundColor Gray
    Read-Host "Press Enter to exit"
    exit 1
}

Write-Host "✓ mkcert found at: $($mkcertPath.Source)" -ForegroundColor Green
Write-Host ""

# Step 4: Generate new SSL certificate using mkcert
Write-Host "[4/5] Generating new SSL certificate with mkcert..." -ForegroundColor Yellow
Write-Host "  Domains: localhost, $ipAddress, 127.0.0.1, ::1" -ForegroundColor Gray
Write-Host "  Output: $certFile, $keyFile" -ForegroundColor Gray
Write-Host ""

try {
    # Generate certificate using mkcert
    # mkcert outputs cert.pem and key.pem by default, we'll rename them
    & mkcert -cert-file "$certFile" -key-file "$keyFile" localhost $ipAddress 127.0.0.1 ::1

    if ($LASTEXITCODE -ne 0) {
        throw "mkcert exited with code $LASTEXITCODE"
    }

    Write-Host "✓ Certificate generated successfully with mkcert" -ForegroundColor Green
} catch {
    Write-Host "ERROR: Failed to generate certificate: $_" -ForegroundColor Red
    Read-Host "Press Enter to exit"
    exit 1
}

Write-Host ""

# Step 5: Verify certificate files
Write-Host "[5/5] Verifying certificate files..." -ForegroundColor Yellow
if ((Test-Path $certFile) -and (Test-Path $keyFile)) {
    $certSize = (Get-Item $certFile).Length
    $keySize = (Get-Item $keyFile).Length
    Write-Host "✓ Certificate files verified:" -ForegroundColor Green
    Write-Host "  - $certFile ($certSize bytes)" -ForegroundColor Gray
    Write-Host "  - $keyFile ($keySize bytes)" -ForegroundColor Gray
} else {
    Write-Host "ERROR: Certificate files not found after generation" -ForegroundColor Red
    Read-Host "Press Enter to exit"
    exit 1
}
Write-Host ""

# Update .env configuration
Write-Host "Updating .env configuration..." -ForegroundColor Yellow
$envFile = ".env"
if (Test-Path $envFile) {
    $content = Get-Content $envFile -Raw
    $content = $content -replace 'VITE_HTTPS_KEY_PATH=.*', "VITE_HTTPS_KEY_PATH=./$keyFile"
    $content = $content -replace 'VITE_HTTPS_CERT_PATH=.*', "VITE_HTTPS_CERT_PATH=./$certFile"
    Set-Content $envFile -Value $content -NoNewline
    Write-Host "✓ Updated .env with new certificate paths" -ForegroundColor Green
} else {
    Write-Host "WARNING: .env file not found, skipping update" -ForegroundColor Yellow
}
Write-Host ""

# Summary
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  ✓ SSL Certificate Setup Complete!" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "Certificate Details:" -ForegroundColor White
Write-Host "  IP Address: $ipAddress" -ForegroundColor Gray
Write-Host "  Certificate: $certFile" -ForegroundColor Gray
Write-Host "  Private Key: $keyFile" -ForegroundColor Gray
Write-Host "  Generated by: mkcert (trusted CA)" -ForegroundColor Gray
Write-Host "  Valid For: Default mkcert validity (usually 2 years)" -ForegroundColor Gray
Write-Host ""
Write-Host "Advantages of mkcert:" -ForegroundColor White
Write-Host "  ✓ Trusted by your system (no security warnings)" -ForegroundColor Green
Write-Host "  ✓ Supports multiple domains/IPs" -ForegroundColor Green
Write-Host "  ✓ Automatically installed in system trust store" -ForegroundColor Green
Write-Host ""
Write-Host "Next Steps:" -ForegroundColor White
Write-Host "  1. Run 'npm run dev' to start development server" -ForegroundColor Gray
Write-Host "  2. Share this URL with your team: https://${ipAddress}:5173/" -ForegroundColor Gray
Write-Host "  3. Team members may need to install the same CA root certificate" -ForegroundColor Gray
Write-Host ""

Read-Host "Press Enter to exit"
