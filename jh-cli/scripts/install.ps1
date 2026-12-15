# 久火 CLI 安装脚本（Windows PowerShell 5.1+ / PowerShell 7）：下载对应平台产物，校验 SHA-256，
# 安装到 %LOCALAPPDATA%\jiufire\bin 并加入当前用户 PATH。
# 环境变量：
#   JIUFIRE_CLI_VERSION  指定版本（默认读取 latest.txt）
#   JIUFIRE_CLI_MIRROR   下载地址根（默认 https://erp.jiufire.com/agent-cli/releases）
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
[Net.ServicePointManager]::SecurityProtocol = [Net.ServicePointManager]::SecurityProtocol -bor [Net.SecurityProtocolType]::Tls12

function Fail($message) {
    Write-Error "安装失败：$message"
    exit 1
}

$mirror = if ($env:JIUFIRE_CLI_MIRROR) { $env:JIUFIRE_CLI_MIRROR.TrimEnd('/') } else { 'https://erp.jiufire.com/agent-cli/releases' }

$arch = switch ($env:PROCESSOR_ARCHITECTURE) {
    'AMD64' { 'amd64' }
    'ARM64' { 'amd64' }  # Windows on ARM 通过 x64 仿真运行
    default { Fail "暂不支持的架构 $($env:PROCESSOR_ARCHITECTURE)" }
}

$version = $env:JIUFIRE_CLI_VERSION
if (-not $version) {
    try {
        $version = (Invoke-WebRequest -UseBasicParsing "$mirror/latest.txt").Content.Trim()
    } catch {
        Fail "无法获取最新版本：$($_.Exception.Message)"
    }
}
$version = $version.TrimStart('v')
$archive = "jiufire_${version}_windows_${arch}.zip"

$tmp = Join-Path ([IO.Path]::GetTempPath()) ("jiufire-" + [Guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $tmp | Out-Null
try {
    Write-Host "下载 jiufire $version (windows/$arch)…"
    try {
        Invoke-WebRequest -UseBasicParsing "$mirror/$version/$archive" -OutFile (Join-Path $tmp $archive)
        Invoke-WebRequest -UseBasicParsing "$mirror/$version/checksums.txt" -OutFile (Join-Path $tmp 'checksums.txt')
    } catch {
        Fail "下载失败：$($_.Exception.Message)"
    }

    $line = Get-Content (Join-Path $tmp 'checksums.txt') | Where-Object { $_ -match "\s$([Regex]::Escape($archive))$" } | Select-Object -First 1
    if (-not $line) { Fail "校验文件中没有 $archive" }
    $expected = ($line -split '\s+')[0].ToLower()
    $actual = (Get-FileHash -Algorithm SHA256 (Join-Path $tmp $archive)).Hash.ToLower()
    if ($expected -ne $actual) { Fail 'SHA-256 校验不一致' }

    Expand-Archive -Path (Join-Path $tmp $archive) -DestinationPath $tmp -Force
    $dest = Join-Path $env:LOCALAPPDATA 'jiufire\bin'
    New-Item -ItemType Directory -Path $dest -Force | Out-Null
    Copy-Item (Join-Path $tmp 'jiufire.exe') (Join-Path $dest 'jiufire.exe') -Force
    Write-Host "已安装到 $dest\jiufire.exe"

    $userPath = [Environment]::GetEnvironmentVariable('Path', 'User')
    if (-not (($userPath -split ';') -contains $dest)) {
        [Environment]::SetEnvironmentVariable('Path', ($(if ($userPath) { "$userPath;" } else { '' }) + $dest), 'User')
        Write-Host "已把 $dest 加入当前用户 PATH；已打开的终端需重新打开后生效，本次可直接使用完整路径。"
    }
    $env:Path = "$env:Path;$dest"
    Write-Host '下一步：在久火 ERP 右上角头像菜单「我的令牌」生成令牌（每个组织各生成一个），然后运行 jiufire doctor'
} finally {
    Remove-Item -Recurse -Force $tmp -ErrorAction SilentlyContinue
}
