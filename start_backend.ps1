param(
    [switch]$BuildFirst,
    [switch]$StartInfrastructure
)

$ErrorActionPreference = "Stop"

$root = $PSScriptRoot
$mavenRepo = Join-Path $root ".m2repo"
$runtimeLogDir = Join-Path $root ".runtime-logs"
$pidFile = Join-Path $runtimeLogDir "backend.pids"
$bundledMaven = Join-Path $root ".tools\apache-maven-3.9.9\bin\mvn.cmd"

if (Test-Path $bundledMaven) {
    $mvn = $bundledMaven
} else {
    $mvnCommand = Get-Command mvn -ErrorAction SilentlyContinue
    if (-not $mvnCommand) {
        throw "Maven was not found. Install Maven or restore .tools\apache-maven-3.9.9."
    }
    $mvn = $mvnCommand.Source
}

New-Item -ItemType Directory -Force -Path $mavenRepo, $runtimeLogDir | Out-Null

if ($StartInfrastructure) {
    Write-Host "Starting MySQL, Redis, and RabbitMQ with Docker Compose..." -ForegroundColor Cyan
    docker compose -f (Join-Path $root "docker-compose.yml") up -d mysql redis rabbitmq
}

if ($BuildFirst) {
    Write-Host "Packaging backend modules..." -ForegroundColor Cyan
    & $mvn "-Dmaven.repo.local=$mavenRepo" -DskipTests package -f (Join-Path $root "pom.xml")
}

if (Test-Path $pidFile) {
    Remove-Item -LiteralPath $pidFile
}

$services = @(
    "eureka-server",
    "auth-service",
    "post-service",
    "category-service",
    "comment-service",
    "notification-service",
    "newsletter-service",
    "media-service",
    "audit-service",
    "payment-service",
    "gateway-api"
)

foreach ($service in $services) {
    $servicePath = Join-Path $root $service
    $stdout = Join-Path $runtimeLogDir "$service.out.log"
    $stderr = Join-Path $runtimeLogDir "$service.err.log"
    $command = "`"$mvn`" `"-Dmaven.repo.local=$mavenRepo`" spring-boot:run 1> `"$stdout`" 2> `"$stderr`""

    Write-Host "Starting $service..." -ForegroundColor Cyan
    $processInfo = New-Object System.Diagnostics.ProcessStartInfo
    $processInfo.FileName = "cmd.exe"
    $processInfo.Arguments = "/d /s /c `"$command`""
    $processInfo.WorkingDirectory = $servicePath
    $processInfo.UseShellExecute = $false
    $processInfo.CreateNoWindow = $true

    $process = [System.Diagnostics.Process]::Start($processInfo)

    "$service=$($process.Id)" | Add-Content -Path $pidFile
    Start-Sleep -Seconds 8
}

Write-Host "Backend startup commands launched. Logs are in $runtimeLogDir" -ForegroundColor Green
Write-Host "PIDs were written to $pidFile" -ForegroundColor Green
