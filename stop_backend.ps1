$ErrorActionPreference = "Stop"

$root = $PSScriptRoot
$runtimeLogDir = Join-Path $root ".runtime-logs"
$pidFile = Join-Path $runtimeLogDir "backend.pids"

if (-not (Test-Path $pidFile)) {
    Write-Host "No backend PID file found at $pidFile" -ForegroundColor Yellow
    return
}

Get-Content $pidFile | ForEach-Object {
    if ($_ -notmatch "^(?<service>[^=]+)=(?<pid>\d+)$") {
        return
    }

    $service = $Matches.service
    $pidValue = [int]$Matches.pid
    $process = Get-Process -Id $pidValue -ErrorAction SilentlyContinue

    if ($process) {
        Write-Host "Stopping $service ($pidValue)..." -ForegroundColor Cyan
        taskkill /PID $pidValue /T /F | Out-Null
    }
}

Remove-Item -LiteralPath $pidFile -Force
Write-Host "Backend processes stopped." -ForegroundColor Green
