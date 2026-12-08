param(
    [int]$Port = 8080,
    [switch]$Restart,
    [switch]$Test,
    [switch]$Package,
    [switch]$Dev
)

$ErrorActionPreference = 'Stop'
$projectDir = $PSScriptRoot
Set-Location $projectDir

function Find-Maven {
    $cmd = Get-Command mvn -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    $candidates = @(
        "$env:USERPROFILE\Documents\apache-maven-*\bin\mvn.cmd",
        "C:\Program Files\apache-maven-*\bin\mvn.cmd",
        "C:\ProgramData\chocolatey\bin\mvn.cmd"
    )
    foreach ($pattern in $candidates) {
        $match = Get-ChildItem -Path $pattern -ErrorAction SilentlyContinue | Sort-Object FullName -Descending | Select-Object -First 1
        if ($match) { return $match.FullName }
    }
    throw "Maven (mvn) was not found. Install Maven or add its bin folder to PATH."
}

function Find-Javaw {
    $cmd = Get-Command javaw -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    $javaCmd = Get-Command java -ErrorAction SilentlyContinue
    if ($javaCmd) { return $javaCmd.Source }
    throw "Java 17+ was not found on PATH."
}

function Get-EnvValue([string]$key, [string]$default) {
    if (-not (Test-Path ".env")) { return $default }
    $line = Get-Content ".env" | Where-Object { $_ -match "^$key=(.*)$" } | Select-Object -First 1
    if ($line -and $line -match "^$key=(.*)$") {
        $val = $Matches[1].Trim()
        if ($val) { return $val }
    }
    return $default
}

if ($Test) {
    $mvn = Find-Maven
    & $mvn test
    exit $LASTEXITCODE
}

if ($Package) {
    $mvn = Find-Maven
    & $mvn package -DskipTests
    exit $LASTEXITCODE
}

if (-not (Test-Path ".env")) {
    Copy-Item ".env.example" ".env"
    Write-Warning "Created .env from .env.example. Fill in DB_PASSWORD, JWT_SECRET, ADMIN_EMAIL, and ADMIN_PASSWORD before running."
    exit 1
}

$dbHost = Get-EnvValue "DB_HOST" "localhost"
$dbPort = [int](Get-EnvValue "DB_PORT" "3306")
try {
    $tcp = New-Object System.Net.Sockets.TcpClient
    $ar = $tcp.BeginConnect($dbHost, $dbPort, $null, $null)
    if (-not $ar.AsyncWaitHandle.WaitOne(2000, $false)) {
        $tcp.Close()
        throw "Timed out connecting to MySQL"
    }
    $tcp.EndConnect($ar)
    $tcp.Close()
} catch {
    Write-Error "Cannot reach MySQL at ${dbHost}:${dbPort}. Start MySQL Server 8.0 and ensure database 'fixloop' exists."
    exit 1
}

$existing = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
if ($existing) {
    if ($Restart) {
        Write-Host "Stopping existing process on port $Port (PID $($existing.OwningProcess))..."
        Stop-Process -Id $existing.OwningProcess -Force
        Start-Sleep -Seconds 2
    } else {
        Write-Host "FixLoop is already running on port $Port (PID $($existing.OwningProcess)). Attaching Swing UI..."
    }
}

if ($Dev) {
    $mvn = Find-Maven
    Write-Host "Starting FixLoop in dev mode (port $Port)..."
    & $mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=$Port"
    exit $LASTEXITCODE
}

$jarPath = Join-Path $projectDir "target\fixloop-1.0.0.jar"
if (-not (Test-Path $jarPath)) {
    $mvn = Find-Maven
    Write-Host "Building FixLoop application package..."
    & $mvn -q package -DskipTests
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}

$javaw = Find-Javaw
Write-Host "Launching FixLoop desktop application (port $Port)..."
Start-Process -FilePath $javaw -ArgumentList @("-jar", $jarPath, "--server.port=$Port") -WorkingDirectory $projectDir
exit 0
