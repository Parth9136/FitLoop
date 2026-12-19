$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $MyInvocation.MyCommand.Path

$apps = @(
  @{ Name = 'auth-service';      Jar = 'auth-service/target/auth-service-0.0.1-SNAPSHOT.jar' },
  @{ Name = 'catalogue-service'; Jar = 'catalogue-service/target/catalogue-service-0.0.1-SNAPSHOT.jar' },
  @{ Name = 'avatar-service';    Jar = 'avatar-service/target/avatar-service-0.0.1-SNAPSHOT.jar' },
  @{ Name = 'tryon-service';     Jar = 'tryon-service/target/tryon-service-0.0.1-SNAPSHOT.jar' },
  @{ Name = 'order-service';     Jar = 'order-service/target/order-service-0.0.1-SNAPSHOT.jar' },
  @{ Name = 'return-service';    Jar = 'return-service/target/return-service-0.0.1-SNAPSHOT.jar' },
  @{ Name = 'api-gateway';       Jar = 'api-gateway/target/api-gateway-0.0.1-SNAPSHOT.jar' }
)

# Run the packaged jars directly: one small JVM per service instead of
# mvnw spring-boot:run, which starts Maven + a forked JVM for every service.
foreach ($app in $apps) {
  $jar = Join-Path $root $app.Jar
  Start-Process -FilePath 'java' -ArgumentList @(
    '-Xms64m',
    '-Xmx256m',
    '-XX:MaxMetaspaceSize=128m',
    '-XX:+UseSerialGC',
    '-jar',
    "`"$jar`""
  )
  Write-Host "Starting $($app.Name) ..."
  Start-Sleep -Seconds 4
}

$frontend = Join-Path $root 'frontend'
Start-Process powershell -ArgumentList @(
  '-NoProfile',
  '-ExecutionPolicy',
  'Bypass',
  '-NoExit',
  '-Command',
  "cd '$frontend'; npm run dev"
)
Write-Host 'Starting frontend ...'

Write-Host ''
Write-Host 'When the services finish booting, open http://localhost:5173'
Write-Host 'Demo login is pre-filled: parth@example.com / password123'
