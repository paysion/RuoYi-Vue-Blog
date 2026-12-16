[CmdletBinding()]
param(
    [string]$EnvFile,
    [string]$DatabaseEnvFile,
    [switch]$CheckConfig,
    [switch]$ConfirmMigration
)

# 一次性数据库迁移：
#   migrate-db.cmd -CheckConfig       只检查本地和远程配置
#   migrate-db.cmd -ConfirmMigration  备份远程库并覆盖导入
#
# 全库覆盖只适合初始化或测试环境重置。正式运营后应使用增量 SQL 迁移工具。
$ErrorActionPreference = "Stop"
$deployRoot = Split-Path -Parent $PSScriptRoot
$repoRoot = Split-Path -Parent $deployRoot
if (-not $EnvFile) {
    $EnvFile = Join-Path $deployRoot "config\release.env"
}
if (-not $DatabaseEnvFile) {
    $DatabaseEnvFile = Join-Path $deployRoot "config\database.env"
}
$remoteScript = Join-Path $PSScriptRoot "remote-migrate-db.sh"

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

function Assert-Command {
    param([string]$Name)

    if (-not (Get-Command $Name -ErrorAction SilentlyContinue)) {
        throw "没有找到迁移需要的命令：$Name"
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

function Get-MigrationConfig {
    $releaseValues = Read-EnvFile -Path $EnvFile
    $databaseValues = Read-EnvFile -Path $DatabaseEnvFile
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

        LocalDbHost = Get-EnvValue $databaseValues "LOCAL_DB_HOST" "127.0.0.1"
        LocalDbPort = Get-EnvValue $databaseValues "LOCAL_DB_PORT" "3306"
        LocalDbName = Get-EnvValue $databaseValues "LOCAL_DB_NAME" "ruoyi"
        LocalDbUser = Get-EnvValue $databaseValues "LOCAL_DB_USER" "root"
        LocalDbPassword = Get-EnvValue $databaseValues "LOCAL_DB_PASSWORD"
        MysqlCommand = Get-EnvValue $databaseValues "MYSQL_COMMAND" "mysql.exe"
        MysqldumpCommand = Get-EnvValue $databaseValues "MYSQLDUMP_COMMAND" "mysqldump.exe"
        DbExcludeTables = Get-EnvValue $databaseValues "DB_EXCLUDE_TABLES"
    }

    foreach ($name in @("SshHost", "SshUser", "LocalDbHost", "LocalDbName", "LocalDbUser", "MysqlCommand", "MysqldumpCommand")) {
        if (-not $config[$name]) {
            throw "迁移配置缺少必填项：$name"
        }
    }

    foreach ($name in @("SshPort", "HealthExpectedCode", "HealthRetries", "HealthIntervalSeconds", "LocalDbPort")) {
        $numberValue = 0
        if (-not [int]::TryParse([string]$config[$name], [ref]$numberValue)) {
            throw "配置项 $name 必须是数字。"
        }
    }

    if ($config.SshKeyPath -and -not (Test-Path -LiteralPath $config.SshKeyPath)) {
        throw "SSH_KEY_PATH 指向的私钥不存在：$($config.SshKeyPath)"
    }
    if (-not (Test-Path -LiteralPath $remoteScript)) {
        throw "没有找到远程数据库迁移脚本：$remoteScript"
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

function Invoke-LocalMysql {
    param(
        [hashtable]$Config,
        [string]$Sql,
        [switch]$NoDatabase
    )

    $arguments = @(
        "--host=$($Config.LocalDbHost)",
        "--port=$($Config.LocalDbPort)",
        "--user=$($Config.LocalDbUser)",
        "--protocol=TCP",
        "-N",
        "-e",
        $Sql
    )
    if (-not $NoDatabase) {
        $arguments += [string]$Config.LocalDbName
    }

    $previousPassword = $env:MYSQL_PWD
    $env:MYSQL_PWD = [string]$Config.LocalDbPassword
    try {
        $output = @(& ([string]$Config.MysqlCommand) @arguments)
        if ($LASTEXITCODE -ne 0) {
            throw "本地 MySQL 查询失败，退出码 $LASTEXITCODE"
        }
        return $output
    }
    finally {
        if ($null -eq $previousPassword) {
            Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
        }
        else {
            $env:MYSQL_PWD = $previousPassword
        }
    }
}

function Test-RemoteReady {
    param([hashtable]$Config)

    $sshArguments = Get-SshArgumentList $Config
    $target = "$($Config.SshUser)@$($Config.SshHost)"
    $remoteCommand = "sudo -n test -r '$($Config.RemoteAppDir)/config/ruoyi.env' && " +
        "command -v mysql >/dev/null && command -v mysqldump >/dev/null && " +
        "systemctl cat '$($Config.ServiceName)' >/dev/null && echo REMOTE_READY"
    $output = @(& ([string]$Config.SshCommand) @($sshArguments + @($target, $remoteCommand)))
    if ($LASTEXITCODE -ne 0 -or ($output -join "`n") -notmatch "REMOTE_READY") {
        throw "远程迁移环境检查失败。"
    }
}

function Get-LocalMigrationData {
    param([hashtable]$Config)

    $tableOutput = Invoke-LocalMysql -Config $Config -Sql "SELECT TABLE_NAME FROM information_schema.tables WHERE table_schema = DATABASE() AND table_type = 'BASE TABLE' ORDER BY TABLE_NAME"
    $excluded = @()
    if ($Config.DbExcludeTables) {
        $excluded = @($Config.DbExcludeTables -split "," | ForEach-Object { $_.Trim() } | Where-Object { $_ })
    }
    foreach ($tableName in $excluded) {
        if ($tableName -notmatch "^[A-Za-z0-9_]+$") {
            throw "排除表名格式不正确：$tableName"
        }
    }

    $tables = @($tableOutput | ForEach-Object { ([string]$_).Trim() } | Where-Object {
        $_ -and ($excluded -notcontains $_)
    })
    if (-not $tables.Count) {
        throw "本地数据库没有可迁移的表。"
    }

    $countParts = foreach ($tableName in $tables) {
        if ($tableName -notmatch "^[A-Za-z0-9_]+$") {
            throw "表名格式不正确：$tableName"
        }
        "SELECT '$tableName', COUNT(*) FROM ``$tableName``"
    }
    $countSql = ($countParts -join " UNION ALL ") + " ORDER BY 1"
    $counts = @(Invoke-LocalMysql -Config $Config -Sql $countSql | ForEach-Object {
        if ([string]$_ -notmatch "^([^\t]+)\t([0-9]+)$") {
            throw "无法解析本地表行数：$_"
        }
        "$($matches[1])`t$($matches[2])"
    })
    if ($counts.Count -ne $tables.Count) {
        throw "本地表数量与行数结果数量不一致。"
    }

    return [pscustomobject]@{
        Tables = $tables
        Excluded = $excluded
        Counts = $counts
    }
}

function New-LocalDatabaseDump {
    param(
        [hashtable]$Config,
        [pscustomobject]$MigrationData,
        [string]$DumpPath,
        [string]$CountsPath,
        [string]$ErrorPath
    )

    $utf8NoBom = New-Object System.Text.UTF8Encoding($false)
    [IO.File]::WriteAllText($CountsPath, (($MigrationData.Counts -join "`n") + "`n"), $utf8NoBom)

    $arguments = @(
        "--host=$($Config.LocalDbHost)",
        "--port=$($Config.LocalDbPort)",
        "--user=$($Config.LocalDbUser)",
        "--protocol=TCP",
        "--single-transaction",
        "--quick",
        "--lock-tables=false",
        "--default-character-set=utf8mb4",
        "--hex-blob",
        "--no-tablespaces",
        "--set-gtid-purged=OFF",
        "--result-file=$DumpPath"
    )
    foreach ($tableName in $MigrationData.Excluded) {
        $arguments += "--ignore-table=$($Config.LocalDbName).$tableName"
    }
    $arguments += [string]$Config.LocalDbName

    $previousPassword = $env:MYSQL_PWD
    $env:MYSQL_PWD = [string]$Config.LocalDbPassword
    try {
        $process = Start-Process `
            -FilePath ([string]$Config.MysqldumpCommand) `
            -ArgumentList $arguments `
            -NoNewWindow `
            -Wait `
            -PassThru `
            -RedirectStandardError $ErrorPath
        if ($process.ExitCode -ne 0) {
            $errorText = ""
            if (Test-Path -LiteralPath $ErrorPath) {
                $errorText = Get-Content -LiteralPath $ErrorPath -Raw
            }
            throw "本地数据库导出失败：$errorText"
        }
    }
    finally {
        if ($null -eq $previousPassword) {
            Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
        }
        else {
            $env:MYSQL_PWD = $previousPassword
        }
    }

    if (-not (Test-Path -LiteralPath $DumpPath) -or (Get-Item -LiteralPath $DumpPath).Length -eq 0) {
        throw "本地数据库 dump 为空。"
    }
    $tail = (Get-Content -LiteralPath $DumpPath -Tail 3) -join "`n"
    if ($tail -notmatch "Dump completed") {
        throw "本地数据库 dump 不完整。"
    }
}

function Invoke-RemoteMigration {
    param(
        [hashtable]$Config,
        [string]$DumpPath,
        [string]$CountsPath,
        [int]$ExpectedTableCount
    )

    $migrationId = "$(Get-Date -Format 'yyyyMMdd-HHmmss')-$([Guid]::NewGuid().ToString('N').Substring(0, 8))"
    $remoteDump = "/tmp/ruoyi-db-$migrationId.sql"
    $remoteCounts = "/tmp/ruoyi-db-$migrationId.counts"
    $remoteMigrateScript = "/tmp/ruoyi-db-$migrationId-migrate.sh"
    $target = "$($Config.SshUser)@$($Config.SshHost)"
    $sshArguments = Get-SshArgumentList $Config
    $scpArguments = Get-ScpArgumentList $Config

    Write-Host "正在上传本地数据库 dump..."
    Invoke-External ([string]$Config.ScpCommand) ($scpArguments + @($DumpPath, "${target}:${remoteDump}"))
    Invoke-External ([string]$Config.ScpCommand) ($scpArguments + @($CountsPath, "${target}:${remoteCounts}"))
    Invoke-External ([string]$Config.ScpCommand) ($scpArguments + @($remoteScript, "${target}:${remoteMigrateScript}"))

    $remoteArguments = @(
        (ConvertTo-ShellLiteral $remoteMigrateScript)
        (ConvertTo-ShellLiteral "--dump")
        (ConvertTo-ShellLiteral $remoteDump)
        (ConvertTo-ShellLiteral "--counts")
        (ConvertTo-ShellLiteral $remoteCounts)
        (ConvertTo-ShellLiteral "--expected-table-count")
        (ConvertTo-ShellLiteral ([string]$ExpectedTableCount))
        (ConvertTo-ShellLiteral "--migration-id")
        (ConvertTo-ShellLiteral $migrationId)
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
    ) -join " "

    $remoteCommand = "exec sudo -n bash $remoteArguments"
    Write-Host "正在执行远程数据库迁移：$migrationId"
    Invoke-External ([string]$Config.SshCommand) ($sshArguments + @($target, $remoteCommand))
}

try {
    $config = Get-MigrationConfig
    foreach ($commandName in @($config.MysqlCommand, $config.MysqldumpCommand, $config.SshCommand, $config.ScpCommand)) {
        Assert-Command ([string]$commandName)
    }

    $localVersion = (Invoke-LocalMysql -Config $config -Sql "SELECT VERSION(), DATABASE()" | Select-Object -First 1)
    Write-Host "本地数据库：$localVersion"
    Test-RemoteReady -Config $config
    Write-Host "远程数据库迁移环境检查通过。"

    if ($CheckConfig) {
        Write-Host "数据库迁移配置检查通过。"
        exit 0
    }
    if (-not $ConfirmMigration) {
        throw "该操作会覆盖远程数据库。请在确认本地数据后使用 -ConfirmMigration 参数。"
    }

    $migrationData = Get-LocalMigrationData -Config $config
    Write-Host "本地待迁移表：$($migrationData.Tables.Count)"
    if ($migrationData.Excluded.Count) {
        Write-Host "排除表：$($migrationData.Excluded -join ', ')"
    }

    $tempRoot = Join-Path ([IO.Path]::GetTempPath()) "ruoyi-db-migration-$([Guid]::NewGuid().ToString('N'))"
    New-Item -ItemType Directory -Path $tempRoot | Out-Null
    $dumpPath = Join-Path $tempRoot "ruoyi-local.sql"
    $countsPath = Join-Path $tempRoot "ruoyi-counts.tsv"
    $errorPath = Join-Path $tempRoot "mysqldump-error.log"

    try {
        Write-Host "正在导出本地数据库..."
        New-LocalDatabaseDump `
            -Config $config `
            -MigrationData $migrationData `
            -DumpPath $dumpPath `
            -CountsPath $countsPath `
            -ErrorPath $errorPath
        Write-Host "本地数据库 dump：$([math]::Round((Get-Item -LiteralPath $dumpPath).Length / 1MB, 2)) MB"
        Invoke-RemoteMigration `
            -Config $config `
            -DumpPath $dumpPath `
            -CountsPath $countsPath `
            -ExpectedTableCount $migrationData.Tables.Count
    }
    finally {
        if (Test-Path -LiteralPath $tempRoot) {
            Remove-Item -LiteralPath $tempRoot -Recurse -Force
        }
    }

    Write-Host "数据库迁移流程执行完成。"
}
catch {
    Write-Error $_.Exception.Message
    exit 1
}
