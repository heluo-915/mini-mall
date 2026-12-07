# 后端方法注释与阅读入口

为生产源码中实际声明的方法补充一行中文用途注释；不修改业务逻辑、请求地址或SQL。
包含构造方法、getter/setter，以及前端生命周期、计算属性、监听函数和API请求函数。
测试代码、依赖库、自动生成的方法和模板内匿名事件表达式不在本次范围。

本次覆盖 79 个源码文件、576 个方法。
修改前后已比较 Java 编译器 AST 与前端 Babel AST，忽略注释后结构一致。
后端 Maven compile、前端类型检查和生产构建均通过；未执行 Git 提交或推送。

## 建议先阅读

从 ProductController.create → ProductCreateRequest → ProductService.create → CategoryService.findById → ProductMapper.addProduct 开始。
前端对应 ProductCreatePanel → App.createProduct → api/products.createProduct。
Controller 接收请求，Service 处理业务，Mapper 读写数据库；DTO 接收允许提交的数据，实体对应业务/数据库数据。

`@RequestBody` 让 Spring 将 JSON 请求体转换为 DTO 对象；`@Valid` 触发 DTO 上的约束校验。
新增商品调用 `productMapper.addProduct(product)`，所以 SQL 的 `#{name}` 从传入 Product 实体的 name 属性读取。
`PATCH /products/{id}/status` 修改商品上下架状态，并非查询。

## 本次修改的源码文件

| 文件 | 方法注释数量 |
| --- | ---: |
| [src/main/java/com/example/minimall/config/OrderExpirationProperties.java](../src/main/java/com/example/minimall/config/OrderExpirationProperties.java) | 6 |
| [src/main/java/com/example/minimall/config/OrderExpirationSchedulingConfig.java](../src/main/java/com/example/minimall/config/OrderExpirationSchedulingConfig.java) | 1 |
| [src/main/java/com/example/minimall/config/PasswordConfig.java](../src/main/java/com/example/minimall/config/PasswordConfig.java) | 1 |
| [src/main/java/com/example/minimall/config/ProductImageWebConfig.java](../src/main/java/com/example/minimall/config/ProductImageWebConfig.java) | 2 |
| [src/main/java/com/example/minimall/controller/AdminOrderController.java](../src/main/java/com/example/minimall/controller/AdminOrderController.java) | 4 |
| [src/main/java/com/example/minimall/controller/AuthController.java](../src/main/java/com/example/minimall/controller/AuthController.java) | 5 |
| [src/main/java/com/example/minimall/controller/CartController.java](../src/main/java/com/example/minimall/controller/CartController.java) | 8 |
| [src/main/java/com/example/minimall/controller/CategoryController.java](../src/main/java/com/example/minimall/controller/CategoryController.java) | 4 |
| [src/main/java/com/example/minimall/controller/OrderController.java](../src/main/java/com/example/minimall/controller/OrderController.java) | 7 |
| [src/main/java/com/example/minimall/controller/PaymentController.java](../src/main/java/com/example/minimall/controller/PaymentController.java) | 4 |
| [src/main/java/com/example/minimall/controller/ProductController.java](../src/main/java/com/example/minimall/controller/ProductController.java) | 8 |
| [src/main/java/com/example/minimall/controller/RefundController.java](../src/main/java/com/example/minimall/controller/RefundController.java) | 6 |
| [src/main/java/com/example/minimall/controller/UserAddressController.java](../src/main/java/com/example/minimall/controller/UserAddressController.java) | 7 |
| [src/main/java/com/example/minimall/dto/AddressSaveRequest.java](../src/main/java/com/example/minimall/dto/AddressSaveRequest.java) | 14 |
| [src/main/java/com/example/minimall/dto/CartAddRequest.java](../src/main/java/com/example/minimall/dto/CartAddRequest.java) | 4 |
| [src/main/java/com/example/minimall/dto/CartCheckedRequest.java](../src/main/java/com/example/minimall/dto/CartCheckedRequest.java) | 2 |
| [src/main/java/com/example/minimall/dto/CartCheckoutRequest.java](../src/main/java/com/example/minimall/dto/CartCheckoutRequest.java) | 2 |
| [src/main/java/com/example/minimall/dto/CartItemView.java](../src/main/java/com/example/minimall/dto/CartItemView.java) | 24 |
| [src/main/java/com/example/minimall/dto/CartQuantityRequest.java](../src/main/java/com/example/minimall/dto/CartQuantityRequest.java) | 2 |
| [src/main/java/com/example/minimall/dto/CartResponse.java](../src/main/java/com/example/minimall/dto/CartResponse.java) | 12 |
| [src/main/java/com/example/minimall/dto/CategoryCreateRequest.java](../src/main/java/com/example/minimall/dto/CategoryCreateRequest.java) | 2 |
| [src/main/java/com/example/minimall/dto/MockPaymentRequest.java](../src/main/java/com/example/minimall/dto/MockPaymentRequest.java) | 2 |
| [src/main/java/com/example/minimall/dto/OrderCreateRequest.java](../src/main/java/com/example/minimall/dto/OrderCreateRequest.java) | 6 |
| [src/main/java/com/example/minimall/dto/OrderPageResponse.java](../src/main/java/com/example/minimall/dto/OrderPageResponse.java) | 8 |
| [src/main/java/com/example/minimall/dto/ProductCreateRequest.java](../src/main/java/com/example/minimall/dto/ProductCreateRequest.java) | 10 |
| [src/main/java/com/example/minimall/dto/ProductPageResponse.java](../src/main/java/com/example/minimall/dto/ProductPageResponse.java) | 8 |
| [src/main/java/com/example/minimall/dto/ProductStatusUpdateRequest.java](../src/main/java/com/example/minimall/dto/ProductStatusUpdateRequest.java) | 4 |
| [src/main/java/com/example/minimall/dto/ProductUpdateRequest.java](../src/main/java/com/example/minimall/dto/ProductUpdateRequest.java) | 6 |
| [src/main/java/com/example/minimall/dto/RefundCreateRequest.java](../src/main/java/com/example/minimall/dto/RefundCreateRequest.java) | 2 |
| [src/main/java/com/example/minimall/dto/RefundReviewRequest.java](../src/main/java/com/example/minimall/dto/RefundReviewRequest.java) | 6 |
| [src/main/java/com/example/minimall/dto/UserLoginRequest.java](../src/main/java/com/example/minimall/dto/UserLoginRequest.java) | 4 |
| [src/main/java/com/example/minimall/dto/UserLoginResponse.java](../src/main/java/com/example/minimall/dto/UserLoginResponse.java) | 6 |
| [src/main/java/com/example/minimall/dto/UserRegisterRequest.java](../src/main/java/com/example/minimall/dto/UserRegisterRequest.java) | 4 |
| [src/main/java/com/example/minimall/entity/AppUser.java](../src/main/java/com/example/minimall/entity/AppUser.java) | 10 |
| [src/main/java/com/example/minimall/entity/CartItem.java](../src/main/java/com/example/minimall/entity/CartItem.java) | 10 |
| [src/main/java/com/example/minimall/entity/Category.java](../src/main/java/com/example/minimall/entity/Category.java) | 6 |
| [src/main/java/com/example/minimall/entity/Order.java](../src/main/java/com/example/minimall/entity/Order.java) | 39 |
| [src/main/java/com/example/minimall/entity/OrderItem.java](../src/main/java/com/example/minimall/entity/OrderItem.java) | 12 |
| [src/main/java/com/example/minimall/entity/OrderShippingAddress.java](../src/main/java/com/example/minimall/entity/OrderShippingAddress.java) | 14 |
| [src/main/java/com/example/minimall/entity/Payment.java](../src/main/java/com/example/minimall/entity/Payment.java) | 20 |
| [src/main/java/com/example/minimall/entity/Product.java](../src/main/java/com/example/minimall/entity/Product.java) | 20 |
| [src/main/java/com/example/minimall/entity/RefundPayment.java](../src/main/java/com/example/minimall/entity/RefundPayment.java) | 24 |
| [src/main/java/com/example/minimall/entity/RefundRequest.java](../src/main/java/com/example/minimall/entity/RefundRequest.java) | 32 |
| [src/main/java/com/example/minimall/entity/UserAddress.java](../src/main/java/com/example/minimall/entity/UserAddress.java) | 22 |
| [src/main/java/com/example/minimall/exception/CategoryAlreadyExistsException.java](../src/main/java/com/example/minimall/exception/CategoryAlreadyExistsException.java) | 1 |
| [src/main/java/com/example/minimall/exception/ForbiddenException.java](../src/main/java/com/example/minimall/exception/ForbiddenException.java) | 1 |
| [src/main/java/com/example/minimall/exception/GlobalExceptionHandler.java](../src/main/java/com/example/minimall/exception/GlobalExceptionHandler.java) | 12 |
| [src/main/java/com/example/minimall/exception/LoginFailedException.java](../src/main/java/com/example/minimall/exception/LoginFailedException.java) | 1 |
| [src/main/java/com/example/minimall/exception/OrderCancelException.java](../src/main/java/com/example/minimall/exception/OrderCancelException.java) | 1 |
| [src/main/java/com/example/minimall/exception/OrderCreateException.java](../src/main/java/com/example/minimall/exception/OrderCreateException.java) | 1 |
| [src/main/java/com/example/minimall/exception/OrderNotFoundException.java](../src/main/java/com/example/minimall/exception/OrderNotFoundException.java) | 1 |
| [src/main/java/com/example/minimall/exception/ProductNotFoundException.java](../src/main/java/com/example/minimall/exception/ProductNotFoundException.java) | 1 |
| [src/main/java/com/example/minimall/exception/UsernameAlreadyExistsException.java](../src/main/java/com/example/minimall/exception/UsernameAlreadyExistsException.java) | 1 |
| [src/main/java/com/example/minimall/mapper/AppUserMapper.java](../src/main/java/com/example/minimall/mapper/AppUserMapper.java) | 4 |
| [src/main/java/com/example/minimall/mapper/CartMapper.java](../src/main/java/com/example/minimall/mapper/CartMapper.java) | 11 |
| [src/main/java/com/example/minimall/mapper/CategoryMapper.java](../src/main/java/com/example/minimall/mapper/CategoryMapper.java) | 3 |
| [src/main/java/com/example/minimall/mapper/OrderDetailMapper.java](../src/main/java/com/example/minimall/mapper/OrderDetailMapper.java) | 4 |
| [src/main/java/com/example/minimall/mapper/OrderMapper.java](../src/main/java/com/example/minimall/mapper/OrderMapper.java) | 15 |
| [src/main/java/com/example/minimall/mapper/PaymentMapper.java](../src/main/java/com/example/minimall/mapper/PaymentMapper.java) | 4 |
| [src/main/java/com/example/minimall/mapper/ProductMapper.java](../src/main/java/com/example/minimall/mapper/ProductMapper.java) | 10 |
| [src/main/java/com/example/minimall/mapper/RefundMapper.java](../src/main/java/com/example/minimall/mapper/RefundMapper.java) | 11 |
| [src/main/java/com/example/minimall/mapper/UserAddressMapper.java](../src/main/java/com/example/minimall/mapper/UserAddressMapper.java) | 9 |
| [src/main/java/com/example/minimall/MiniMallApplication.java](../src/main/java/com/example/minimall/MiniMallApplication.java) | 1 |
| [src/main/java/com/example/minimall/payment/MockPaymentGateway.java](../src/main/java/com/example/minimall/payment/MockPaymentGateway.java) | 3 |
| [src/main/java/com/example/minimall/payment/PaymentGateway.java](../src/main/java/com/example/minimall/payment/PaymentGateway.java) | 3 |
| [src/main/java/com/example/minimall/scheduling/OrderExpirationScheduler.java](../src/main/java/com/example/minimall/scheduling/OrderExpirationScheduler.java) | 2 |
| [src/main/java/com/example/minimall/service/CartService.java](../src/main/java/com/example/minimall/service/CartService.java) | 11 |
| [src/main/java/com/example/minimall/service/CategoryService.java](../src/main/java/com/example/minimall/service/CategoryService.java) | 4 |
| [src/main/java/com/example/minimall/service/OrderExpirationService.java](../src/main/java/com/example/minimall/service/OrderExpirationService.java) | 2 |
| [src/main/java/com/example/minimall/service/OrderInventoryService.java](../src/main/java/com/example/minimall/service/OrderInventoryService.java) | 2 |
| [src/main/java/com/example/minimall/service/OrderService.java](../src/main/java/com/example/minimall/service/OrderService.java) | 12 |
| [src/main/java/com/example/minimall/service/PaymentService.java](../src/main/java/com/example/minimall/service/PaymentService.java) | 4 |
| [src/main/java/com/example/minimall/service/ProductImageService.java](../src/main/java/com/example/minimall/service/ProductImageService.java) | 3 |
| [src/main/java/com/example/minimall/service/ProductImageStorage.java](../src/main/java/com/example/minimall/service/ProductImageStorage.java) | 4 |
| [src/main/java/com/example/minimall/service/ProductImageUploadService.java](../src/main/java/com/example/minimall/service/ProductImageUploadService.java) | 3 |
| [src/main/java/com/example/minimall/service/ProductService.java](../src/main/java/com/example/minimall/service/ProductService.java) | 6 |
| [src/main/java/com/example/minimall/service/RefundService.java](../src/main/java/com/example/minimall/service/RefundService.java) | 11 |
| [src/main/java/com/example/minimall/service/UserAddressService.java](../src/main/java/com/example/minimall/service/UserAddressService.java) | 9 |
| [src/main/java/com/example/minimall/service/UserService.java](../src/main/java/com/example/minimall/service/UserService.java) | 5 |
