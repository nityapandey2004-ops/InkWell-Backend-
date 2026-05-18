# Run SonarQube Analysis for InkWell Backend
$root = $PSScriptRoot
$bundledMaven = Join-Path $root ".tools\apache-maven-3.9.9\bin\mvn.cmd"
$mavenRepo = Join-Path $root ".m2repo"
$sonarHostUrl = if ($env:SONAR_HOST_URL) { $env:SONAR_HOST_URL } else { "http://localhost:9000" }
$sonarProjectKey = if ($env:SONAR_PROJECT_KEY) { $env:SONAR_PROJECT_KEY } else { "inkwell-backend" }

if (Test-Path $bundledMaven) {
    $mvn = $bundledMaven
    Write-Host "Using bundled Maven: $mvn" -ForegroundColor Gray
} else {
    $mvnCommand = Get-Command mvn -ErrorAction SilentlyContinue
    if (-not $mvnCommand) {
        Write-Error "Maven was not found."
        return
    }
    $mvn = $mvnCommand.Source
}

Write-Host "Starting SonarQube containers..." -ForegroundColor Cyan
docker-compose -f docker-compose-sonar.yml up -d

Write-Host "Running Maven Analysis for InkWell Backend..." -ForegroundColor Cyan

$mavenArgs = @(
    "clean", "verify", "sonar:sonar",
    "-Dmaven.repo.local=$mavenRepo",
    "-Dsonar.projectKey=$sonarProjectKey",
    "-Dsonar.host.url=$sonarHostUrl"
)

if ($env:SONAR_TOKEN) {
    $mavenArgs += "-Dsonar.token=$env:SONAR_TOKEN"
} elseif ($env:SONAR_LOGIN -and $env:SONAR_PASSWORD) {
    $mavenArgs += "-Dsonar.login=$env:SONAR_LOGIN"
    $mavenArgs += "-Dsonar.password=$env:SONAR_PASSWORD"
} else {
    Write-Warning "No SONAR_TOKEN or SONAR_LOGIN/SONAR_PASSWORD found. The scan may fail if authentication is required."
}

& $mvn @mavenArgs

if ($LASTEXITCODE -ne 0) {
    Write-Error "SonarQube analysis failed. Check the Maven error above."
    exit $LASTEXITCODE
}

Write-Host "Analysis complete! View results at $sonarHostUrl" -ForegroundColor Green
