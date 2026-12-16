# 数据库迁移说明

数据库迁移是一次性操作，不能加入每次发布流程。远程环境正式产生用户、文章、
评论等数据后，再用本地数据库覆盖远程数据库会造成不可恢复的数据丢失。

当前项目的本地环境是 MySQL 5.7，远程环境是 MySQL 8.0。迁移前必须同时准备
本地数据库备份和远程数据库备份。

## 迁移原则

1. 先停止本地应用写入，保证导出的数据不再变化。
2. 使用 `mysqldump` 导出本地数据库。
3. 即使远程数据库尚未正式使用，也要先备份远程数据库。
4. 上传 dump 后导入远程数据库。
5. 对比表数量、关键表行数并检查应用日志。
6. 重启 `ruoyi-blog` 并执行健康检查。
7. 验证成功后删除临时的数据库 dump。

不要将 dump 文件放到项目目录，也不要把 dump 文件提交到 GitHub。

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
