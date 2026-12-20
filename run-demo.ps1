param(
  [switch]$SkipBuild,
  [switch]$NoDocker
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $root

if (-not $NoDocker) {
  Write-Host "Starting Postgres (Docker) ..."
  docker compose up -d postgres | Out-Host
}

function Wait-Port([int]$Port, [string]$Name) {
  for ($i = 0; $i -lt 60; $i++) {
    if (Get-NetTCPConnection -State Listen -LocalPort $Port -ErrorAction SilentlyContinue) {
      Write-Host "  $Name ready on $Port"
      return $true
    }
    Start-Sleep -Seconds 2
  }
  Write-Host "  WARNING: $Name not ready on $Port"
  return $false
}

New-Item -ItemType Directory -Force -Path (Join-Path $root 'logs') | Out-Null

# Stop running Java services first so Maven can replace jar files on Windows.
Get-Process java -ErrorAction SilentlyContinue | Stop-Process -Force

if (-not $SkipBuild) {
  $services = 'auth-service','catalogue-service','avatar-service','tryon-service','order-service','return-service','api-gateway'
  foreach ($s in $services) {
    Write-Host "Building $s ..."
    Push-Location (Join-Path $root $s)
    .\mvnw.cmd -q -DskipTests package
    if ($LASTEXITCODE -ne 0) {
      Pop-Location
      throw "Build failed for $s"
    }
    Pop-Location
  }
}

$apps = @(
  @{ Name='auth-service';      Jar='auth-service\target\auth-service-0.0.1-SNAPSHOT.jar'; Port=8084 },
  @{ Name='catalogue-service'; Jar='catalogue-service\target\catalogue-service-0.0.1-SNAPSHOT.jar'; Port=8081 },
  @{ Name='avatar-service';    Jar='avatar-service\target\avatar-service-0.0.1-SNAPSHOT.jar'; Port=8085 },
  @{ Name='tryon-service';     Jar='tryon-service\target\tryon-service-0.0.1-SNAPSHOT.jar'; Port=8086 },
  @{ Name='order-service';     Jar='order-service\target\order-service-0.0.1-SNAPSHOT.jar'; Port=8083 },
  @{ Name='return-service';    Jar='return-service\target\return-service-0.0.1-SNAPSHOT.jar'; Port=8087 },
  @{ Name='api-gateway';       Jar='api-gateway\target\api-gateway-0.0.1-SNAPSHOT.jar'; Port=8080 }
)

foreach ($app in $apps) {
  $jar = (Resolve-Path (Join-Path $root $app.Jar)).Path
  $out = Join-Path $root "logs\$($app.Name).out.log"
  $err = Join-Path $root "logs\$($app.Name).err.log"
  $args = "-Xms64m -Xmx384m -XX:MaxMetaspaceSize=192m -XX:+UseSerialGC -jar `"$jar`""
  Start-Process -FilePath 'java' -WorkingDirectory $root -WindowStyle Hidden -ArgumentList $args -RedirectStandardOutput $out -RedirectStandardError $err
  Write-Host "Starting $($app.Name) ..."
  Wait-Port -Port $app.Port -Name $app.Name | Out-Null
}

$frontend = Join-Path $root 'frontend'
if (-not (Test-Path (Join-Path $frontend 'node_modules'))) {
  Write-Host "Installing frontend dependencies ..."
  Push-Location $frontend
  npm install
  Pop-Location
}
Start-Process powershell -ArgumentList @('-NoProfile','-ExecutionPolicy','Bypass','-NoExit','-Command',"cd '$frontend'; npm run dev")
Write-Host "Starting frontend ..."

Write-Host ""
Write-Host "FitLoop is starting."
Write-Host "Frontend: http://localhost:5173"
Write-Host "Gateway:  http://localhost:8080"
Write-Host "Demo login: parth@example.com / password123"
Write-Host "Logs: $root\logs"
