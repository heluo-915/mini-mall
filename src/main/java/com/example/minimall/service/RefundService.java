package com.example.minimall.service;

import com.example.minimall.dto.*;
import com.example.minimall.entity.*;
import com.example.minimall.exception.*;
import com.example.minimall.mapper.*;
import com.example.minimall.payment.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
public class RefundService {
    private final AppUserMapper users;
    private final UserService userService;
    private final OrderMapper orders;
    private final OrderDetailMapper details;
    private final ProductMapper products;
    private final PaymentMapper payments;
    private final RefundMapper refunds;
    private final PaymentGateway gateway;

    // 通过构造方法初始化RefundService，并注入所需依赖
    public RefundService(AppUserMapper users, UserService userService, OrderMapper orders,
                         OrderDetailMapper details, ProductMapper products, PaymentMapper payments,
                         RefundMapper refunds, PaymentGateway gateway) {
        this.users = users;
        this.userService = userService;
        this.orders = orders;
        this.details = details;
        this.products = products;
        this.payments = payments;
        this.refunds = refunds;
        this.gateway = gateway;
    }

    // 构造退款或订单状态冲突对应的409异常
    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

    // 检查订单存在且属于申请退款的用户
    private Order requireOwned(Order order, Long userId) {
        if (order == null) throw new OrderNotFoundException("订单不存在");
        if (!userId.equals(order.getUserId())) throw new ForbiddenException("无权访问该订单");
        return order;
    }

    // 锁定买家记录，协调退款与支付、取消操作的并发顺序
    private void lockUser(Long id) {
        if (users.lockById(id) == null) throw new LoginFailedException("请重新登录");
    }

    // 按预期旧状态更新订单状态，更新失败时抛出冲突异常
    private void transition(Long orderId, int from, int to) {
        if (orders.changeRefundStatus(orderId, from, to) != 1) throw conflict("订单状态发生变化，请刷新后重试");
    }

    // 读取订单商品快照，兼容历史单商品订单并按商品编号排序
    private List<OrderItem> items(Order order) {
        List<OrderItem> items = details.findItems(order.getId());
        if (items.isEmpty()) {
            OrderItem old = new OrderItem();
            old.setProductId(order.getProductId());
            old.setProductName(order.getProductName());
            old.setProductPrice(order.getProductPrice());
            old.setBuyNum(order.getBuyNum());
            old.setLineAmount(order.getTotalAmount());
            items = List.of(old);
        }
        return items.stream().sorted(Comparator.comparing(OrderItem::getProductId)).toList();
    }

    // 为退款申请补充退款尝试流水和订单商品明细
    private RefundRequest enrich(RefundRequest request) {
        request.setAttempts(refunds.findAttempts(request.getId()));
        request.setItems(items(orders.findByOrderNo(request.getOrderNo())));
        return request;
    }

    // 检查本人已支付订单和支付流水，创建整单退款申请并变更订单状态
    @Transactional
    public RefundRequest apply(String orderNo, Long userId, RefundCreateRequest body) {
        lockUser(userId);
        Order order = requireOwned(orders.findForPayment(orderNo), userId);
        if (!Integer.valueOf(2).equals(order.getOrderStatus()))
            throw conflict("只有已支付订单可以申请退款，请勿重复申请");
        Payment payment = payments.findSucceeded(order.getId());
        if (payment == null || payment.getAmount().compareTo(order.getTotalAmount()) != 0)
            throw conflict("支付记录异常，无法申请退款");
        RefundRequest request = new RefundRequest();
        request.setRequestNo(UUID.randomUUID().toString().replace("-", ""));
        request.setOrderId(order.getId());
        request.setUserId(userId);
        request.setPaymentId(payment.getId());
        request.setAmount(payment.getAmount());
        request.setReason(body.getReason().trim());
        refunds.insertRequest(request);
        transition(order.getId(), 2, 3);
        return enrich(refunds.findById(request.getId()));
    }

    // 检查订单归属后读取退款历史并补充明细
    @Transactional(readOnly = true)
    public List<RefundRequest> history(String orderNo, Long userId) {
        Order order = requireOwned(orders.findByOrderNo(orderNo), userId);
        return refunds.findHistory(order.getId()).stream().map(this::enrich).toList();
    }

    // 校验管理员权限、状态和分页参数，返回退款申请分页
    @Transactional(readOnly = true)
    public RefundPageResponse adminPage(Long adminId, String status, int pageNum, int pageSize) {
        userService.requireAdmin(adminId);
        if (!Set.of("ALL", "PENDING", "APPROVED", "REJECTED", "REFUNDED").contains(status)
                || pageNum < 1 || pageSize < 1 || pageSize > 100)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "筛选状态或分页参数不正确");
        return new RefundPageResponse(refunds.findPage(status, (pageNum - 1L) * pageSize, pageSize)
                .stream().map(this::enrich).toList(), refunds.count(status), pageNum, pageSize);
    }

    // 审核退款申请；同意后模拟退款，成功则返还库存并完成申请
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public RefundRequest review(Long id, Long adminId, RefundReviewRequest body) {
        userService.requireAdmin(adminId);
        RefundRequest initial = refunds.findById(id);
        if (initial == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "退款申请不存在");
        // 先锁下单用户，再锁订单，与支付和取消订单保持相同的加锁顺序。
        lockUser(initial.getUserId());
        Order order = orders.findForPayment(initial.getOrderNo());
        RefundRequest request = refunds.lockById(id);
        if ("REFUNDED".equals(request.getStatus())) {
            if (body.getApproved()) return enrich(request);
            throw conflict("退款已完成，不能拒绝");
        }
        if ("REJECTED".equals(request.getStatus())) throw conflict("该申请已拒绝，请勿重复审核");
        if (!Integer.valueOf(3).equals(order.getOrderStatus())) throw conflict("当前订单状态不允许审核退款");
        String remark = body.getRemark() == null ? "" : body.getRemark().trim();
        if (!body.getApproved()) {
            if (!"PENDING".equals(request.getStatus())) throw conflict("已同意的退款只能重试处理，不能改为拒绝");
            if (remark.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "拒绝退款时请填写原因");
            if (refunds.review(id, "REJECTED", adminId, remark) != 1) throw conflict("申请状态发生变化");
            transition(order.getId(), 3, 2);
            return enrich(refunds.findById(id));
        }
        Payment payment = payments.findSucceeded(order.getId());
        if (payment == null || !payment.getId().equals(request.getPaymentId())
                || payment.getAmount().compareTo(request.getAmount()) != 0)
            throw conflict("原支付流水或退款金额不一致");
        if (!"MOCK".equals(gateway.channel()) || !"MOCK".equals(payment.getChannel()))
            throw conflict("当前仅支持模拟支付订单的模拟退款");
        List<OrderItem> items = items(order);
        for (OrderItem item : items) {
            if (products.findForOrder(item.getProductId()) == null)
                throw conflict("商品不存在，暂时无法返还库存，请先处理商品数据");
        }
        if ("PENDING".equals(request.getStatus()) && refunds.review(id, "APPROVED", adminId, remark) != 1)
            throw conflict("申请状态发生变化");
        String refundNo = UUID.randomUUID().toString().replace("-", "");
        // 调用本地模拟渠道执行退款，真实退款接入需要异步确认和对账。
        RefundResult result = gateway.refund(new RefundCommand(refundNo, payment.getPaymentNo(),
                payment.getChannelTradeNo(), payment.getAmount(), body.getOutcome() == MockPaymentRequest.Outcome.FAILURE));
        if (result == null || !refundNo.equals(result.refundNo()) || result.amount() == null
                || payment.getAmount().compareTo(result.amount()) != 0
                || (result.succeeded() && (result.channelRefundNo() == null || result.channelRefundNo().isBlank()
                || result.refundTime() == null)))
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "退款渠道结果异常，请刷新申请确认结果");
        RefundPayment attempt = new RefundPayment();
        attempt.setRefundNo(refundNo);
        attempt.setRequestId(id);
        attempt.setOrderId(order.getId());
        attempt.setPaymentId(payment.getId());
        attempt.setAmount(payment.getAmount());
        attempt.setChannel(gateway.channel());
        attempt.setStatus(result.succeeded() ? "SUCCEEDED" : "FAILED");
        if (result.succeeded()) {
            attempt.setChannelRefundNo(result.channelRefundNo());
            attempt.setRefundTime(result.refundTime());
        } else attempt.setFailureReason(result.failureReason() == null ? "模拟退款失败" : result.failureReason());
        refunds.insertPayment(attempt);
        if (result.succeeded()) {
            for (OrderItem item : items) {
                if (products.restoreStock(item.getProductId(), item.getBuyNum()) != 1)
                    throw conflict("库存返还失败，退款操作已回滚");
            }
            transition(order.getId(), 3, 4);
            if (refunds.complete(id, result.refundTime()) != 1) throw conflict("退款申请状态发生变化");
        }
        return enrich(refunds.findById(id));
    }
}
