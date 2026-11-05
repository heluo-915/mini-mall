param([int]$WebPort = 0, [int]$BackendPort = 0)
$ErrorActionPreference = 'Stop'
$projectRoot = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
$privateRoot = Join-Path $projectRoot '.local/deploy'
$settingsPath = Join-Path $privateRoot 'settings.json'
if (!(Test-Path -LiteralPath $settingsPath)) { throw 'Local demo settings are missing; see deploy/local/README.md' }
$settings = Get-Content -LiteralPath $settingsPath -Raw | ConvertFrom-Json
if (!$WebPort) { $WebPort = $settings.webPort }
if (!$BackendPort) { $BackendPort = $settings.backendPort }
foreach ($port in @($WebPort, $BackendPort)) {
    if ($port -lt 1024 -or $port -gt 65535) { throw 'Ports must be between 1024 and 65535' }
    $listener = [System.Net.Sockets.TcpListener]::new([System.Net.IPAddress]::Loopback, $port)
    try { $listener.Start() } finally { $listener.Stop() }
}
if ($WebPort -eq $BackendPort) { throw 'Frontend and backend ports must differ' }
$jar = Join-Path $projectRoot 'target/mini-mall-0.0.1-SNAPSHOT.jar'
$dist = Join-Path $settings.frontendPath 'dist'
foreach ($file in @($jar, (Join-Path $dist 'index.html'), $settings.javaPath, $settings.nginxPath)) {
    if (!(Test-Path -LiteralPath $file)) { throw "Required file missing: $file" }
}
$runtime = Join-Path $privateRoot 'runtime'
$statePath = Join-Path $privateRoot 'state.json'
if (Test-Path -LiteralPath $statePath) {
    $old = Get-Content -LiteralPath $statePath -Raw | ConvertFrom-Json
    foreach ($processId in @($old.backendPid, $old.nginxPid)) {
        if ($processId -and (Get-Process -Id $processId -ErrorAction SilentlyContinue)) {
            throw 'Saved local demo process is still running; run stop.ps1 first'
        }
    }
}
New-Item -ItemType Directory -Force (Join-Path $runtime 'logs'), (Join-Path $runtime 'conf') | Out-Null
foreach ($folder in @('temp/client_body_temp', 'temp/proxy_temp', 'temp/fastcgi_temp', 'temp/uwsgi_temp', 'temp/scgi_temp')) { New-Item -ItemType Directory -Force (Join-Path $runtime $folder) | Out-Null }
$webRoot = [System.IO.Path]::GetFullPath((Join-Path $runtime 'frontend'))
$runtimeFull = [System.IO.Path]::GetFullPath($runtime).TrimEnd('\') + '\'
if (!$webRoot.StartsWith($runtimeFull, [System.StringComparison]::OrdinalIgnoreCase)) { throw 'Invalid runtime frontend path' }
if (Test-Path -LiteralPath $webRoot) { Remove-Item -LiteralPath $webRoot -Recurse -Force }
New-Item -ItemType Directory -Force $webRoot | Out-Null
Copy-Item -Path (Join-Path $dist '*') -Destination $webRoot -Recurse -Force
$nginxDir = Split-Path -Parent $settings.nginxPath
$config = Get-Content -LiteralPath (Join-Path $PSScriptRoot 'nginx.conf.template') -Raw
$config = $config.Replace('@@MIME_TYPES@@', ((Join-Path $nginxDir 'conf/mime.types') -replace '\\', '/'))
$config = $config.Replace('@@FRONTEND_ROOT@@', ($webRoot -replace '\\', '/'))
$config = $config.Replace('@@WEB_PORT@@', [string]$WebPort).Replace('@@BACKEND_PORT@@', [string]$BackendPort)
$nginxConfig = Join-Path $runtime 'conf/nginx.conf'
[System.IO.File]::WriteAllText($nginxConfig, $config, [System.Text.UTF8Encoding]::new($false))
$prefix = ($runtime -replace '\\', '/') + '/'
& $settings.nginxPath -p $prefix -c 'conf/nginx.conf' -t
if ($LASTEXITCODE -ne 0) { throw 'Nginx configuration check failed' }
$marker = '-Dmini.mall.local-demo=' + $settings.owner
$demoConfig = (Join-Path $privateRoot 'application-demo.yml') -replace '\\', '/'
$javaArgs = @($marker, '-jar', ('"' + $jar + '"'), '--spring.profiles.active=local-demo',
    ('--spring.config.additional-location="file:' + $demoConfig + '"'),
    ('--server.address=127.0.0.1'), ('--server.port=' + $BackendPort))
$backend = Start-Process -FilePath $settings.javaPath -ArgumentList $javaArgs -WorkingDirectory $projectRoot `
    -WindowStyle Hidden -PassThru -RedirectStandardOutput (Join-Path $runtime 'logs/backend.log') `
    -RedirectStandardError (Join-Path $runtime 'logs/backend-error.log')
$state = [ordered]@{ backendPid = $backend.Id; nginxPid = 0; owner = $settings.owner; webPort = $WebPort; backendPort = $BackendPort; prefix = $prefix }
$state | ConvertTo-Json | Set-Content -LiteralPath $statePath -Encoding UTF8
try {
    $ready = $false
    for ($attempt = 0; $attempt -lt 45; $attempt++) {
        if ($backend.HasExited) { throw 'Backend exited; inspect .local/deploy/runtime/logs' }
        try {
            $response = Invoke-WebRequest -Uri ("http://127.0.0.1:$BackendPort/products?pageNum=1&pageSize=1") -TimeoutSec 2 -UseBasicParsing
            if ($response.StatusCode -eq 200) { $ready = $true; break }
        } catch { Start-Sleep -Milliseconds 500 }
    }
    if (!$ready) { throw 'Backend did not become ready' }
    $nginx = Start-Process -FilePath $settings.nginxPath -ArgumentList @('-p', ('"' + $prefix + '"'), '-c', 'conf/nginx.conf') `
        -WorkingDirectory $runtime -WindowStyle Hidden -PassThru -RedirectStandardOutput (Join-Path $runtime 'logs/nginx-stdout.log') -RedirectStandardError (Join-Path $runtime 'logs/nginx-stderr.log')
    $state.nginxPid = $nginx.Id
    $state | ConvertTo-Json | Set-Content -LiteralPath $statePath -Encoding UTF8
    for ($attempt = 0; $attempt -lt 150; $attempt++) {
        $pidPath = Join-Path $runtime 'logs/nginx.pid'
        if (Test-Path -LiteralPath $pidPath) {
            $candidate = [int](Get-Content -LiteralPath $pidPath -Raw)
            if ($candidate -gt 0) { $state.nginxPid = $candidate; break }
        }
        Start-Sleep -Milliseconds 200
    }
    $state | ConvertTo-Json | Set-Content -LiteralPath $statePath -Encoding UTF8
    if (!$state.nginxPid) { throw 'Nginx did not start' }
    $response = Invoke-WebRequest -Uri ("http://127.0.0.1:$WebPort/api/products?pageNum=1&pageSize=1") -UseBasicParsing -TimeoutSec 5
    if ($response.StatusCode -ne 200) { throw 'API proxy verification failed' }
    Write-Output "Local demo ready: http://127.0.0.1:$WebPort"
} catch {
    & (Join-Path $PSScriptRoot 'stop.ps1')
    throw
}
