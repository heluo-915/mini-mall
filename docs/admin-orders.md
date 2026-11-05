# 管理员订单管理

## 本次功能

管理员可以从“全部订单（管理员）”统一查看所有用户的订单，按订单号、用户名、用户ID和状态组合筛选。
订单号及用户名支持部分文字匹配，前后空白自动去除；用户ID精确匹配。百分号和下划线作为普通字符，
不会作为SQL通配符。条件全部使用绑定参数，列表和总数共用同一筛选条件。

列表按订单ID倒序分页，默认10条，每页1至100条。界面在查询、重置时回到第一页；翻页沿用已经提交的条件，
不读取尚未点击查询的新输入。状态包括0待支付、1已取消、2已支付、3退款处理中、4已退款。
已取消订单根据关闭原因区分“超时已关闭”和普通取消。

详情展示：

- 买家用户名及用户ID、订单状态、总金额、下单时间、支付截止时间、关闭原因与时间。
- 下单时的全部商品名称、单价、数量和小计快照。
- 下单时的收货人、电话和地址快照；历史无地址订单显示缺少记录。
- 历次支付成功/失败记录、支付流水号、渠道交易号、金额、时间和失败原因。
- 历次退款申请、申请原因、审核人、审核说明及时间，以及失败和成功退款流水。

本模块仅查询，不增加管理员代付、改价或绕过退款审核的操作。退款审核继续使用已有“退款审核”面板，
审核操作后自动刷新管理员订单列表。其他用户刚完成支付等变化，可点击列表刷新查看最新结果。
没有新增数据库表或字段，也不需要新的数据库迁移。

## 接口与权限

GET /admin/orders

可选参数：pageNum=1、pageSize=10、orderNo、username、userId、status。
userId和status不传即不限制；status=0会正确筛选待支付订单。orderNo最多64字，username最多50字，
userId须大于0。返回结构与既有分页一致：records、total、pageNum、pageSize。
records新增buyerUsername，列表含商品和地址快照、最新支付流水及最新退款申请。

GET /admin/orders/{orderNo}

返回 {order, payments, refunds}。order包含完整订单和买家信息；payments为全部支付记录；
refunds为全部退款申请，每个申请的attempts包含对应历次退款尝试，均按记录ID倒序排列。

每次请求都从登录会话取得真实用户ID，再查询数据库中的当前角色，只允许ADMIN访问。
未登录401，普通用户或被撤销管理员角色的会话403，订单不存在404，参数不合法400。
只序列化用户名，不返回AppUser实体、密码或密码哈希。
原GET /orders/{orderNo}继续仅允许订单所属用户访问；管理员查看别人的订单使用新的/admin接口。

## 验收步骤

1. 重启后端并刷新页面，管理员登录后应看到“全部订单（管理员）”。普通用户不显示该模块。
2. 输入部分订单号、部分用户名或精确用户ID，组合选择状态后点击查询。
3. 分别选择待支付、已取消、已支付、退款处理中和已退款，确认筛选及总数正确。
4. 点击详情，核对商品、地址、支付记录、退款申请和退款流水。
5. 验证有失败重试或拒绝后再申请的订单：历史记录应全部保留，而不只是最后一次。
6. 翻页后重置筛选，应回到第一页。刷新列表不更改订单或库存。
7. 用普通用户访问/admin/orders或/admin/orders/{orderNo}，应被服务端拒绝。
8. 管理员完成退款审核后，管理员订单列表应自动刷新状态；后续可重新点击查看详情。

## 验证

新增12项测试，加上原有97项相关回归，共109项全部通过；前端类型检查及生产构建通过。

新增12项真实HTTP/MySQL集成测试，覆盖跨用户查询、管理员权限、角色撤销、原本人订单权限不变、
部分文字匹配、组合条件、通配符与SQL文本输入、全部状态、稳定分页与总数、参数校验、
完整支付退款历史、商品地址快照、超时关闭原因、旧订单兼容，以及只读查询不改库存和状态。
测试使用临时买家、管理员、商品和订单；只清理自身创建的数据，并禁用后台全库超时扫描。
前端类型检查和生产构建通过。浏览器交互按上述步骤人工验收。

## 完整文件改动清单

### 新增（6个文件）

| 文件 | 内容 |
| --- | --- |
| [AdminOrderController.java](../src/main/java/com/example/minimall/controller/AdminOrderController.java) | 管理员列表和详情GET接口，读取真实登录会话 |
| [AdminOrderDetailResponse.java](../src/main/java/com/example/minimall/dto/AdminOrderDetailResponse.java) | 聚合订单、支付历史和退款历史 |
| [AdminOrderIntegrationTest.java](../src/test/java/com/example/minimall/AdminOrderIntegrationTest.java) | 12项管理员订单集成测试 |
| `前端工程/src/api/adminOrders.js` | 管理员订单查询请求及错误处理 |
| `前端工程/src/components/AdminOrdersPanel.vue` | 筛选、分页、买家及完整订单记录展示 |
| [admin-orders.md](../docs/admin-orders.md) | 本功能说明、验收及完整改动清单 |

### 修改（5个文件）

| 文件 | 内容 |
| --- | --- |
| [Order.java](../src/main/java/com/example/minimall/entity/Order.java) | 增加buyerUsername字段，不返回账户敏感信息 |
| [OrderMapper.java](../src/main/java/com/example/minimall/mapper/OrderMapper.java) | 管理员查询、共享筛选条件及总数查询 |
| [OrderService.java](../src/main/java/com/example/minimall/service/OrderService.java) | 当前管理员角色校验、参数校验和详情聚合 |
| `前端工程/src/App.vue` | 挂载管理员订单组件，退款审核后刷新管理员订单列表 |
| `前端工程/README.md` | 增加管理员订单入口、操作及权限说明 |

