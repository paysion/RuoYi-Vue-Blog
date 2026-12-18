[CmdletBinding()]
param(
    [string]$EnvFile,
    [switch]$BuildOnly,
    [switch]$SkipBuild,
    [switch]$RunTests,
    [switch]$CheckConfig
)

# 一键发布入口：
#   release.cmd                 完整发布
#   release.cmd -CheckConfig    只检查 release.env
#   release.cmd -BuildOnly      只构建和打包，不连接服务器
#   release.cmd -SkipBuild      跳过构建，使用现有 target/dist
$ErrorActionPreference = "Stop"
$deployRoot = Split-Path -Parent $PSScriptRoot
if (-not $EnvFile) {
    $EnvFile = Join-Path $deployRoot "config\release.env"
}

$repoRoot = Split-Path -Parent $deployRoot
$artifactRoot = Join-Path $repoRoot "artifacts"
$remoteScript = Join-Path $PSScriptRoot "remote-deploy.sh"

# 执行外部命令，例如 Maven、npm、ssh、scp。
# 只要退出码不是 0，就立即终止发布。
function Invoke-External {
    param(
        [Parameter(Mandatory = $true)]
        [string]$FilePath,
        [Parameter(Mandatory = $false)]
        [string[]]$ArgumentList = @()
    )

    & $FilePath @ArgumentList
    if ($LASTEXITCODE -ne 0) {
        throw "命令执行失败，退出码 $LASTEXITCODE：$FilePath $($ArgumentList -join ' ')"
    }
}

# 查找符合项目要求的 JDK。
# 优先级：release.env 的 JAVA_HOME、系统 JAVA_HOME、PATH。
function Find-Jdk {
    param(
        [string]$ConfiguredJavaHome,
        [string]$RequiredMajorVersion
    )

    $candidates = New-Object System.Collections.Generic.List[string]
    if ($ConfiguredJavaHome) {
        $candidates.Add($ConfiguredJavaHome)
    }
    if ($env:JAVA_HOME) {
        $candidates.Add($env:JAVA_HOME)
    }

    $javaCommand = Get-Command "java.exe" -ErrorAction SilentlyContinue
    if ($javaCommand) {
        $candidates.Add((Split-Path -Parent (Split-Path -Parent $javaCommand.Source)))
    }

    foreach ($candidate in ($candidates | Select-Object -Unique)) {
        $javaExe = Join-Path $candidate "bin\java.exe"
        if (-not (Test-Path -LiteralPath $javaExe)) {
            if ($ConfiguredJavaHome -and $candidate -eq $ConfiguredJavaHome) {
                throw "JAVA_HOME 指向的 JDK 不存在：$ConfiguredJavaHome"
            }
            continue
        }

        $previousErrorPreference = $ErrorActionPreference
        $ErrorActionPreference = "Continue"
        try {
            $versionText = (& $javaExe -version 2>&1 | Out-String)
        }
        finally {
            $ErrorActionPreference = $previousErrorPreference
        }
        $escapedMajorVersion = [Regex]::Escape($RequiredMajorVersion)
        if ($versionText -match "version `"$escapedMajorVersion\.") {
            return (Resolve-Path -LiteralPath $candidate).Path
        }
    }

    throw "没有找到 JDK $RequiredMajorVersion。请在 release.env 或系统环境变量中配置 JAVA_HOME。"
}

# 检查脚本依赖的命令是否存在。
function Assert-Command {
    param([string]$Name)

    if (-not (Get-Command $Name -ErrorAction SilentlyContinue)) {
        throw "没有找到发布需要的命令：$Name"
    }
}

# 计算发布包的 SHA256，用于之后核对文件是否完整。
function Get-Sha256 {
    param([string]$Path)

    $stream = [IO.File]::OpenRead($Path)
    $sha256 = [Security.Cryptography.SHA256]::Create()
    try {
        return ([BitConverter]::ToString($sha256.ComputeHash($stream))).Replace("-", "").ToLowerInvariant()
    }
    finally {
        $sha256.Dispose()
        $stream.Dispose()
    }
}

# 编译后端、安装前端依赖并生成生产环境前端文件。
function Build-Release {
    param([hashtable]$Config)

    Assert-Command ([string]$Config.MavenCommand)
    Assert-Command ([string]$Config.PnpmCommand)

    $jdkHome = Find-Jdk `
        -ConfiguredJavaHome ([string]$Config.JavaHome) `
        -RequiredMajorVersion ([string]$Config.JavaMajorVersion)
    $env:JAVA_HOME = $jdkHome
    Write-Host "使用的 JAVA_HOME：$jdkHome"

    $mavenArgs = @("clean", "package")
    if (-not $RunTests) {
        $mavenArgs += "-DskipTests"
    }

    Write-Host "开始构建后端..."
    Push-Location $repoRoot
    try {
        Invoke-External ([string]$Config.MavenCommand) $mavenArgs
    }
    finally {
        Pop-Location
    }

    Write-Host "开始安装前端依赖..."
    Push-Location (Join-Path $repoRoot "frontend")
    try {
        Invoke-External ([string]$Config.PnpmCommand) @("install", "--frozen-lockfile")
        Write-Host "开始构建门户端和管理端..."
        Invoke-External ([string]$Config.PnpmCommand) @("run", "build")
    }
    finally {
        Pop-Location
    }
}

# 把 JAR 和前端 dist 组装成发布压缩包。
# 发布包只包含程序文件，不包含数据库密码、服务器配置和上传文件。
function New-ReleasePackage {
    param([hashtable]$Config)

    $jarPath = Join-Path $repoRoot "ruoyi-admin\target\ruoyi-admin.jar"
    $portalPath = Join-Path $repoRoot "frontend\dist\portal"
    $adminPath = Join-Path $repoRoot "frontend\dist\admin"

    if (-not (Test-Path -LiteralPath $jarPath)) {
        throw "没有找到后端 JAR：$jarPath"
    }
    if (-not (Test-Path -LiteralPath (Join-Path $portalPath "index.html"))) {
        throw "没有找到门户端构建结果：$portalPath"
    }
    if (-not (Test-Path -LiteralPath (Join-Path $adminPath "index.html"))) {
        throw "没有找到管理端构建结果：$adminPath"
    }

    $commit = (& git -C $repoRoot rev-parse --short HEAD).Trim()
    if ($LASTEXITCODE -ne 0) {
        throw "无法读取当前 Git 提交号。"
    }

    $dirty = $false
    $status = @(& git -C $repoRoot status --porcelain)
    if ($LASTEXITCODE -ne 0) {
        throw "无法读取当前 Git 状态。"
    }
    if ($status.Count -gt 0) {
        $dirty = $true
    }

    $releaseId = "$(Get-Date -Format 'yyyyMMdd-HHmmss')-$commit"
    if ($dirty) {
        $releaseId += "-dirty"
    }

    New-Item -ItemType Directory -Path $artifactRoot -Force | Out-Null

    # 临时目录放在系统 temp 中，打包成功或失败都会清理。
    $stageDir = Join-Path ([IO.Path]::GetTempPath()) "ruoyi-blog-release-$([Guid]::NewGuid().ToString('N'))"
    $appStage = Join-Path $stageDir "app"
    $frontendStage = Join-Path $stageDir "frontend"
    $archivePath = Join-Path $artifactRoot "ruoyi-blog-latest.tar.gz"
    $checksumPath = "$archivePath.sha256"
    $temporaryArchive = Join-Path $artifactRoot ".ruoyi-blog-latest-$([Guid]::NewGuid().ToString('N')).tmp"

    Write-Host "正在生成发布包：$releaseId"
    try {
        New-Item -ItemType Directory -Path $appStage -Force | Out-Null
        Copy-Item -LiteralPath $jarPath -Destination (Join-Path $appStage "ruoyi-admin.jar")
        New-Item -ItemType Directory -Path $frontendStage -Force | Out-Null
        Get-ChildItem -LiteralPath $portalPath -Force |
            Copy-Item -Destination $frontendStage -Recurse -Force
        $adminStage = Join-Path $frontendStage "admin"
        New-Item -ItemType Directory -Path $adminStage -Force | Out-Null
        Get-ChildItem -LiteralPath $adminPath -Force |
            Copy-Item -Destination $adminStage -Recurse -Force

        $versionText = @(
            "releaseId=$releaseId"
            "commit=$commit"
            "dirty=$($dirty.ToString().ToLowerInvariant())"
            "builtAtUtc=$((Get-Date).ToUniversalTime().ToString('o'))"
        ) -join [Environment]::NewLine
        Set-Content -LiteralPath (Join-Path $stageDir "VERSION") -Value $versionText -Encoding ASCII

        Assert-Command ([string]$Config.TarCommand)
        Push-Location $stageDir
        try {
            Invoke-External ([string]$Config.TarCommand) @("-czf", $temporaryArchive, ".")
        }
        finally {
            Pop-Location
        }

        # 打包成功后再覆盖 latest，避免留下半截压缩包。
        Move-Item -LiteralPath $temporaryArchive -Destination $archivePath -Force
        $hash = Get-Sha256 -Path $archivePath
        Set-Content -LiteralPath $checksumPath -Value "$hash  $([IO.Path]::GetFileName($archivePath))" -Encoding ASCII
    }
    finally {
        if (Test-Path -LiteralPath $stageDir) {
            Remove-Item -LiteralPath $stageDir -Recurse -Force
        }
        if (Test-Path -LiteralPath $temporaryArchive) {
            Remove-Item -LiteralPath $temporaryArchive -Force
        }
    }

    [pscustomobject]@{
        ReleaseId = $releaseId
        ArchivePath = $archivePath
        ChecksumPath = $checksumPath
    }
}

# 读取 release.env。
# 支持空行、以 # 开头的注释、KEY=VALUE，以及用引号包住的路径。
function Read-EnvFile {
    param([string]$Path)

    if (-not (Test-Path -LiteralPath $Path)) {
        throw "没有找到发布配置文件：$Path"
    }

    $values = @{}
    # 显式按 UTF-8 读取，避免 Windows PowerShell 5.1 把中文注释当成 ANSI。
    $fileText = [Text.Encoding]::UTF8.GetString([IO.File]::ReadAllBytes($Path))
    foreach ($rawLine in ($fileText -split "\r?\n")) {
        $line = $rawLine.Trim()
        if (-not $line -or $line.StartsWith("#")) {
            continue
        }

        $separatorIndex = $line.IndexOf("=")
        if ($separatorIndex -le 0) {
            throw "配置文件格式错误（${Path}）：$rawLine"
        }

        $name = $line.Substring(0, $separatorIndex).Trim()
        $value = $line.Substring($separatorIndex + 1).Trim()
        if ($value.Length -ge 2) {
            $first = $value.Substring(0, 1)
            $last = $value.Substring($value.Length - 1, 1)
            if (($first -eq '"' -and $last -eq '"') -or
                ($first -eq "'" -and $last -eq "'")) {
                $value = $value.Substring(1, $value.Length - 2)
            }
        }

        $values[$name] = $value
    }

    return $values
}

# 读取一个配置值。
# 优先使用 release.env；如果文件中为空，再读取 Windows 环境变量。
function Get-EnvValue {
    param(
        [hashtable]$Values,
        [string]$Name,
        [string]$DefaultValue = ""
    )

    if ($Values.ContainsKey($Name) -and $Values[$Name]) {
        return [string]$Values[$Name]
    }

    $processValue = [Environment]::GetEnvironmentVariable($Name)
    if ($processValue) {
        return $processValue
    }

    return $DefaultValue
}

# 把 release.env 转换成脚本内部使用的配置对象，并检查必填项和数字格式。
function Get-DeployConfig {
    param([switch]$RequireSsh)

    $values = Read-EnvFile -Path $EnvFile
    $config = @{
        SshHost = Get-EnvValue $values "SSH_HOST"
        SshUser = Get-EnvValue $values "SSH_USER" "ubuntu"
        SshPort = Get-EnvValue $values "SSH_PORT" "22"
        SshKeyPath = Get-EnvValue $values "SSH_KEY_PATH"
        RemoteAppDir = Get-EnvValue $values "REMOTE_APP_DIR" "/opt/ruoyi-blog"
        ServiceName = Get-EnvValue $values "SERVICE_NAME" "ruoyi-blog"
        ServiceUser = Get-EnvValue $values "SERVICE_USER" "ubuntu"
        ServiceGroup = Get-EnvValue $values "SERVICE_GROUP" "ubuntu"
        HealthCheckUrl = Get-EnvValue $values "HEALTH_CHECK_URL" "http://127.0.0.1:8086/captchaImage"
        HealthExpectedCode = Get-EnvValue $values "HEALTH_EXPECTED_CODE" "200"
        HealthRetries = Get-EnvValue $values "HEALTH_RETRIES" "45"
        HealthIntervalSeconds = Get-EnvValue $values "HEALTH_INTERVAL_SECONDS" "2"
        KeepBackups = Get-EnvValue $values "KEEP_BACKUPS" "5"
        JavaHome = Get-EnvValue $values "JAVA_HOME"
        JavaMajorVersion = Get-EnvValue $values "JAVA_MAJOR_VERSION" "17"
        MavenCommand = Get-EnvValue $values "MAVEN_COMMAND" "mvn.cmd"
        PnpmCommand = Get-EnvValue $values "PNPM_COMMAND" "pnpm.cmd"
        TarCommand = Get-EnvValue $values "TAR_COMMAND" "tar.exe"
        SshCommand = Get-EnvValue $values "SSH_COMMAND" "ssh.exe"
        ScpCommand = Get-EnvValue $values "SCP_COMMAND" "scp.exe"
    }

    if ($RequireSsh) {
        $requiredValues = @{
            SSH_HOST = "SshHost"
            SSH_USER = "SshUser"
        }
        foreach ($requiredName in $requiredValues.Keys) {
            if (-not $config[$requiredValues[$requiredName]]) {
                throw "配置文件缺少必填项：$requiredName（$EnvFile）"
            }
        }
    }

    foreach ($numberName in @("SshPort", "HealthExpectedCode", "HealthRetries", "HealthIntervalSeconds", "KeepBackups")) {
        $numberValue = 0
        if (-not [int]::TryParse([string]$config[$numberName], [ref]$numberValue)) {
            throw "配置项 $numberName 必须是数字（$EnvFile）"
        }
    }

    if (-not ($config.SshPort -ge 1 -and $config.SshPort -le 65535)) {
        throw "SSH_PORT 必须在 1 到 65535 之间。"
    }

    if ($config.SshKeyPath -and -not (Test-Path -LiteralPath $config.SshKeyPath)) {
        throw "SSH_KEY_PATH 指向的密钥文件不存在：$($config.SshKeyPath)"
    }

    return $config
}

# 把参数安全地转换成 Bash 单引号字符串，避免路径中的特殊字符破坏命令。
function ConvertTo-ShellLiteral {
    param([string]$Value)

    return "'" + $Value.Replace("'", "'\''") + "'"
}

# 上传发布包，并调用服务器上的 remote-deploy.sh 完成替换、重启和回滚。
function Deploy-Release {
    param(
        [pscustomobject]$Package,
        [hashtable]$Config
    )

    Assert-Command ([string]$Config.SshCommand)
    Assert-Command ([string]$Config.ScpCommand)

    if (-not (Test-Path -LiteralPath $remoteScript)) {
        throw "没有找到远程部署脚本：$remoteScript"
    }

    $remoteArchive = "/tmp/ruoyi-blog-$($Package.ReleaseId).tar.gz"
    $remoteDeployScript = "/tmp/ruoyi-blog-$($Package.ReleaseId)-deploy.sh"
    $target = "$($Config.SshUser)@$($Config.SshHost)"

    $scpArgs = @()
    if ([int]$Config.SshPort -ne 22) {
        $scpArgs += @("-P", [string]$Config.SshPort)
    }
    if ($Config.SshKeyPath) {
        $scpArgs += @("-i", [string]$Config.SshKeyPath)
        $scpArgs += @("-o", "IdentitiesOnly=yes")
    }
    $scpArgs += @("-o", "ConnectTimeout=15")

    $sshArgs = @()
    if ([int]$Config.SshPort -ne 22) {
        $sshArgs += @("-p", [string]$Config.SshPort)
    }
    if ($Config.SshKeyPath) {
        $sshArgs += @("-i", [string]$Config.SshKeyPath)
        $sshArgs += @("-o", "IdentitiesOnly=yes")
    }
    $sshArgs += @("-o", "ConnectTimeout=15")

    Write-Host "正在上传发布包：$($Package.ReleaseId)..."
    Invoke-External ([string]$Config.ScpCommand) ($scpArgs + @($Package.ArchivePath, "${target}:${remoteArchive}"))
    Invoke-External ([string]$Config.ScpCommand) ($scpArgs + @($remoteScript, "${target}:${remoteDeployScript}"))

    $remoteArgs = @(
        (ConvertTo-ShellLiteral $remoteDeployScript)
        (ConvertTo-ShellLiteral "--archive")
        (ConvertTo-ShellLiteral $remoteArchive)
        (ConvertTo-ShellLiteral "--release-id")
        (ConvertTo-ShellLiteral $Package.ReleaseId)
        (ConvertTo-ShellLiteral "--app-dir")
        (ConvertTo-ShellLiteral ([string]$Config.RemoteAppDir))
        (ConvertTo-ShellLiteral "--service")
        (ConvertTo-ShellLiteral ([string]$Config.ServiceName))
        (ConvertTo-ShellLiteral "--service-user")
        (ConvertTo-ShellLiteral ([string]$Config.ServiceUser))
        (ConvertTo-ShellLiteral "--service-group")
        (ConvertTo-ShellLiteral ([string]$Config.ServiceGroup))
        (ConvertTo-ShellLiteral "--health-url")
        (ConvertTo-ShellLiteral ([string]$Config.HealthCheckUrl))
        (ConvertTo-ShellLiteral "--health-expected-code")
        (ConvertTo-ShellLiteral ([string]$Config.HealthExpectedCode))
        (ConvertTo-ShellLiteral "--health-retries")
        (ConvertTo-ShellLiteral ([string]$Config.HealthRetries))
        (ConvertTo-ShellLiteral "--health-interval")
        (ConvertTo-ShellLiteral ([string]$Config.HealthIntervalSeconds))
        (ConvertTo-ShellLiteral "--keep-backups")
        (ConvertTo-ShellLiteral ([string]$Config.KeepBackups))
    ) -join " "

    $runRemote = "exec bash $remoteArgs"
    $remoteCommand = 'if [ "$(id -u)" -eq 0 ]; then ' +
        $runRemote +
        '; else exec sudo -n bash ' +
        $remoteArgs +
        '; fi'

    Write-Host "正在远程安装到：$target..."
    Invoke-External ([string]$Config.SshCommand) ($sshArgs + @($target, $remoteCommand))

    Write-Host ""
    Write-Host "发布成功。"
    Write-Host "版本：$($Package.ReleaseId)"
    Write-Host "发布包：$($Package.ArchivePath)"
}

$deployConfig = Get-DeployConfig -RequireSsh:(-not $BuildOnly)

if ($CheckConfig) {
    Write-Host "发布配置检查通过：$EnvFile"
    Write-Host "目标服务器：$($deployConfig.SshUser)@$($deployConfig.SshHost):$($deployConfig.SshPort)"
    exit 0
}

if (-not $SkipBuild) {
    Build-Release -Config $deployConfig
}

$package = New-ReleasePackage -Config $deployConfig
Write-Host "发布包位置：$($package.ArchivePath)"

if (-not $BuildOnly) {
    Deploy-Release -Package $package -Config $deployConfig
    exit 0
}

Write-Host "仅构建模式执行完成。"
