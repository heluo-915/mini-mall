# Mini Mall

Mini Mall 是一个前后端分离的商城练习项目。后端使用 Java 21、Spring Boot、MyBatis 和 MySQL，前端使用 Vue 3 与 Vite。Redis 用于可选的分类列表缓存。

## 项目目录

- [后端 `mini-mall/`](mini-mall/README.md) 包含 API、应用配置、数据库初始化脚本和后端测试。
- [前端 `vue-project/`](vue-project/README.md) 包含商品、购物车、订单和管理员页面。

## 核心功能

- 用户注册与登录、管理员授权、商品分类管理、商品搜索和图片上传。
- 地址簿、购物车、多商品下单、库存扣减和订单快照。
- 模拟支付、超时关单、退款申请和管理员审核。
- Redis 分类缓存，数据库回退，以及分类变更后的缓存失效。

## 本地运行

1. 按[后端说明](mini-mall/README.md)准备 Java 21、Maven 和 MySQL，初始化数据库并配置本地连接。开发 API 默认监听 `8081`。
2. 进入 `vue-project/`，执行 `npm ci` 和 `npm run dev`。开发页面通常运行在 `5173`，由 Vite 将 `/api` 转发给后端。
3. 注册普通账号。需要体验管理页时，按后端说明在本地数据库授权后重新登录。

支付与退款使用模拟渠道。这个仓库用于本地学习和演示。

