# 一键发布说明

这套脚本负责：

1. 编译 Spring Boot 后端。
2. 安装前端依赖并执行生产构建。
3. 生成版本压缩包和 SHA256。
4. 通过 SSH 上传到服务器。
5. 备份服务器上的旧 JAR 和旧前端。
6. 替换新版本并重启 systemd。
7. 执行健康检查。
8. 新版本不健康时自动恢复旧版本并重启。

服务器上的 `config/`、`uploads/` 和数据库不会被覆盖。

数据库迁移是一次性操作，不属于日常发布流程，具体步骤见
[`DATABASE-MIGRATION.md`](DATABASE-MIGRATION.md)。

## 目录约定

```text
ruoyi-admin/target/         Maven 当前构建结果
ruoyi-ui/dist/              Vue 当前构建结果
artifacts/                  仅保存最新一次自动发布包
release/                    手工部署资料和历史完整部署包
deploy/                     一键发布脚本、配置模板与说明
```

自动化脚本不会修改或清理 `release/`。

## 配置

发布配置在 `deploy/release.env`，这个文件已加入 `.gitignore`，不会被提交。

首次使用时，从模板复制一份本地配置：

```powershell
Copy-Item deploy\release.env.example deploy\release.env
```

然后按实际情况填写。`release.env.example` 可以提交到 GitHub，`release.env`
只能保留在本机。

常用配置：

| 配置项 | 说明 |
| --- | --- |
| `SSH_HOST` | 服务器 IP 或域名 |
| `SSH_USER` | SSH 登录用户 |
| `SSH_PORT` | SSH 端口，默认 `22` |
| `SSH_KEY_PATH` | `.pem` 私钥的完整路径 |
| `REMOTE_APP_DIR` | 服务器应用目录 |
| `SERVICE_NAME` | systemd 服务名称 |
| `HEALTH_CHECK_URL` | 重启后从服务器本机访问的检查地址 |
| `KEEP_BACKUPS` | 服务器保留的旧版本备份数量 |

使用 `.pem` 时填写完整的 Windows 路径：

```env
SSH_KEY_PATH=C:\Users\15437\.ssh\tencent_key.pem
```

不要把私钥内容写进配置文件，也不要提交 `.pem` 文件。

## GitHub 文件约定

可以提交：

- `release.cmd`
- `release.ps1`
- `remote-deploy.sh`
- `release.env.example`
- `README.md`
- `DATABASE-MIGRATION.md`

不能提交：

- `release.env`
- `.pem`、`.key` 等私钥文件
- `artifacts/`
- `release/`
- 数据库导出文件

GitHub 只保存部署代码和配置模板，不会因为提交这些文件而自动部署。当前流程仍是
在本机运行 `deploy\release.cmd`。

## 首次检查

检查 `release.env` 是否完整：

```powershell
deploy\release.cmd -CheckConfig
```

手动确认 SSH 是否能登录：

```powershell
ssh -i "C:\Users\15437\.ssh\tencent_key.pem" -o IdentitiesOnly=yes ubuntu@服务器IP
```

## 正式发布

```powershell
deploy\release.cmd
```

完整流程会重新编译前后端。首次安装前端依赖和构建前端需要几分钟。

## 只构建，不发布

```powershell
deploy\release.cmd -BuildOnly
```

发布包会生成到项目根目录的 `artifacts/`：

```text
artifacts/
├── ruoyi-blog-latest.tar.gz
└── ruoyi-blog-latest.tar.gz.sha256
```

每次构建都会覆盖这两个文件，不会保存历史发布包。实际版本号、Git 提交号和构建时间保存在压缩包内的 `VERSION` 文件中。

## 使用已有构建结果

如果 `ruoyi-admin/target/ruoyi-admin.jar` 和 `ruoyi-ui/dist` 已经是最新版本：

```powershell
deploy\release.cmd -SkipBuild
```

## 回滚

服务器备份目录：

```text
/opt/ruoyi-blog/backups/
```

新版本健康检查失败时，脚本会自动回滚。正常情况下只保留最近 `KEEP_BACKUPS` 份备份。
