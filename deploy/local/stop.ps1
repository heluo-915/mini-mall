$ErrorActionPreference = 'Stop'
$projectRoot = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
$privateRoot = Join-Path $projectRoot '.local/deploy'
$statePath = Join-Path $privateRoot 'state.json'
if (!(Test-Path -LiteralPath $statePath)) { Write-Output 'No saved local demo processes'; return }
$state = Get-Content -LiteralPath $statePath -Raw | ConvertFrom-Json
$settings = Get-Content -LiteralPath (Join-Path $privateRoot 'settings.json') -Raw | ConvertFrom-Json
if ($state.nginxPid) {
    $nginxProcess = Get-CimInstance Win32_Process -Filter ("ProcessId=" + $state.nginxPid) -ErrorAction SilentlyContinue
    if ($nginxProcess -and $nginxProcess.CommandLine -and $nginxProcess.CommandLine.Contains($state.prefix)) {
        & $settings.nginxPath -p $state.prefix -c 'conf/nginx.conf' -s quit
        if ($LASTEXITCODE -ne 0) { throw 'Could not stop the owned Nginx process' }
    } elseif ($nginxProcess) { throw 'Nginx PID ownership check failed; no process was stopped' }
}
if ($state.backendPid) {
    $backendProcess = Get-CimInstance Win32_Process -Filter ("ProcessId=" + $state.backendPid) -ErrorAction SilentlyContinue
    $marker = '-Dmini.mall.local-demo=' + $state.owner
    if ($backendProcess -and $backendProcess.CommandLine -and $backendProcess.CommandLine.Contains($marker)) {
        Stop-Process -Id $state.backendPid -Force
    } elseif ($backendProcess) { throw 'Backend PID ownership check failed; no process was stopped' }
}
for ($attempt = 0; $attempt -lt 20; $attempt++) {
    if (!(Get-Process -Id $state.nginxPid -ErrorAction SilentlyContinue)) { break }
    Start-Sleep -Milliseconds 200
}
Write-Output 'Local demo stopped; database, images and logs are preserved'
