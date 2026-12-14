# 项目文件与运行约定

| 要做的事 | 从哪里开始 |
| --- | --- |
| 在本机运行后端 | [后端 README](../README.md)，公共默认值见 `application.yml`，实际开发连接放在 `.local/dev.yml`。 |
| 初始化数据库或运行自动化测试 | [数据库指南](database.md)，初始化入口为 `sql/init.sql`，测试连接放在 `.local/test.yml`。 |
| 单独调用接口 | [requests.http](../requests.http)，环境变量模板为 `http-client.env.example.json`。本机请求与账户配置放在忽略的私有文件中。 |
| 查业务源码 | [源码阅读入口](method-notes.md)，从对应 Controller 找到 Service，再定位 Mapper。 |
| 本机部署完整商城 | [部署指南](../deploy/local/README.md)，使用后端 JAR、Vue 构建文件、Nginx 和独立演示库。 |

## 代码与运行数据

仓库保存源码、配置模板、依赖声明、SQL 和使用文档。数据库密码、私有请求、日志、上传图片及构建产物按 `.gitignore` 留在本机。需要重建演示环境时，从 SQL 初始化空库，再准备自己的配置和示例数据。
