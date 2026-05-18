$root = $PSScriptRoot
$mavenRepo = Join-Path $root ".m2repo"
$runtimeLogDir = Join-Path $root ".runtime-logs"
$bundledMaven = Join-Path $root ".tools\apache-maven-3.9.9\bin\mvn.cmd"
$mvn = if (Test-Path $bundledMaven) { $bundledMaven } else { "mvn" }

New-Item -ItemType Directory -Force -Path $runtimeLogDir | Out-Null

$downServices = "post-service", "comment-service", "newsletter-service", "notification-service"

foreach ($service in $downServices) {
    $servicePath = Join-Path $root $service
    $stdout = Join-Path $runtimeLogDir "$service.out.log"
    $stderr = Join-Path $runtimeLogDir "$service.err.log"

    Write-Host "Starting $service..." -ForegroundColor Cyan

    Start-Process -FilePath "cmd.exe" `
        -ArgumentList "/d", "/s", "/c", "`"$mvn`" `-Dmaven.repo.local=`"$mavenRepo`" spring-boot:run 1>`"$stdout`" 2>`"$stderr`"" `
        -WorkingDirectory $servicePath `
        -WindowStyle Hidden

    Write-Host "$service launched." -ForegroundColor Green
    Start-Sleep -Seconds 5
}

Write-Host ""
Write-Host "All 4 down services have been launched in the background." -ForegroundColor Yellow
Write-Host "Wait ~60-90 seconds then refresh Eureka at http://localhost:8761" -ForegroundColor Yellow
