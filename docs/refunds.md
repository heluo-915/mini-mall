# 整单退款售后与文件改动清单

## 功能规则

- 只允许订单所属用户对已支付订单申请整单退款，原因必填，最多500字。
- 金额取自成功支付流水；不接受客户端自报金额，不按商品现价重新计算。
- 提交后订单从2已支付变为3退款处理中；一笔订单不能同时存在多个有效申请。
- 管理员可分页筛选全部、待审核、已同意待重试、已拒绝和已退款申请，查看商品明细和原支付金额。
- 拒绝时说明必填，申请保存为REJECTED，订单恢复2已支付；用户可重新申请，新旧记录都保留。
- 同意后执行模拟退款。成功后申请为REFUNDED，订单为4已退款，全部商品库存返还一次。
- 模拟退款失败时申请保持APPROVED，订单仍为3，记录失败流水，管理员可以重试；已同意的申请不能再拒绝。
- 成功后重复同意返回已有结果，不调用渠道、不重复返还库存。已拒绝申请不能再次审核。
- 原支付流水仍保持SUCCEEDED作为原始支付事实，退款以单独的refund_payment流水记录。
- 不做部分商品退款、退货寄件和发货物流，不涉及真实资金。

## 数据库与并发

当前开发数据库已执行sql/005_refund.sql，新增refund_request和refund_payment两张表；无需再次手工建表。
脚本可重复执行，只新增表，不删除或改写旧订单。当前新环境需按000到006顺序执行sql目录脚本。
数据库限制每个订单只存在一条待审核/已同意/已完成申请，每笔原支付最多有一条成功退款流水。

用户申请先锁买家用户行，再锁订单。管理员审核也按买家用户、订单、申请、商品ID顺序加锁，
与既有支付和取消操作保持顺序一致。审核采用READ_COMMITTED，等待其他审核完成后读取最新结果。
模拟退款流水、申请状态、订单状态和全部库存返还处于同一事务；任一库存写入失败，整笔回滚。
退款前会确认所有商品仍存在。商品已删除时返回409，保留申请，不会只返还一部分库存。

## 接口

- POST /orders/{orderNo}/refunds，请求 {"reason":"退款原因"}，成功201返回申请。
- GET /orders/{orderNo}/refunds，返回本人订单退款历史，包含审核信息、商品快照和退款尝试。
- GET /admin/refunds?status=PENDING&pageNum=1&pageSize=10，管理员分页列表。
  status支持ALL、PENDING、APPROVED、REJECTED、REFUNDED；pageSize为1到100。
- POST /admin/refunds/{id}/review，请求 {"approved":true,"remark":"同意","outcome":"SUCCESS"}。
  拒绝用approved=false并填写remark；outcome为SUCCESS或FAILURE，仅控制本地模拟测试，默认SUCCESS。

审核200不一定表示退款成功，必须看申请status及attempts；APPROVED表示退款失败待重试。
订单查询和我的订单新增latestRefund字段。订单状态完整含义：0待支付、1已取消、2已支付、3退款处理中、4已退款。
未登录401，无权403，不存在404，参数错误400，状态冲突409，渠道结果不匹配502。
所有权限与金额都在服务端校验，隐藏前端按钮不是权限控制。

## 人工验收

1. 重启后端并刷新前端。普通用户创建多商品订单并模拟支付，记录此时的库存。
2. 查看订单，填写原因并申请整单退款，订单应变为退款处理中，库存暂不返还。
3. 切换管理员，在退款审核中刷新待审核申请，核对原因、商品和金额。
4. 填写拒绝原因后拒绝：用户重新查询应显示审核原因、已支付状态；库存不变。
5. 用户重新申请。管理员选择模拟失败后同意：应进入已同意待重试，库存不变。
6. 筛选已同意待重试，选择成功并重试：订单变已退款，所有商品库存恢复到下单前数量。
7. 切回用户查看订单，确认退款申请历史、失败和成功退款流水、渠道退款号及时间均保留。
8. 刷新后上述状态应保持；已退款订单不能再次申请、支付或取消。

浏览器网络异常时先刷新订单和退款记录确认结果，不要仅根据本地提示判断是否成功。

## 自动验证

新增17项真实HTTP/MySQL退款集成测试，覆盖成功与拒绝、失败重试、普通用户与管理员权限、
参数校验、重复申请、并发申请、并发同意、同意与拒绝竞争、库存返还中途失败回滚、
渠道金额校验、已删除商品、分页、数据库唯一约束、非模拟支付隔离和历史单商品订单。
加上原有63项相关回归测试，共80项全部通过。前端npm run build类型检查及生产构建通过。
测试创建临时账户、商品及订单，并只清理自己创建的数据；不使用现有用户订单做退款测试。
页面流程按上述步骤人工验收，未宣称浏览器交互已自动验证。

## 接真实支付时

PaymentGateway新增refund方法，RefundCommand保存原支付号、渠道交易号及服务端退款金额，
RefundResult描述本地渠道结果。当前只允许MOCK支付记录通过模拟渠道退款。
真实平台退款不能靠数据库回滚撤回，接入时仍需增加持久化处理中状态、签名验签、异步通知、
主动查单、幂等通知处理、对账和异常补偿；不能直接把本地同步模拟调用换成真实网络退款。

## 完整改动清单

### 新增（16个文件）

| 文件 | 内容 |
| --- | --- |
| [RefundRequest.java](../src/main/java/com/example/minimall/entity/RefundRequest.java) | 申请、审核状态及历史明细 |
| [RefundPayment.java](../src/main/java/com/example/minimall/entity/RefundPayment.java) | 独立退款流水 |
| [RefundCreateRequest.java](../src/main/java/com/example/minimall/dto/RefundCreateRequest.java) | 用户退款原因校验 |
| [RefundReviewRequest.java](../src/main/java/com/example/minimall/dto/RefundReviewRequest.java) | 审核及模拟结果参数校验 |
| [RefundPageResponse.java](../src/main/java/com/example/minimall/dto/RefundPageResponse.java) | 管理员分页响应 |
| [RefundCommand.java](../src/main/java/com/example/minimall/payment/RefundCommand.java) | 服务端退款请求数据 |
| [RefundResult.java](../src/main/java/com/example/minimall/payment/RefundResult.java) | 退款渠道结果 |
| [RefundMapper.java](../src/main/java/com/example/minimall/mapper/RefundMapper.java) | 申请、审核、分页、流水持久化 |
| [RefundService.java](../src/main/java/com/example/minimall/service/RefundService.java) | 权限、状态转换、审核、退款和库存事务 |
| [RefundController.java](../src/main/java/com/example/minimall/controller/RefundController.java) | 用户退款和管理员审核接口 |
| [005_refund.sql](../sql/005_refund.sql) | 新增两张表及唯一约束 |
| [RefundIntegrationTest.java](../src/test/java/com/example/minimall/RefundIntegrationTest.java) | 17项退款集成测试 |
| [refunds.md](../docs/refunds.md) | 功能、验收与本清单 |
| `前端工程/src/api/refunds.js` | 用户申请、记录、管理员列表及审核请求 |
| `前端工程/src/components/RefundPanel.vue` | 用户申请、审核信息及退款历史 |
| `前端工程/src/components/AdminRefundPanel.vue` | 管理员筛选分页、同意拒绝及失败重试 |

### 修改（13个文件）

| 文件 | 内容 |
| --- | --- |
| [PaymentGateway.java](../src/main/java/com/example/minimall/payment/PaymentGateway.java) | 渠道接口增加退款方法 |
| [MockPaymentGateway.java](../src/main/java/com/example/minimall/payment/MockPaymentGateway.java) | 实现模拟退款成功和失败 |
| [Order.java](../src/main/java/com/example/minimall/entity/Order.java) | 增加latestRefund |
| [OrderMapper.java](../src/main/java/com/example/minimall/mapper/OrderMapper.java) | 退款相关条件状态转换 |
| [OrderService.java](../src/main/java/com/example/minimall/service/OrderService.java) | 订单查询附带最新退款申请 |
| [MultiProductOrderIntegrationTest.java](../src/test/java/com/example/minimall/MultiProductOrderIntegrationTest.java) | 增加退款表建表依赖 |
| [PaymentIntegrationTest.java](../src/test/java/com/example/minimall/PaymentIntegrationTest.java) | 增加退款表建表依赖 |
| [payments.md](../docs/payments.md) | 更新退款阶段说明 |
| [multi-product-orders.md](../docs/multi-product-orders.md) | 更新退款阶段说明 |
| `前端工程/src/App.vue` | 挂载管理员审核面板，退款后刷新订单与库存 |
| `前端工程/src/components/OrderPanel.vue` | 接入用户退款组件及处理中、已退款状态 |
| `前端工程/src/components/MyOrdersPanel.vue` | 新增两种退款状态展示 |
| `前端工程/README.md` | 更新已实现范围及操作说明 |


## 订单超时关闭

已支付、退款处理中和已退款订单不参与未支付超时扫描；详见 `order-expiration.md`。
