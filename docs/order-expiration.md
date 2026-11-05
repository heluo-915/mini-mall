# 未支付订单超时关闭

## 已实现规则

- 默认从orders.create_time起30分钟内完成支付。截止时刻本身算作超时。
- 后台启动后默认等待60秒开始扫描，之后每轮完成再等60秒；不依赖浏览器一直打开。
- 只扫描0待支付状态。1已取消、2已支付、3退款处理中、4已退款均不处理。
- 关闭后仍使用1已取消状态，cancel_reason记为PAYMENT_TIMEOUT，并记录cancel_time；前端显示“超时已关闭”。
- 用户手动取消的cancel_reason记为USER；历史取消记录为空，不推断或回填原因。
- 支付请求在调用模拟渠道前检查是否超时，最终写入已支付状态的SQL也再次检查期限。
- 超时支付返回409，无成功流水。若扫描尚未执行，订单会暂时保持待支付，等待下一轮后台关闭；可刷新查询。
- 关闭与所有商品库存返还处于同一事务；重复任务、手动取消和支付竞争不会重复返还库存。
- 失败订单整笔回滚、记录日志并等待后续重试，不阻塞后续订单；不自动重建购物车项。
- 兼容只有旧单商品字段、没有order_item明细的历史订单。

## 时间与配置

判定时间来自数据库CURRENT_TIMESTAMP，前端只显示截止时间，不使用客户端时间决定是否能支付。
paymentDeadline由createTime加配置分钟数得到，paymentExpired表示当前待支付订单是否已过期。
配置期限作用于所有未支付订单，修改timeout-minutes会改变已有未支付订单的截止时间。
重启后会继续处理已有超时未支付订单，而不只处理本次启动后创建的订单。

默认值无需修改application.yml即可生效，也可以在现有app配置下合并以下order配置：

```yaml
app:
  order:
    expiration:
      enabled: true
      timeout-minutes: 30
      check-interval-ms: 60000
      initial-delay-ms: 60000
      batch-size: 100
      max-batches: 10
```

enabled只控制后台扫描；设为false不撤销支付期限校验。timeout-minutes须大于0。
每轮最多扫描batch-size乘max-batches条。每条订单独立事务处理，按买家、订单、商品ID顺序加锁。
达到本轮上限后保存内存游标，下次从后续ID继续；扫描到末尾后重置游标，让失败的旧订单得到重试。
应用重启时游标重新开始；订单状态条件及行锁保证多实例或重启后重复扫描的安全性。

## 数据库与接口

当前开发数据库已执行sql/006_order_expiration.sql。该脚本使用字段及索引元数据检查，可重复执行。
只为orders增加cancel_reason可空字段及idx_orders_expiration(order_status,create_time,id)索引，保留原数据及状态。
新环境请按sql目录000至006顺序执行后再启动应用。

没有新增可由普通用户调用的“立即扫描全库”接口，后台由定时任务调用服务。
GET /orders/{orderNo}与GET /orders/my新增cancelReason、paymentDeadline、paymentExpired。
POST /orders/{orderNo}/payments/mock仍只允许本人支付，超时返回409；原手动取消接口继续可用。

## 人工验收

1. 重启后端、刷新前端。创建一笔多商品待支付订单，详情应显示支付截止时间。
2. 默认等待30分钟后，再给后台至多约一分钟扫描时间，刷新我的订单。
3. 订单应为“超时已关闭”，详情有原因和关闭时间，所有商品库存恢复到下单前。
4. 刷新多次或重新启动应用，库存不再增加；付款和取消请求都不能再次处理已关闭订单。
5. 另创建一笔订单，在截止前支付，后续扫描不应关闭它，也不能再返还库存。

若仅在本地缩短验收时间，可给IDEA后端启动参数临时添加：

```text
--app.order.expiration.timeout-minutes=1 --app.order.expiration.check-interval-ms=5000 --app.order.expiration.initial-delay-ms=5000
```

这一临时设置也作用于已有未支付订单；验收后移除参数并重启，恢复默认30分钟。
异常订单（例如原商品被删除）不会被部分关闭，日志记录订单号，处理数据问题后会自动重试。

## 验证结果

新增17项真实HTTP/MySQL集成测试，覆盖过期与未过期、截止边界、状态排除、晚支付拒绝、
支付写入的最终期限校验、手动取消竞争、支付竞争、库存回滚、旧订单兼容、异常订单隔离、
跨轮游标、候选分页、迁移幂等及定时任务配置。
加上原有80项相关回归，共97项通过；前端类型检查及生产构建通过。

所有应用集成测试关闭后台全库扫描；定时任务测试提供仅含临时测试订单的候选集合。
测试不会自动关闭现有用户订单，清理只删除测试创建的数据。配置装配测试使用独立的模拟依赖，
不会连接数据库执行后台扫描。页面交互仍按上述步骤人工验收。

## 完整文件改动清单

### 新增（8个文件）

| 文件 | 内容 |
| --- | --- |
| [OrderExpirationProperties.java](../src/main/java/com/example/minimall/config/OrderExpirationProperties.java) | 默认期限及扫描批次配置、配置校验 |
| [OrderExpirationSchedulingConfig.java](../src/main/java/com/example/minimall/config/OrderExpirationSchedulingConfig.java) | 按开关启用后台定时任务 |
| [OrderExpirationScheduler.java](../src/main/java/com/example/minimall/scheduling/OrderExpirationScheduler.java) | 分批扫描、游标、异常隔离和重试 |
| [OrderExpirationService.java](../src/main/java/com/example/minimall/service/OrderExpirationService.java) | 单笔订单超时关闭事务 |
| [OrderInventoryService.java](../src/main/java/com/example/minimall/service/OrderInventoryService.java) | 手动取消与自动关闭共用的库存返还逻辑 |
| [006_order_expiration.sql](../sql/006_order_expiration.sql) | 关闭原因字段及扫描索引，支持重复执行 |
| [OrderExpirationIntegrationTest.java](../src/test/java/com/example/minimall/OrderExpirationIntegrationTest.java) | 新增17项超时关闭集成测试 |
| [order-expiration.md](../docs/order-expiration.md) | 规则、配置、验收和文件清单 |

### 修改（15个文件）

| 文件 | 内容 |
| --- | --- |
| [Order.java](../src/main/java/com/example/minimall/entity/Order.java) | 增加关闭原因、支付截止时间、过期标记 |
| [OrderMapper.java](../src/main/java/com/example/minimall/mapper/OrderMapper.java) | 候选扫描、超时关闭、数据库时间与支付期限SQL校验 |
| [OrderService.java](../src/main/java/com/example/minimall/service/OrderService.java) | 复用库存返还，订单查询提供截止时间 |
| [PaymentService.java](../src/main/java/com/example/minimall/service/PaymentService.java) | 支付前及最终写入时校验期限 |
| [CartIntegrationTest.java](../src/test/java/com/example/minimall/CartIntegrationTest.java) | 关闭测试后台扫描 |
| [UserAddressIntegrationTest.java](../src/test/java/com/example/minimall/UserAddressIntegrationTest.java) | 关闭测试后台扫描 |
| [MultiProductOrderIntegrationTest.java](../src/test/java/com/example/minimall/MultiProductOrderIntegrationTest.java) | 关闭测试后台扫描，增加006迁移依赖 |
| [PaymentIntegrationTest.java](../src/test/java/com/example/minimall/PaymentIntegrationTest.java) | 关闭后台扫描，006迁移依赖及支付写入故障注入签名调整 |
| [RefundIntegrationTest.java](../src/test/java/com/example/minimall/RefundIntegrationTest.java) | 关闭测试后台扫描，增加006迁移依赖 |
| [MiniMallApplicationTests.java](../src/test/java/com/example/minimall/MiniMallApplicationTests.java) | 关闭启动测试后台扫描 |
| `前端工程/src/components/OrderPanel.vue` | 展示期限及关闭原因，过期时禁用支付 |
| `前端工程/src/components/MyOrdersPanel.vue` | 区分超时关闭与手动取消 |
| `前端工程/README.md` | 当前功能及迁移、验收入口 |
| [payments.md](../docs/payments.md) | 支付期限说明及当前迁移顺序 |
| [refunds.md](../docs/refunds.md) | 排除退款状态及当前迁移顺序 |

