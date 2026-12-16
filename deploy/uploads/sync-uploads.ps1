[CmdletBinding()]
param(
    [string]$EnvFile,
    [string]$UploadsEnvFile,
    [switch]$CheckConfig,
    [switch]$Apply
)

# 上传文件同步：
#   sync-uploads.cmd -CheckConfig  只检查配置
#   sync-uploads.cmd -Apply        备份远程目录后，用本地文件覆盖同名文件
#
# 该操作不会删除远程独有的文件，适合首次迁移或手工补传。
$ErrorActionPreference = "Stop"
$deployRoot = Split-Path -Parent $PSScriptRoot
if (-not $EnvFile) {
    $EnvFile = Join-Path $deployRoot "config\release.env"
}
if (-not $UploadsEnvFile) {
    $UploadsEnvFile = Join-Path $deployRoot "config\uploads.env"
}
$remoteScript = Join-Path $PSScriptRoot "remote-sync-uploads.sh"

function Invoke-External {
    param(
        [string]$FilePath,
        [string[]]$ArgumentList = @()
    )

    & $FilePath @ArgumentList
    if ($LASTEXITCODE -ne 0) {
        throw "命令执行失败，退出码 $LASTEXITCODE：$FilePath $($ArgumentList -join ' ')"
    }
}

function Assert-Command {
    param([string]$Name)

    if (-not (Get-Command $Name -ErrorAction SilentlyContinue)) {
        throw "没有找到同步需要的命令：$Name"
    }
}

function Read-EnvFile {
    param([string]$Path)

    if (-not (Test-Path -LiteralPath $Path)) {
        throw "没有找到配置文件：$Path"
    }
    $values = @{}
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

function ConvertTo-ShellLiteral {
    param([string]$Value)

    return "'" + $Value.Replace("'", "'\''") + "'"
}

function Get-SyncConfig {
    $releaseValues = Read-EnvFile -Path $EnvFile
    $uploadsValues = Read-EnvFile -Path $UploadsEnvFile
    $config = @{
        SshHost = Get-EnvValue $releaseValues "SSH_HOST"
        SshUser = Get-EnvValue $releaseValues "SSH_USER" "ubuntu"
        SshPort = Get-EnvValue $releaseValues "SSH_PORT" "22"
        SshKeyPath = Get-EnvValue $releaseValues "SSH_KEY_PATH"
        RemoteAppDir = Get-EnvValue $releaseValues "REMOTE_APP_DIR" "/opt/ruoyi-blog"
        ServiceName = Get-EnvValue $releaseValues "SERVICE_NAME" "ruoyi-blog"
        ServiceUser = Get-EnvValue $releaseValues "SERVICE_USER" "ubuntu"
        ServiceGroup = Get-EnvValue $releaseValues "SERVICE_GROUP" "ubuntu"
        HealthCheckUrl = Get-EnvValue $releaseValues "HEALTH_CHECK_URL" "http://127.0.0.1:8086/captchaImage"
        HealthExpectedCode = Get-EnvValue $releaseValues "HEALTH_EXPECTED_CODE" "200"
        HealthRetries = Get-EnvValue $releaseValues "HEALTH_RETRIES" "45"
        HealthIntervalSeconds = Get-EnvValue $releaseValues "HEALTH_INTERVAL_SECONDS" "2"
        SshCommand = Get-EnvValue $releaseValues "SSH_COMMAND" "ssh.exe"
        ScpCommand = Get-EnvValue $releaseValues "SCP_COMMAND" "scp.exe"
        TarCommand = Get-EnvValue $releaseValues "TAR_COMMAND" "tar.exe"
        LocalUploadDir = Get-EnvValue $uploadsValues "LOCAL_UPLOAD_DIR"
        RemoteUploadDir = Get-EnvValue $uploadsValues "REMOTE_UPLOAD_DIR" "/opt/ruoyi-blog/uploads"
    }

    foreach ($name in @("SshHost", "SshUser", "SshCommand", "ScpCommand", "TarCommand", "LocalUploadDir", "RemoteUploadDir")) {
        if (-not $config[$name]) {
            throw "上传同步配置缺少必填项：$name"
        }
    }
    foreach ($name in @("SshPort", "HealthExpectedCode", "HealthRetries", "HealthIntervalSeconds")) {
        $numberValue = 0
        if (-not [int]::TryParse([string]$config[$name], [ref]$numberValue)) {
            throw "配置项 $name 必须是数字。"
        }
    }
    if (-not (Test-Path -LiteralPath $config.LocalUploadDir)) {
        throw "本地上传目录不存在：$($config.LocalUploadDir)"
    }
    if ($config.SshKeyPath -and -not (Test-Path -LiteralPath $config.SshKeyPath)) {
        throw "SSH_KEY_PATH 指向的私钥不存在：$($config.SshKeyPath)"
    }
    return $config
}

function Get-SshArgumentList {
    param([hashtable]$Config)

    $arguments = @()
    if ([int]$Config.SshPort -ne 22) {
        $arguments += @("-p", [string]$Config.SshPort)
    }
    if ($Config.SshKeyPath) {
        $arguments += @("-i", [string]$Config.SshKeyPath)
        $arguments += @("-o", "IdentitiesOnly=yes")
    }
    $arguments += @("-o", "ConnectTimeout=15")
    return $arguments
}

function Get-ScpArgumentList {
    param([hashtable]$Config)

    $arguments = @()
    if ([int]$Config.SshPort -ne 22) {
        $arguments += @("-P", [string]$Config.SshPort)
    }
    if ($Config.SshKeyPath) {
        $arguments += @("-i", [string]$Config.SshKeyPath)
        $arguments += @("-o", "IdentitiesOnly=yes")
    }
    $arguments += @("-o", "ConnectTimeout=15")
    return $arguments
}

function Test-RemoteReady {
    param([hashtable]$Config)

    $target = "$($Config.SshUser)@$($Config.SshHost)"
    $sshArguments = Get-SshArgumentList $Config
    $remoteCommand = "test -d '$($Config.RemoteUploadDir)' && " +
        "id '$($Config.ServiceUser)' >/dev/null && " +
        "systemctl cat '$($Config.ServiceName)' >/dev/null && " +
        "command -v tar >/dev/null && echo REMOTE_READY"
    $output = @(& ([string]$Config.SshCommand) @($sshArguments + @($target, $remoteCommand)))
    if ($LASTEXITCODE -ne 0 -or ($output -join "`n") -notmatch "REMOTE_READY") {
        throw "远程上传同步环境检查失败。"
    }
}

try {
    $config = Get-SyncConfig
    foreach ($commandName in @($config.SshCommand, $config.ScpCommand, $config.TarCommand)) {
        Assert-Command ([string]$commandName)
    }
    Test-RemoteReady -Config $config
    $localFileCount = @(Get-ChildItem -LiteralPath $config.LocalUploadDir -Recurse -File -Force).Count
    Write-Host "本地上传目录：$($config.LocalUploadDir)"
    Write-Host "远程上传目录：$($config.RemoteUploadDir)"
    Write-Host "本地文件数量：$localFileCount"
    Write-Host "上传同步环境检查通过。"

    if ($CheckConfig) {
        exit 0
    }
    if (-not $Apply) {
        throw "该操作会覆盖远程同名文件。请确认后使用 -Apply 参数。"
    }

    $syncId = "$(Get-Date -Format 'yyyyMMdd-HHmmss')-$([Guid]::NewGuid().ToString('N').Substring(0, 8))"
    $tempRoot = Join-Path ([IO.Path]::GetTempPath()) "ruoyi-upload-sync-$syncId"
    New-Item -ItemType Directory -Path $tempRoot | Out-Null
    $archivePath = Join-Path $tempRoot "uploads.tar.gz"
    $remoteArchive = "/tmp/ruoyi-uploads-$syncId.tar.gz"
    $remoteSyncScript = "/tmp/ruoyi-uploads-$syncId-sync.sh"
    $target = "$($config.SshUser)@$($config.SshHost)"
    $sshArguments = Get-SshArgumentList $config
    $scpArguments = Get-ScpArgumentList $config

    try {
        Write-Host "正在创建上传文件压缩包..."
        Invoke-External ([string]$config.TarCommand) @("-czf", $archivePath, "-C", [string]$config.LocalUploadDir, ".")
        Write-Host "正在上传文件：$([math]::Round((Get-Item -LiteralPath $archivePath).Length / 1MB, 2)) MB"
        Invoke-External ([string]$config.ScpCommand) ($scpArguments + @($archivePath, "${target}:${remoteArchive}"))
        Invoke-External ([string]$config.ScpCommand) ($scpArguments + @($remoteScript, "${target}:${remoteSyncScript}"))

        $remoteArguments = @(
            (ConvertTo-ShellLiteral $remoteSyncScript)
            (ConvertTo-ShellLiteral "--archive")
            (ConvertTo-ShellLiteral $remoteArchive)
            (ConvertTo-ShellLiteral "--sync-id")
            (ConvertTo-ShellLiteral $syncId)
            (ConvertTo-ShellLiteral "--app-dir")
            (ConvertTo-ShellLiteral ([string]$config.RemoteAppDir))
            (ConvertTo-ShellLiteral "--upload-dir")
            (ConvertTo-ShellLiteral ([string]$config.RemoteUploadDir))
            (ConvertTo-ShellLiteral "--service")
            (ConvertTo-ShellLiteral ([string]$config.ServiceName))
            (ConvertTo-ShellLiteral "--service-user")
            (ConvertTo-ShellLiteral ([string]$config.ServiceUser))
            (ConvertTo-ShellLiteral "--service-group")
            (ConvertTo-ShellLiteral ([string]$config.ServiceGroup))
            (ConvertTo-ShellLiteral "--health-url")
            (ConvertTo-ShellLiteral ([string]$config.HealthCheckUrl))
            (ConvertTo-ShellLiteral "--health-expected-code")
            (ConvertTo-ShellLiteral ([string]$config.HealthExpectedCode))
            (ConvertTo-ShellLiteral "--health-retries")
            (ConvertTo-ShellLiteral ([string]$config.HealthRetries))
            (ConvertTo-ShellLiteral "--health-interval")
            (ConvertTo-ShellLiteral ([string]$config.HealthIntervalSeconds))
        ) -join " "
        $remoteCommand = "exec sudo -n bash $remoteArguments"
        Invoke-External ([string]$config.SshCommand) ($sshArguments + @($target, $remoteCommand))
    }
    finally {
        if (Test-Path -LiteralPath $tempRoot) {
            Remove-Item -LiteralPath $tempRoot -Recurse -Force
        }
    }
    Write-Host "上传文件同步完成。"
}
catch {
    Write-Error $_.Exception.Message
    exit 1
}
