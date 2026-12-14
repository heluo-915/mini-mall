# Mini Mall 后端

基于 Java 21、Spring Boot、MyBatis、MySQL 的商城练习项目，配套 [Vue 3 商城前端](../vue-project/README.md)。

## 当前功能

- 注册、登录、Cookie会话及用户/管理员权限校验，密码使用BCrypt。
- 商品分页搜索、上下架及主图上传。管理员可新增分类和删除无商品引用的分类。
- Redis 缓存分类列表，未命中或连接异常时回查 MySQL。
- 收货地址簿、默认地址、购物车勾选和多商品下单。
- 商品与收货地址快照、事务扣库存、取消后返还库存。
- 模拟支付、失败重试、支付流水、整单退款申请及管理员审核。
- 未支付订单默认30分钟超时关闭，后台每分钟扫描并返还库存。
- 管理员订单筛选、分页以及完整支付、退款记录查询。

支付与退款均为模拟流程，不发生真实资金交易。不做发货物流、部分退款、优惠券或商品评价。

## 环境

Java 21、MySQL 8.0.16以上、Maven 3.9系列；前端另需符合其package.json要求的Node.js。
后端默认8081，前端开发服务通常5173，数据库示例端口3307（请按自己的MySQL实际端口更新）。

## 新环境快速启动

1. 在后端项目根目录打开MySQL命令行客户端：

```powershell
mysql -h localhost -P 3307 -u root -p --default-character-set=utf8mb4
```

在客户端执行 `source sql/init.sql;`，建立空的mini_mall数据库及所有业务表。
脚本不包含现有账户、密码、订单或商品数据。GUI工具请按[数据库说明](docs/database.md)操作。

2. 配置本地数据库连接：

```powershell
New-Item -ItemType Directory -Force .local
Copy-Item config/dev.example.yml .local/dev.yml
```

编辑.local/dev.yml中的数据库地址、用户名和密码；已有本机连接已保留，无需重新覆盖。
默认local配置只从根目录.local/dev.yml导入连接信息，该文件不提交Git，也不进入JAR。

3. 从项目根目录启动：

```powershell
.\mvnw.cmd spring-boot:run
```

也可使用已安装的Maven运行 `mvn spring-boot:run`。首次使用Wrapper需要联网下载Maven和依赖。
不要把IDEA工作目录改到src或target，否则外部配置及相对上传路径会变化。

4. 启动配套前端，注册自己的账户。如需管理员，在自己的新数据库中按实际注册用户名执行：

```sql
UPDATE app_user SET role='ADMIN' WHERE username='your_admin';
```

重新登录后显示管理员入口。没有内置管理员或默认登录密码。

## 测试

测试使用独立的test配置和独立数据库，不再借用开发库。先创建一个名字以mini_mall_test开头的空数据库，
复制config/test.example.yml到.local/test.yml，编辑连接信息后执行：

```powershell
.\mvnw.cmd test
```

测试自动应用000至006建表脚本，使用临时数据并清理自己的数据，禁用全库超时扫描。
本机独立测试库和.local/test.yml已准备好。完整说明见[数据库与测试](docs/database.md)。

## 打包

```powershell
.\mvnw.cmd clean verify
java -jar target/mini-mall-0.0.1-SNAPSHOT.jar
```

后端打包生成可运行 JAR，前端生成可交给 Nginx 的静态文件。
JAR不含.local目录、测试配置、上传图片或HTTP私有环境文件。

生产环境使用SPRING_PROFILES_ACTIVE=prod，并设置DB_URL、DB_USERNAME、DB_PASSWORD、UPLOAD_DIR和可选SERVER_PORT。
默认local模式会加载本地连接，生产环境须显式激活prod。使用外部反向代理把/api请求转发到后端并去掉/api前缀。
Vite开发代理只用于开发；vite preview只预览静态产物，不提供生产API代理。
图片保存在UPLOAD_DIR的products子目录，部署时需保留此目录并与数据库一起备份。

## HTTP请求与提交内容

requests.http是参数化示例。复制http-client.env.example.json为http-client.env.json，填写自己的账户和资源ID，
在IDEA HTTP Client中选择dev环境；登录Cookie由客户端管理。旧请求已保留在忽略提交的requests.local.http。
接口登录与数据写入请求需手动选择执行，不要整文件批量运行。

提交源码、pom.xml、Maven Wrapper、公开配置示例、sql目录、文档和前端package-lock.json。
不要提交.local、私有HTTP环境、target、uploads、node_modules、dist、IDE缓存或数据库数据导出。

## 模块文档

- [数据库初始化与测试](docs/database.md)
- [地址](docs/addresses.md)、[购物车](docs/cart.md)、[多商品订单](docs/multi-product-orders.md)
- [支付](docs/payments.md)、[退款](docs/refunds.md)、[订单超时](docs/order-expiration.md)
- [管理员订单](docs/admin-orders.md)、[项目文件与运行约定](docs/project-cleanup.md)

各模块的验证方法见对应文档。执行本页测试命令可查看当前检出的版本结果。

## 分类列表缓存

分类缓存默认开启。启动 Redis 后即可使用缓存。若只运行 MySQL，可将 `CATEGORY_CACHE_ENABLED` 设为 `false` 并重启后端来关闭缓存。默认地址是 `127.0.0.1:6379`。分类列表缓存 30 秒，新增或删除成功后会清理旧列表。

## 本机部署模拟

已配置独立的 Nginx + JAR 演示环境，启动、停止和演示账号说明见 [本机部署指南](deploy/local/README.md)，验收记录见 [部署报告](docs/local-deployment.md)。
