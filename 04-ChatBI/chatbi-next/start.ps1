param(
    [int]$Port = 11005
)

$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$jar = Get-ChildItem (Join-Path $root 'target\chatbi-next-*.jar') |
    Where-Object { $_.Name -notlike '*sources*' } |
    Select-Object -First 1

if (-not $jar) {
    throw "chatbi-next jar 不存在，请先执行 mvn package"
}

$healthUrl = "http://127.0.0.1:$Port/api/chatbi-next/health"
try {
    $response = Invoke-WebRequest -Uri $healthUrl -UseBasicParsing -TimeoutSec 3
    if ($response.StatusCode -eq 200) {
        Write-Output "CHATBI_NEXT_ALREADY_UP port=$Port"
        exit 0
    }
} catch {
    # 继续启动
}

$log = Join-Path $env:TEMP 'chatbi-next.log'
$err = Join-Path $env:TEMP 'chatbi-next.err'
$process = Start-Process java `
    -ArgumentList '-jar', $jar.FullName, "--server.port=$Port" `
    -RedirectStandardOutput $log `
    -RedirectStandardError $err `
    -PassThru `
    -WindowStyle Hidden

for ($i = 0; $i -lt 30; $i++) {
    Start-Sleep -Seconds 1
    try {
        $response = Invoke-WebRequest -Uri $healthUrl -UseBasicParsing -TimeoutSec 3
        if ($response.StatusCode -eq 200) {
            Write-Output "CHATBI_NEXT_STARTED pid=$($process.Id) port=$Port"
            exit 0
        }
    } catch {
        # 等待启动
    }
}

Write-Output "CHATBI_NEXT_START_FAILED pid=$($process.Id)"
Write-Output "LOG=$log"
Write-Output "ERR=$err"
exit 1
