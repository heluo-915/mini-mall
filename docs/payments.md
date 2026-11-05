# 模拟支付说明与本次改动清单

## 本次功能

- 待支付订单可模拟成功或失败；没有真实资金流转。
- 金额只读取下单时保存的orders.total_amount，不采用客户端金额，也不重新读取商品现价。
- 成功记录支付流水号、渠道交易号、金额和时间，订单状态从0变为2。
- 失败保留流水但订单仍为0，可以重试；重试创建新流水，历史失败记录保留。
- 重复提交已支付订单返回原成功流水，不再次调用渠道。
- 支付与取消共用用户锁，支付还锁定订单行；并发时仅一种状态转换可以成功。
- 支付不会再次扣库存。已支付订单不能直接取消，后续应走退款流程。
- 订单详情展示最新支付结果，并可查询完整支付历史；我的订单自动刷新状态。

## 数据库

当前开发数据库已在集成验证时执行sql/004_payment.sql，无需再次手工执行。
当前新环境按000至006顺序执行sql目录中的脚本后再启动应用。
004只新增payment表，不修改或删除旧订单，可重复执行。

支付流水状态：SUCCEEDED成功、FAILED失败。
订单状态：0待支付、1已取消、2已支付。
数据库约束限制一笔订单最多有一条成功支付流水，支付号唯一、渠道交易号唯一。

## 接口

所有接口需要Cookie登录态，并只允许订单所属用户访问。

POST /orders/{orderNo}/payments/mock

请求：{"outcome":"SUCCESS"}或{"outcome":"FAILURE"}；{}默认SUCCESS。
outcome只用于选择模拟渠道的测试场景，不是前端上报真实支付结果。
返回200及支付流水；模拟业务失败也返回200，调用方必须检查status是否为FAILED。
参数错误400，未登录401，无权访问403，订单不存在404，订单状态冲突409。
若注入了非MOCK渠道，此模拟路由返回404，不能通过它驱动真实渠道。

GET /orders/{orderNo}/payments

返回该订单历次支付流水，按创建顺序倒序排列。
GET /orders/{orderNo}和GET /orders/my中的payment字段返回最新一条流水，无记录时为null。

## 验收步骤

1. 重启后端并刷新前端，创建一笔多商品订单。
2. 在我的订单点击查看详情，点击“测试支付失败”：订单应仍为待支付。
3. 点击“查看支付记录”，应看到失败记录；点击“模拟支付”后变为已支付，记录成功流水。
4. 刷新页面后查看该订单，成功结果和流水仍应保留。
5. 比较下单后与支付后的库存：支付不会再扣库存。
6. 已取消订单没有支付按钮，已支付订单没有取消和支付按钮。
7. 在两个浏览器页面同时支付或分别支付/取消，检查只产生一次成功支付或一次取消。

## 验证范围

本次验证结果：新增13项支付测试，加上原有50项回归测试，共63项全部通过；前端类型检查及生产构建通过。

PaymentIntegrationTest覆盖成功、订单金额快照、失败重试、权限、已取消状态、重复支付、
并发支付、支付与取消竞争、数据库回滚、渠道金额校验、非法参数、数据库唯一约束、
非模拟渠道隔离，以及失败后取消并返还库存。
集成测试使用临时用户、临时商品和临时订单，结束后仅清理自己创建的数据。
前端执行npm run build完成类型检查和生产构建；页面交互仍按上述步骤人工验收。

## 以后接真实支付

PaymentGateway隔离渠道，PaymentCommand保存服务端生成的支付号、订单号和金额，
PaymentResult描述渠道结果。simulateFailure仅给模拟渠道测试使用。
MockPaymentGateway默认启用，也可显式设置app.payment.channel=mock。

这不是生产支付实现：当前只在本地模拟渠道返回后，在同一数据库事务里保存流水和更新订单。
真实平台支付结果不能随数据库事务回滚，所以不能仅把MockPaymentGateway替换成网络调用。
接真实平台时应增加持久化的待处理支付状态、商户配置、请求签名、回调验签、金额/商户/
订单核对、重复通知处理、主动查单、对账及异常补偿，并改为创建支付、核实到账两个阶段。
应先使用支付平台沙箱验证；模拟成功/失败入口应仅在模拟环境开放。
整单退款售后现已实现，见 `refunds.md`；本项目不做发货物流。

## 新增文件

以下后端Java文件均位于src/main/java/com/example/minimall/下：

| 文件 | 内容 |
| --- | --- |
| entity/Payment.java | 支付流水实体，保存金额、状态、渠道及时间 |
| dto/MockPaymentRequest.java | 模拟结果参数及校验 |
| payment/PaymentGateway.java | 支付渠道接口 |
| payment/PaymentCommand.java | 服务端发起支付的数据 |
| payment/PaymentResult.java | 渠道处理结果 |
| payment/MockPaymentGateway.java | 本地模拟成功或失败的渠道 |
| mapper/PaymentMapper.java | 写入流水、查询最近流水、成功流水和历史 |
| service/PaymentService.java | 权限、状态、幂等、金额校验与支付事务 |
| controller/PaymentController.java | 模拟支付和支付历史接口 |

其他新增文件：

| 文件 | 内容 |
| --- | --- |
| sql/004_payment.sql | 支付表、外键、成功流水唯一约束 |
| src/test/java/com/example/minimall/PaymentIntegrationTest.java | 13项支付集成测试 |
| docs/payments.md | 本说明、验收步骤和完整改动清单 |

## 修改文件

| 项目/文件 | 内容 |
| --- | --- |
| 后端 entity/Order.java | 增加最新支付流水字段payment |
| 后端 mapper/OrderMapper.java | 锁定订单、条件更新为已支付 |
| 后端 service/OrderService.java | 查询订单时附带最新支付流水 |
| 后端 src/test/java/com/example/minimall/MultiProductOrderIntegrationTest.java | 增加支付表建表依赖，使订单测试独立可运行 |
| 后端 docs/multi-product-orders.md | 更新支付阶段说明 |
| 前端 src/api/orders.js | 新增模拟支付及历史查询请求 |
| 前端 src/components/OrderPanel.vue | 支付、失败测试、重试、支付结果和历史，统一按钮忙碌状态 |
| 前端 src/components/MyOrdersPanel.vue | 增加已支付状态展示 |
| 前端 src/App.vue | 支付操作后刷新我的订单 |
| 前端 README.md | 更新当前实现范围和模拟支付用法 |

构建生成的target/、dist/不属于手写源码，不应提交；未修改application.yml，未添加真实支付密钥。

## 支付期限补充

现已加入未支付订单超时关闭，默认30分钟。支付前及更新已支付状态时都会再次检查数据库时间，超时不能支付；详见 `order-expiration.md`。
