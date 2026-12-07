package com.example.minimall.mapper;

import com.example.minimall.entity.Payment;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface PaymentMapper {
    String COLUMNS = "id,payment_no,order_id,amount,channel,status,channel_trade_no,failure_reason,create_time,paid_time";

    // 保存一次支付尝试的流水记录
    @Insert("""
        INSERT INTO payment(payment_no,order_id,amount,channel,status,channel_trade_no,failure_reason,paid_time)
        VALUES(#{paymentNo},#{orderId},#{amount},#{channel},#{status},#{channelTradeNo},#{failureReason},#{paidTime})
        """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Payment payment);

    // 查询订单最近一次支付尝试
    @Select("SELECT " + COLUMNS + " FROM payment WHERE order_id=#{orderId} ORDER BY id DESC LIMIT 1")
    Payment findLatest(@Param("orderId") Long orderId);

    // 查询订单的成功支付流水
    @Select("SELECT " + COLUMNS + " FROM payment WHERE order_id=#{orderId} AND status='SUCCEEDED'")
    Payment findSucceeded(@Param("orderId") Long orderId);

    // 查询指定订单的支付流水列表
    @Select("SELECT " + COLUMNS + " FROM payment WHERE order_id=#{orderId} ORDER BY id DESC")
    List<Payment> findByOrderId(@Param("orderId") Long orderId);
}
