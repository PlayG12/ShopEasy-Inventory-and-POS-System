# 启动后端：自动定位 JDK 21，加载 server/config/application-local.yml
# 错误码说明见 README「启动脚本错误码」
$ErrorActionPreference = 'Stop'

function Write-Step([int]$Number, [string]$Text) {
    Write-Host "[$Number] $Text" -ForegroundColor Cyan
}

function Fail([string]$Code, [string]$Message, [string]$Hint) {
    Write-Host ''
    Write-Host "[$Code] $Message" -ForegroundColor Red
    if ($Hint) {
        Write-Host "      $Hint" -ForegroundColor Yellow
    }
    exit 1
}

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$serverDir = Join-Path $root 'server'
$pomFile = Join-Path $serverDir 'pom.xml'
$localConfig = Join-Path $serverDir 'config\application-local.yml'

Write-Host '========================================' -ForegroundColor DarkGray
Write-Host ' ShopEasy 后端启动' -ForegroundColor White
Write-Host '========================================' -ForegroundColor DarkGray

# E001：项目文件缺失
Write-Step 1 '检查项目文件'
if (-not (Test-Path $pomFile)) {
    Fail 'E001' '未找到 server\pom.xml。' '请在项目根目录执行本脚本，并确认 run-server.ps1 与 server 目录同级。'
}

# E002：JDK 21 未配置
Write-Step 2 '检查 JDK 21'
$candidates = @()
if ($env:JAVA_HOME) {
    $candidates += $env:JAVA_HOME
}
$candidates += Get-ChildItem 'C:\Program Files\Java' -Directory -Filter 'jdk-21*' -ErrorAction SilentlyContinue |
    Sort-Object Name -Descending |
    ForEach-Object { $_.FullName }
$candidates += Get-ChildItem 'C:\Program Files\Eclipse Adoptium' -Directory -Filter 'jdk-21*' -ErrorAction SilentlyContinue |
    Sort-Object Name -Descending |
    ForEach-Object { $_.FullName }

$jdk21 = $null
foreach ($candidate in $candidates) {
    $javaExe = Join-Path $candidate 'bin\java.exe'
    if (-not (Test-Path $javaExe)) {
        continue
    }
    $previousErrorAction = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    $versionOutput = & $javaExe -version 2>&1 | Out-String
    $ErrorActionPreference = $previousErrorAction
    if ($versionOutput -match 'version "21\.') {
        $jdk21 = $candidate
        break
    }
}

if (-not $jdk21) {
    $current = if ($env:JAVA_HOME) { $env:JAVA_HOME } else { '未设置' }
    Fail 'E002' "JDK 21 未成功配置（当前 JAVA_HOME：$current）。" '安装 JDK 21，或把 JAVA_HOME 指向 JDK 21 目录；脚本会自动扫描 C:\Program Files\Java\jdk-21*。'
}
$env:JAVA_HOME = $jdk21
Write-Host "      JAVA_HOME=$jdk21" -ForegroundColor DarkGray

# E003：Maven 未安装
Write-Step 3 '检查 Maven'
$mvn = Get-Command mvn -ErrorAction SilentlyContinue
if (-not $mvn) {
    Fail 'E003' '未找到 Maven（mvn 不在 PATH 中）。' '安装 Maven 3.8+，把 bin 目录加入 PATH 后重新打开终端。'
}

# W004：本地数据库配置缺失，仅提示
Write-Step 4 '检查本地数据库配置'
if (Test-Path $localConfig) {
    Write-Host '      已加载 server\config\application-local.yml' -ForegroundColor DarkGray
} else {
    Write-Host '      [W004] 未找到 server\config\application-local.yml，将使用环境变量或默认连接参数。' -ForegroundColor Yellow
}

# E005：端口被占用
Write-Step 5 '检查端口'
$port = if ($env:SERVER_PORT) { [int]$env:SERVER_PORT } else { 8080 }
$listener = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
if ($listener) {
    $process = Get-Process -Id $listener.OwningProcess -ErrorAction SilentlyContinue
    $processName = if ($process) { $process.ProcessName } else { '未知进程' }
    Fail 'E005' "端口 $port 已被占用（PID $($listener.OwningProcess)，进程 $processName）。" '先停止占用进程，或设置 $env:SERVER_PORT 使用其他端口（同时需调整前端代理）。'
}

# E006：Maven 启动失败
Write-Step 6 '启动后端'
Set-Location $serverDir
& $mvn.Source spring-boot:run
$exitCode = $LASTEXITCODE
if ($exitCode -ne 0) {
    Fail 'E006' "后端启动失败（mvn 退出码 $exitCode）。" '查看上方 Maven 日志；常见原因：MySQL 未启动、数据库账号密码错误、Flyway 迁移失败。'
}
