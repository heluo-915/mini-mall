# 本机演示部署

浏览器访问 `http://127.0.0.1:8088`。Nginx 提供 Vue 构建文件，将 `/api/` 代理到 `127.0.0.1:8082` 的 Spring Boot JAR。后端连接独立演示数据库，图片保存在演示目录。

| 文件 | 职责 |
| --- | --- |
| [start.ps1](../deploy/local/start.ps1) | 准备静态文件和 Nginx 配置，启动后端及 Nginx。 |
| [stop.ps1](../deploy/local/stop.ps1) | 停止本演示环境管理的进程。 |
| [nginx.conf.template](../deploy/local/nginx.conf.template) | 配置静态资源、前端入口回退、API 代理和上传限制。 |
| [部署指南](../deploy/local/README.md) | 提供本机配置、启动、停止和使用步骤。 |

## 验收方法

1. 打开商城首页，确认商品、分类、静态资源和图片能读取。
2. 分别使用普通账号和管理员验证登录、权限及购物车结算。
3. 用演示订单验证模拟支付、退款审核、超时关单和库存恢复。
4. 停止并重新启动演示环境，检查订单和上传图片仍可读取。

演示账号来自本机 `.local/deploy/demo-accounts.json`。该环境只监听本机回环地址。
