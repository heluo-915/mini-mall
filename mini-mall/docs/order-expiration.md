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
配置期限作用于所有未支付订单，更新timeout-minutes会改变已有未支付订单的截止时间。
重启后会继续处理已有超时未支付订单，而不只处理本次启动后创建的订单。

默认值无需更新application.yml即可生效，也可以在现有app配置下合并以下order配置：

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
达到单次扫描上限后保存内存游标，下次从后续ID继续；扫描到末尾后重置游标，让失败的旧订单得到重试。
应用重启时游标重新开始；订单状态条件及行锁保证多实例或重启后重复扫描的安全性。

## 数据库与接口

`sql/006_order_expiration.sql` 使用字段及索引元数据检查，可重复执行。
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

## 测试范围

`OrderExpirationIntegrationTest` 使用真实 HTTP 和 MySQL 测试，覆盖过期与未过期、截止边界、状态排除、晚支付拒绝、
支付写入的最终期限校验、手动取消竞争、支付竞争、库存回滚、旧订单兼容、异常订单隔离、
跨轮游标、候选分页、迁移幂等及定时任务配置。


所有应用集成测试关闭后台全库扫描；定时任务测试提供仅含临时测试订单的候选集合。
测试不会自动关闭现有用户订单，清理只删除测试创建的数据。配置装配测试使用独立的模拟依赖，
不会连接数据库执行后台扫描。页面交互仍按上述步骤人工验收。

## 实现入口

| 文件 | 职责 |
| --- | --- |
| [OrderExpirationProperties.java](../src/main/java/com/example/minimall/config/OrderExpirationProperties.java) | 读取支付期限、批次与调度配置。 |
| [OrderExpirationScheduler.java](../src/main/java/com/example/minimall/scheduling/OrderExpirationScheduler.java) | 按游标分批扫描，并隔离单笔订单异常。 |
| [OrderExpirationService.java](../src/main/java/com/example/minimall/service/OrderExpirationService.java) | 执行单笔关单事务。 |
| [OrderInventoryService.java](../src/main/java/com/example/minimall/service/OrderInventoryService.java) | 按订单明细返还库存。 |
| [OrderMapper.java](../src/main/java/com/example/minimall/mapper/OrderMapper.java) | 查询候选并在更新时检查订单状态和支付期限。 |
| [006_order_expiration.sql](../sql/006_order_expiration.sql) | 定义关单字段及扫描索引。 |
