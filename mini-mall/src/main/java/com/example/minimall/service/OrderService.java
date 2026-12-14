package com.example.minimall.service;

import com.example.minimall.dto.*;
import com.example.minimall.entity.*;
import com.example.minimall.exception.*;
import com.example.minimall.mapper.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.*;

@Service
public class OrderService {
 private final ProductMapper products;
 private final OrderMapper orders;
 private final OrderDetailMapper details;
 private final CartMapper carts;
 private final UserAddressMapper addresses;
 private final AppUserMapper users;
 private final PaymentMapper payments;
 private final RefundMapper refunds;
 private final UserService userService;
 private final OrderInventoryService inventory;
 private final com.example.minimall.config.OrderExpirationProperties expiration;
 // 通过构造方法初始化OrderService，并注入所需依赖
 public OrderService(ProductMapper products, OrderMapper orders, OrderDetailMapper details,
                     CartMapper carts, UserAddressMapper addresses, AppUserMapper users, PaymentMapper payments, RefundMapper refunds, OrderInventoryService inventory, com.example.minimall.config.OrderExpirationProperties expiration, UserService userService) {
  this.products=products; this.orders=orders; this.details=details;
  this.carts=carts; this.addresses=addresses; this.users=users; this.payments=payments; this.refunds=refunds; this.inventory=inventory; this.expiration=expiration; this.userService=userService;
 }
 // 锁定下单用户，协调该用户下单、取消及支付的并发操作
 private void lockUser(Long id) {
  if(users.lockById(id)==null) throw new LoginFailedException("请重新登录");
 }
 // 锁定并校验商品，用当前价格生成订单商品快照和小计
 private OrderItem prepare(Long productId, int quantity) {

  Product p=products.findForOrder(productId);
  if(p==null || !Integer.valueOf(1).equals(p.getStatus()) || p.getStock()<quantity)
   throw new OrderCreateException("商品已不存在、下架或库存不足，请刷新购物车");
  OrderItem item=new OrderItem(); item.setProductId(p.getId()); item.setProductName(p.getName());
  item.setProductPrice(p.getPrice()); item.setBuyNum(quantity);
  item.setLineAmount(p.getPrice().multiply(BigDecimal.valueOf(quantity)));
  return item;
 }
 // 扣减库存并保存订单、商品明细和收货地址快照，返回订单号
 private String save(Long userId, List<OrderItem> items, UserAddress address) {
  BigDecimal total=items.stream().map(OrderItem::getLineAmount).reduce(BigDecimal.ZERO,BigDecimal::add);
  if(total.compareTo(new BigDecimal("99999999.99"))>0)
   throw new OrderCreateException("订单金额超过上限，请拆分下单");
  for(OrderItem item:items)
   if(products.deductStock(item.getProductId(),item.getBuyNum())!=1)
    throw new OrderCreateException("商品已下架或库存不足");
  Order order=new Order(); order.setOrderNo(UUID.randomUUID().toString().replace("-",""));
  order.setUserId(userId); order.setTotalAmount(total); order.setOrderStatus(0);
  // 订单主表保留首件商品字段以兼容旧订单，新订单的商品以明细表为准。
  OrderItem first=items.getFirst(); order.setProductId(first.getProductId());
  order.setProductName(first.getProductName()); order.setProductPrice(first.getProductPrice());
  order.setBuyNum(first.getBuyNum()); orders.insert(order);
  for(OrderItem item:items) { item.setOrderId(order.getId()); details.insertItem(item); }
  if(address!=null) {
   OrderShippingAddress snapshot=new OrderShippingAddress(); snapshot.setOrderId(order.getId());
   snapshot.setReceiverName(address.getReceiverName()); snapshot.setReceiverPhone(address.getReceiverPhone());
   snapshot.setProvince(address.getProvince()); snapshot.setCity(address.getCity());
   snapshot.setDistrict(address.getDistrict()); snapshot.setDetailAddress(address.getDetailAddress());
   details.insertAddress(snapshot);
  }
  return order.getOrderNo();
 }
 // 在事务中结算已勾选商品，保存订单后删除对应购物车记录
 @Transactional
 public String checkout(CartCheckoutRequest request, Long userId) {
  lockUser(userId);
  UserAddress address=addresses.findOwned(request.getAddressId(),userId);
  if(address==null) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"收货地址不存在，请重新选择");

  List<CartItem> selected=carts.findChecked(userId);

  if(selected.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"请先勾选购物车商品");

  List<OrderItem> items=new ArrayList<>();

  for(CartItem row:selected) items.add(prepare(row.getProductId(),row.getQuantity()));

  String no=save(userId,items,address);

  for(CartItem row:selected) {
   if(carts.deleteOwned(row.getId(),userId)!=1) throw new OrderCreateException("购物车发生变化，请重试");
  }
  return no;
 }
 // 保留旧版单商品下单接口以兼容旧客户端，当前页面通过购物车结算并提交收货地址。
 // 兼容旧版单商品下单，在事务中检查商品并保存订单
 @Transactional
 public String create(OrderCreateRequest request, Long userId) {
  lockUser(userId);
  return save(userId,List.of(prepare(request.getProductId(),request.getBuyNum())),null);
 }
 // 在事务中取消本人待支付订单，并返还订单对应库存
 @Transactional
 public void cancel(String orderNo, Long userId) {
  lockUser(userId);
  Order order=findByOrderNo(orderNo,userId);
  if(orders.cancelByOrderNo(orderNo)!=1) throw new OrderCancelException("当前状态不允许取消");
  inventory.restore(order);
 }
 // 为订单补充明细、地址、支付退款信息和支付期限
 private Order enrich(Order order) {
  if(order.getCreateTime()!=null) {
   var deadline=order.getCreateTime().plusMinutes(expiration.getTimeoutMinutes());
   order.setPaymentDeadline(deadline);
   order.setPaymentExpired(Integer.valueOf(0).equals(order.getOrderStatus()) && !orders.databaseTime().isBefore(deadline));
  }
  List<OrderItem> items=details.findItems(order.getId());
  if(items.isEmpty()) {
   OrderItem old=new OrderItem(); old.setOrderId(order.getId()); old.setProductId(order.getProductId());
   old.setProductName(order.getProductName()); old.setProductPrice(order.getProductPrice());
   old.setBuyNum(order.getBuyNum()); old.setLineAmount(order.getTotalAmount()); items=List.of(old);
  }
  order.setLatestRefund(refunds.findLatest(order.getId()));
  order.setPayment(payments.findLatest(order.getId()));
  order.setItems(items); order.setShippingAddress(details.findAddress(order.getId())); return order;
 }
 // 查询订单并检查归属，返回补充完整信息后的订单
 @Transactional(readOnly=true)
 public Order findByOrderNo(String no, Long userId) {
  Order order=orders.findByOrderNo(no);
  if(order==null) throw new OrderNotFoundException("订单不存在");
  if(!userId.equals(order.getUserId())) throw new ForbiddenException("无权访问该订单");
  return enrich(order);
 }
 // 分页查询当前用户的订单并补全各订单信息
 @Transactional(readOnly=true)
 public OrderPageResponse findMyOrders(Long userId,int pageNum,int pageSize) {
  OrderPageResponse response=new OrderPageResponse();
  response.setRecords(orders.findPageByUserId(userId,(pageNum-1L)*pageSize,pageSize).stream().map(this::enrich).toList());
  response.setTotal(orders.countByUserId(userId)); response.setPageNum(pageNum); response.setPageSize(pageSize);
  return response;
 }

 // 校验管理员权限和筛选参数，分页查询全部订单
 @Transactional(readOnly=true)
 public OrderPageResponse findAdminPage(Long adminId,int pageNum,int pageSize,String orderNo,
                                        Long userId,String username,Integer status) {
  userService.requireAdmin(adminId);
  String number=orderNo.trim(),buyer=username.trim();
  if(pageNum<1 || pageSize<1 || pageSize>100 || number.length()>64 || buyer.length()>50
      || (userId!=null && userId<1) || (status!=null && (status<0 || status>4)))
   throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"订单筛选或分页参数不正确");
  OrderPageResponse response=new OrderPageResponse();
  response.setRecords(orders.findAdminPage(number,userId,buyer,status,(pageNum-1L)*pageSize,pageSize)
      .stream().map(this::enrich).toList());
  response.setTotal(orders.countAdmin(number,userId,buyer,status));
  response.setPageNum(pageNum); response.setPageSize(pageSize);
  return response;
 }
 // 校验管理员权限，查询订单及完整支付、退款历史
 @Transactional(readOnly=true)
 public AdminOrderDetailResponse findAdminDetail(Long adminId,String orderNo) {
  userService.requireAdmin(adminId);
  Order order=orders.findAdminDetail(orderNo);
  if(order==null) throw new OrderNotFoundException("订单不存在");
  enrich(order);
  List<RefundRequest> history=refunds.findHistory(order.getId());
  for(RefundRequest request:history) {
   request.setAttempts(refunds.findAttempts(request.getId()));
   request.setItems(order.getItems());
  }
  return new AdminOrderDetailResponse(order,payments.findByOrderId(order.getId()),history);
 }
}
