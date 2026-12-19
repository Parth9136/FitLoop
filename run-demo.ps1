$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$services = @(
  'auth-service',
  'catalogue-service',
  'avatar-service',
  'tryon-service',
  'order-service',
  'return-service',
  'api-gateway'
)

foreach ($service in $services) {
  $path = Join-Path $root $service
  Start-Process powershell -ArgumentList @(
    '-NoProfile',
    '-ExecutionPolicy',
    'Bypass',
    '-NoExit',
    '-Command',
    "cd '$path'; .\mvnw.cmd spring-boot:run"
  )
  Write-Host "Starting $service ..."
}

$frontend = Join-Path $root 'frontend'
Start-Process powershell -ArgumentList @(
  '-NoProfile',
  '-ExecutionPolicy',
  'Bypass',
  '-NoExit',
  '-Command',
  "cd '$frontend'; npm install; npm run dev"
)
Write-Host 'Starting frontend ...'

Write-Host ''
Write-Host 'When the Spring boots finish, open http://localhost:5173'
Write-Host 'Demo login is pre-filled: parth@example.com / password123'
