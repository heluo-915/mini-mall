package com.example.minimall.mapper;

import com.example.minimall.entity.Order;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface OrderMapper {
    // LOCATE treats % and _ literally; all filters are bound parameters shared by list and count.
    String ADMIN_FILTER = """
        FROM orders o LEFT JOIN app_user u ON u.id=o.user_id
        WHERE (#{orderNo}='' OR LOCATE(#{orderNo},o.order_no)>0)
          AND (#{userId} IS NULL OR o.user_id=#{userId})
          AND (#{username}='' OR LOCATE(#{username},u.username)>0)
          AND (#{status} IS NULL OR o.order_status=#{status})
        """;

    @Select("SELECT o.*,u.username AS buyer_username " + ADMIN_FILTER + " ORDER BY o.id DESC LIMIT #{limit} OFFSET #{offset}")
    List<Order> findAdminPage(@Param("orderNo") String orderNo,@Param("userId") Long userId,
            @Param("username") String username,@Param("status") Integer status,
            @Param("offset") long offset,@Param("limit") int limit);

    @Select("SELECT COUNT(*) " + ADMIN_FILTER)
    long countAdmin(@Param("orderNo") String orderNo,@Param("userId") Long userId,
            @Param("username") String username,@Param("status") Integer status);

    @Select("SELECT o.*,u.username AS buyer_username FROM orders o LEFT JOIN app_user u ON u.id=o.user_id WHERE o.order_no=#{orderNo}")
    Order findAdminDetail(@Param("orderNo") String orderNo);

    @Select("""
        SELECT id,order_no,user_id FROM orders
        WHERE order_status=0 AND create_time<=DATE_SUB(CURRENT_TIMESTAMP,INTERVAL #{minutes} MINUTE)
          AND id>#{afterId} ORDER BY id LIMIT #{limit}
        """)
    List<Order> findExpiredCandidates(@Param("minutes") int minutes,@Param("afterId") long afterId,@Param("limit") int limit);

    @Select("SELECT COUNT(*)>0 FROM orders WHERE id=#{id} AND create_time<=DATE_SUB(CURRENT_TIMESTAMP,INTERVAL #{minutes} MINUTE)")
    boolean isPaymentExpired(@Param("id") Long id,@Param("minutes") int minutes);

    @Select("SELECT CURRENT_TIMESTAMP")
    java.time.LocalDateTime databaseTime();

    @Update("""
        UPDATE orders SET order_status=1,cancel_reason='PAYMENT_TIMEOUT',cancel_time=CURRENT_TIMESTAMP
        WHERE id=#{id} AND order_status=0
          AND create_time<=DATE_SUB(CURRENT_TIMESTAMP,INTERVAL #{minutes} MINUTE)
        """)
    int cancelExpired(@Param("id") Long id,@Param("minutes") int minutes);

    @Update("UPDATE orders SET order_status=#{next} WHERE id=#{id} AND order_status=#{expected}")
    int changeRefundStatus(@Param("id") Long id,@Param("expected") int expected,@Param("next") int next);

    @Select("SELECT * FROM orders WHERE order_no=#{orderNo} FOR UPDATE")
    Order findForPayment(@Param("orderNo") String orderNo);

    @Update("UPDATE orders SET order_status=2 WHERE id=#{id} AND order_status=0 AND create_time>DATE_SUB(CURRENT_TIMESTAMP,INTERVAL #{minutes} MINUTE)")
    int markPaid(@Param("id") Long id,@Param("minutes") int minutes);

    @Insert("""
    
            INSERT INTO orders (
        order_no, user_id, product_id, product_name,
        product_price, buy_num, total_amount, order_status
    )
    VALUES (
        #{orderNo}, #{userId}, #{productId}, #{productName},
        #{productPrice}, #{buyNum}, #{totalAmount}, #{orderStatus}
    )
    """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Order order);

    @Select("select id,order_no,user_id,product_id,product_name,product_price,buy_num,total_amount,order_status,create_time,cancel_time,cancel_reason  from orders WHERE order_no = #{orderNo}")
    Order findByOrderNo(@Param("orderNo") String orderNo);

    @Update("UPDATE orders SET order_status = 1, cancel_reason = 'USER', cancel_time = CURRENT_TIMESTAMP WHERE order_no = #{orderNo} AND order_status = 0")
    int cancelByOrderNo(@Param("orderNo") String orderNo);

    @Select("""
        SELECT id, order_no, user_id, product_id,
               product_name, product_price, buy_num,
               total_amount, order_status, create_time, cancel_time, cancel_reason
        FROM orders
        WHERE user_id = #{userId}
        ORDER BY id DESC
        LIMIT #{pageSize} OFFSET #{offset}
        """)
    List<Order> findPageByUserId(
            @Param("userId") Long userId,
            @Param("offset") long offset,
            @Param("pageSize") int pageSize
    );
    @Select("""
        SELECT COUNT(*)
        FROM orders
        WHERE user_id = #{userId}
        """)
    long countByUserId(@Param("userId") Long userId);
}
