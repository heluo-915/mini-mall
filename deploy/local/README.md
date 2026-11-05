# Windows 本机部署演示

本机已配置：Nginx 提供 Vue 构建产物，`/api/` 反向代理到独立 JAR 进程。
不依赖 Vite 开发服务器，不安装 Windows 服务，监听地址仅为 127.0.0.1。

## 访问与账号

- 入口：http://127.0.0.1:8088
- 后端：http://127.0.0.1:8082（页面通过 Nginx 的 /api/ 访问它）
- 管理员：local_admin；普通用户：local_user。
- 本次随机生成的演示密码在后端 `.local/deploy/demo-accounts.json`，请在本机查看。
- 已准备两个分类、三件上架商品、演示收货地址、退款及超时关闭订单。
- 商品图片为程序生成的测试色块，用于验证上传和访问链路。

## 启动与停止

在 PowerShell 中执行（不需要先运行 IDEA 后端或 npm 开发服务）：

```powershell
& 'D:\Projects\myFirstProject\mini-mall\deploy\local\start.ps1'
```

停止本次演示：

```powershell
& 'D:\Projects\myFirstProject\mini-mall\deploy\local\stop.ps1'
```

启动会检查端口和 Nginx 配置，再启动 JAR 并等待接口就绪，最后启动 Nginx。
重复启动会报端口占用或已有进程，请先停止。停止脚本核对进程标记，只停止这套演示进程。
关闭浏览器不会停止服务；重启电脑后需重新运行启动脚本。
重启后需要重新登录，数据库、上传图片保留。

如果默认端口被占用，可以指定一对新端口：

```powershell
& 'D:\Projects\myFirstProject\mini-mall\deploy\local\start.ps1' -WebPort 8090 -BackendPort 8091
```

## 运行文件和数据

- `.local/deploy/settings.json`：本机 Java、Nginx、前端目录、端口及进程归属标记。
- `.local/deploy/application-demo.yml`：独立演示库连接及上传目录。
- `.local/deploy/runtime/frontend/`：启动时复制的 dist；每次启动重新复制。
- `.local/deploy/runtime/uploads/products/`：演示上传图片。
- `.local/deploy/runtime/logs/`：后端、Nginx 日志与 PID。
- `.local/deploy/verification.json`：本次验收结果及演示订单编号。

以上 `.local/` 内容均由 .gitignore 排除，不提交数据库密码、演示密码、运行程序、图片或日志。
演示库为 `mini_mall_local_demo`，不使用原开发库或测试库，不自动复制原商品和用户。
超时规则仍是 30 分钟；本次演示配置每 5 秒扫描一次到期订单。

## 修改代码后更新演示

1. 先运行 stop.ps1。
2. 后端在项目根目录执行 Maven package，前端在自己的目录执行 npm run build。
3. 再运行 start.ps1，加载新的 target/mini-mall-0.0.1-SNAPSHOT.jar 和前端 dist。

不要修改 runtime/frontend 中的临时副本，下一次启动会被重新生成。

## 在另一台电脑配置

这里提交的是启动、停止脚本及 Nginx 模板；本机私有配置不随仓库分发，不是开箱即用安装器。
新机器需先按根 README 初始化独立数据库并构建前后端，然后配置以下文件：

1. 从 Nginx 官方 Windows 下载页取得便携版，解压到 `.local/deploy/`。
2. 在 `.local/deploy/settings.json` 填写 frontendPath、javaPath、nginxPath、webPort、backendPort；
   owner 填一个新 GUID 字符串，用于标识本演示进程。所有文件路径使用绝对路径。
3. `.local/deploy/application-demo.yml` 配置 spring.datasource 的 url、username、password，
   app.upload-dir 指向独立上传目录；所用库必须提前执行 sql/init.sql 中的建表步骤。
4. 运行 start.ps1，首次自行注册账号；管理员设置见根 README。

Nginx 官方下载页：https://nginx.org/en/download.html 。本机使用版本 1.30.6，来源及压缩包 SHA256 保存在私有 settings.json。
这次完成的是本机 HTTP 演示；服务器域名、HTTPS、进程托管及自动备份还未配置。
