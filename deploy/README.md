# 部署与运维

部署文件按职责分开存放，日常只需要使用对应模块的入口脚本。

## 目录结构

```text
deploy/
├── config/                         本地配置模板与私有配置
│   ├── release.env.example         发布、SSH、服务健康检查配置
│   ├── database.env.example        本地数据库迁移配置
│   └── uploads.env.example         本地上传目录配置
├── release/
│   ├── release.cmd                 日常一键发布入口
│   ├── release.ps1                 本地构建、打包和上传
│   └── remote-deploy.sh            服务器安装、重启、检查和回滚
├── database/
│   ├── migrate-db.cmd              一次性数据库覆盖迁移入口
│   ├── migrate-db.ps1              本地导出、上传和迁移控制
│   ├── remote-migrate-db.sh        远程备份、导入、校验和恢复
│   └── README.md                   数据库迁移专项说明
├── uploads/
│   ├── sync-uploads.cmd            上传文件同步入口
│   ├── sync-uploads.ps1            本地打包、上传和同步控制
│   └── remote-sync-uploads.sh      远程备份、解压和权限修正
└── README.md
```

实际使用的三个 `.env` 文件位于 `deploy/config/`，已被 Git 忽略。GitHub
只保存脚本和 `.example` 模板。

## 常用命令

### 日常发布

完整构建并发布：

```powershell
deploy\release\release.cmd
```

只检查配置：

```powershell
deploy\release\release.cmd -CheckConfig
```

只构建并生成发布包，不连接服务器：

```powershell
deploy\release\release.cmd -BuildOnly
```

使用已有 JAR 和前端 `dist`，跳过构建：

```powershell
deploy\release\release.cmd -SkipBuild
```

发布包只保留最新一份，位置为：

```text
artifacts/ruoyi-blog-latest.tar.gz
artifacts/ruoyi-blog-latest.tar.gz.sha256
```

服务器上的 `config/`、`uploads/` 和数据库不会被日常发布覆盖。

### 上传文件同步

先检查：

```powershell
deploy\uploads\sync-uploads.cmd -CheckConfig
```

确认后执行同步：

```powershell
deploy\uploads\sync-uploads.cmd -Apply
```

同步前会备份远程上传目录。同步不会删除远程独有的文件，只补充新文件并覆盖
同名文件，完成后会把目录权限修正为 `755`、文件权限修正为 `644`。

### 数据库覆盖迁移

数据库迁移是一次性独立操作，不能放进日常发布。先检查：

```powershell
deploy\database\migrate-db.cmd -CheckConfig
```

确认本地数据库是最终版本后执行：

```powershell
deploy\database\migrate-db.cmd -ConfirmMigration
```

脚本会先备份远程数据库，停止服务、导入、核对全部表的精确行数，再启动服务和
执行健康检查。失败时自动恢复远程数据库。详细说明见
[`database/README.md`](database/README.md)。

## 配置

首次使用时从模板生成本地私有配置：

```powershell
Copy-Item deploy\config\release.env.example deploy\config\release.env
Copy-Item deploy\config\database.env.example deploy\config\database.env
Copy-Item deploy\config\uploads.env.example deploy\config\uploads.env
```

三个配置文件的职责：

| 文件 | 内容 |
| --- | --- |
| `release.env` | SSH、服务器目录、systemd 服务、健康检查和本地构建工具 |
| `database.env` | 本地 MySQL 连接、mysqldump 命令和排除表 |
| `uploads.env` | 本地上传目录和远程上传目录 |

发布配置的常用字段：

| 配置项 | 说明 |
| --- | --- |
| `SSH_HOST` | 服务器 IP 或域名 |
| `SSH_USER` | SSH 登录用户，当前使用 `ubuntu` |
| `SSH_PORT` | SSH 端口，默认 `22` |
| `SSH_KEY_PATH` | `.pem` 私钥的完整路径 |
| `REMOTE_APP_DIR` | 服务器应用目录 |
| `SERVICE_NAME` | systemd 服务名称 |
| `SERVICE_USER` | systemd 运行用户，当前使用 `ubuntu` |
| `SERVICE_GROUP` | systemd 运行用户组 |
| `HEALTH_CHECK_URL` | 从服务器本机执行健康检查的地址 |
| `HEALTH_EXPECTED_CODE` | 响应 JSON 中要求的 `code` |
| `KEEP_BACKUPS` | 服务器保留的旧版本备份数量 |
| `JAVA_HOME` | 本地 JDK 17 路径，留空时自动查找 |
| `JAVA_MAJOR_VERSION` | 项目要求的 Java 主版本 |
| `MAVEN_COMMAND` | Maven 命令，默认 `mvn.cmd` |
| `NPM_COMMAND` | npm 命令，默认 `npm.cmd` |
| `TAR_COMMAND` | tar 命令，默认 `tar.exe` |
| `SSH_COMMAND` | SSH 命令，默认 `ssh.exe` |
| `SCP_COMMAND` | SCP 命令，默认 `scp.exe` |

使用 `.pem` 时填写完整的 Windows 路径：

```env
SSH_KEY_PATH=C:\Users\你的用户名\.ssh\tencent_key.pem
```

不要把私钥内容写进配置文件，也不要提交 `.pem` 文件。

## 发布流程

`release.cmd` 会依次执行：

1. 构建 Spring Boot 后端。
2. 安装前端依赖并执行生产构建。
3. 生成最新发布包和 SHA256。
4. 通过 SSH 上传到服务器。
5. 备份服务器旧 JAR 和旧前端。
6. 替换程序文件并修正所有者和权限。
7. 重启 systemd 并检查 JSON 健康响应。
8. 新版本不健康时自动回滚并重启旧版本。

服务器备份目录：

```text
/opt/ruoyi-blog/backups/
```

## 当前服务器约定

- SSH 登录用户和 systemd 运行用户均为 `ubuntu`。
- JAR、前端和上传目录归 `ubuntu:ubuntu`。
- 应用日志目录为 `/home/ubuntu/logs`。
- `/opt/ruoyi-blog/config/ruoyi.env` 中的 `LOG_PATH` 指定日志目录。
- systemd 单元中的 `User` 和 `Group` 必须是 `ubuntu`。

## GitHub 文件约定

可以提交：

- `deploy/config/*.env.example`
- `deploy/release/` 下的脚本
- `deploy/database/` 下的脚本和说明
- `deploy/uploads/` 下的脚本
- `deploy/README.md`

不能提交：

- `deploy/config/release.env`
- `deploy/config/database.env`
- `deploy/config/uploads.env`
- `.pem`、`.key` 等私钥文件
- `artifacts/`
- `release/`
- 数据库导出文件
