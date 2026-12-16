# 数据库覆盖迁移

数据库迁移已经脚本化，但仍然是一次性操作，不能加入每次发布流程。远程环境正式
产生用户、文章、评论等数据后，再用本地数据库覆盖远程数据库会造成数据丢失。

当前项目的本地环境是 MySQL 5.7，远程环境是 MySQL 8.0。迁移前必须同时准备
本地数据库备份和远程数据库备份。

## 迁移原则

1. 停止本地应用写入，保证导出的数据不再变化。
2. 检查发布配置、迁移配置和远程环境。
3. 导出本地数据库并统计每张表的精确行数。
4. 上传 dump 后先备份远程数据库。
5. 停止服务并导入远程数据库。
6. 对比表清单和全部表的精确行数。
7. 启动 `ruoyi-blog` 并检查 JSON 响应中的 `code`。
8. 失败时自动恢复远程备份。

不要将 dump 文件放到项目目录，也不要把 dump 文件提交到 GitHub。

## 脚本用法

本地数据库连接信息放在 `deploy/config/database.env`，该文件已被 Git 忽略。
模板位于 `deploy/config/database.env.example`。

先检查配置：

```powershell
deploy\database\migrate-db.cmd -CheckConfig
```

确认本地数据是最终版本后执行覆盖：

```powershell
deploy\database\migrate-db.cmd -ConfirmMigration
```

脚本会使用 `deploy/config/release.env` 中的 SSH、服务名称和健康检查配置，
并自动读取服务器 `config/ruoyi.env` 中的远程数据库连接信息。

## 上传文件

数据库和上传目录是两套数据。数据库只保存文件路径，文章图片、头像和附件通常
保存在：

```text
本地：D:/ruoyi/uploadPath
远程：/opt/ruoyi-blog/uploads
```

如果数据库记录引用了本地上传文件，数据库迁移完成后还需要迁移对应文件。不要
直接删除远程 `uploads/`，先对比文件数量并在服务器备份后再同步。

## 回滚

正式导入前必须生成远程数据库备份，例如：

```text
/opt/ruoyi-blog/backups/db/ruoyi-YYYYMMDD-HHMMSS.sql.gz
```

如果导入后应用无法启动或关键数据不正确，停止应用并恢复该备份。数据库回滚和
程序版本回滚应分别处理，不能只重启旧版 JAR。

## 迁移后的验证

至少检查以下内容：

```sql
SELECT COUNT(*) FROM information_schema.tables
WHERE table_schema = DATABASE();

SELECT COUNT(*) FROM blog_article;
SELECT COUNT(*) FROM blog_category;
SELECT COUNT(*) FROM sys_user;
SELECT COUNT(*) FROM sys_menu;
```

随后检查 systemd 状态、应用日志和健康检查地址。全部通过后再删除迁移过程中
产生的临时文件。
