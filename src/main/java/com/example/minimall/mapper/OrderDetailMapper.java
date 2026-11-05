package com.example.minimall.mapper;
import com.example.minimall.entity.*;
import org.apache.ibatis.annotations.*;
import java.util.List;
@Mapper
public interface OrderDetailMapper {
 @Insert("INSERT INTO order_item(order_id,product_id,product_name,product_price,buy_num,line_amount) VALUES(#{orderId},#{productId},#{productName},#{productPrice},#{buyNum},#{lineAmount})")
 int insertItem(OrderItem item);
 @Select("SELECT order_id,product_id,product_name,product_price,buy_num,line_amount FROM order_item WHERE order_id=#{orderId} ORDER BY product_id")
 List<OrderItem> findItems(@Param("orderId") Long orderId);
 @Insert("INSERT INTO order_shipping_address(order_id,receiver_name,receiver_phone,province,city,district,detail_address) VALUES(#{orderId},#{receiverName},#{receiverPhone},#{province},#{city},#{district},#{detailAddress})")
 int insertAddress(OrderShippingAddress address);
 @Select("SELECT order_id,receiver_name,receiver_phone,province,city,district,detail_address FROM order_shipping_address WHERE order_id=#{orderId}")
 OrderShippingAddress findAddress(@Param("orderId") Long orderId);
}
