package com.example.minimall.mapper;

import com.example.minimall.entity.Order;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface OrderMapper {
    // LOCATE 将 % 和 _ 作为普通字符匹配，列表和总数查询共用参数化筛选条件。
    String ADMIN_FILTER = """
        FROM orders o LEFT JOIN app_user u ON u.id=o.user_id
        WHERE (#{orderNo}='' OR LOCATE(#{orderNo},o.order_no)>0)
          AND (#{userId} IS NULL OR o.user_id=#{userId})
          AND (#{username}='' OR LOCATE(#{username},u.username)>0)
          AND (#{status} IS NULL OR o.order_status=#{status})
        """;

    // 关联买家信息，按管理员筛选条件分页查询订单
    @Select("SELECT o.*,u.username AS buyer_username " + ADMIN_FILTER + " ORDER BY o.id DESC LIMIT #{limit} OFFSET #{offset}")
    List<Order> findAdminPage(@Param("orderNo") String orderNo,@Param("userId") Long userId,
            @Param("username") String username,@Param("status") Integer status,
            @Param("offset") long offset,@Param("limit") int limit);

    // 按与管理员订单分页相同的筛选条件统计总数
    @Select("SELECT COUNT(*) " + ADMIN_FILTER)
    long countAdmin(@Param("orderNo") String orderNo,@Param("userId") Long userId,
            @Param("username") String username,@Param("status") Integer status);

    // 按订单号查询订单及买家信息
    @Select("SELECT o.*,u.username AS buyer_username FROM orders o LEFT JOIN app_user u ON u.id=o.user_id WHERE o.order_no=#{orderNo}")
    Order findAdminDetail(@Param("orderNo") String orderNo);

    // 从上次游标后分批查找已超时的待支付订单
    @Select("""
        SELECT id,order_no,user_id FROM orders
        WHERE order_status=0 AND create_time<=DATE_SUB(CURRENT_TIMESTAMP,INTERVAL #{minutes} MINUTE)
          AND id>#{afterId} ORDER BY id LIMIT #{limit}
        """)
    List<Order> findExpiredCandidates(@Param("minutes") int minutes,@Param("afterId") long afterId,@Param("limit") int limit);

    // 使用数据库时间判断指定订单是否超过支付期限
    @Select("SELECT COUNT(*)>0 FROM orders WHERE id=#{id} AND create_time<=DATE_SUB(CURRENT_TIMESTAMP,INTERVAL #{minutes} MINUTE)")
    boolean isPaymentExpired(@Param("id") Long id,@Param("minutes") int minutes);

    // 读取数据库当前时间，统一支付期限判断的时间来源
    @Select("SELECT CURRENT_TIMESTAMP")
    java.time.LocalDateTime databaseTime();

    // 仅关闭仍待支付且已经超时的订单，并记录关闭原因和时间
    @Update("""
        UPDATE orders SET order_status=1,cancel_reason='PAYMENT_TIMEOUT',cancel_time=CURRENT_TIMESTAMP
        WHERE id=#{id} AND order_status=0
          AND create_time<=DATE_SUB(CURRENT_TIMESTAMP,INTERVAL #{minutes} MINUTE)
        """)
    int cancelExpired(@Param("id") Long id,@Param("minutes") int minutes);

    // 仅在订单状态符合预期时更新为目标退款相关状态
    @Update("UPDATE orders SET order_status=#{next} WHERE id=#{id} AND order_status=#{expected}")
    int changeRefundStatus(@Param("id") Long id,@Param("expected") int expected,@Param("next") int next);

    // 按订单号查询并锁定订单，协调支付、退款及超时关闭
    @Select("SELECT * FROM orders WHERE order_no=#{orderNo} FOR UPDATE")
    Order findForPayment(@Param("orderNo") String orderNo);

    // 仅将未超时的待支付订单更新为已支付
    @Update("UPDATE orders SET order_status=2 WHERE id=#{id} AND order_status=0 AND create_time>DATE_SUB(CURRENT_TIMESTAMP,INTERVAL #{minutes} MINUTE)")
    int markPaid(@Param("id") Long id,@Param("minutes") int minutes);

    // 插入订单主记录，并回填自增订单编号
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

    // 按订单号查询订单主记录
    @Select("select id,order_no,user_id,product_id,product_name,product_price,buy_num,total_amount,order_status,create_time,cancel_time,cancel_reason  from orders WHERE order_no = #{orderNo}")
    Order findByOrderNo(@Param("orderNo") String orderNo);

    // 仅将指定待支付订单标记为用户取消
    @Update("UPDATE orders SET order_status = 1, cancel_reason = 'USER', cancel_time = CURRENT_TIMESTAMP WHERE order_no = #{orderNo} AND order_status = 0")
    int cancelByOrderNo(@Param("orderNo") String orderNo);

    // 按下单用户查询订单，按编号倒序分页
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
    // 统计指定用户的订单总数
    @Select("""
        SELECT COUNT(*)
        FROM orders
        WHERE user_id = #{userId}
        """)
    long countByUserId(@Param("userId") Long userId);
}
