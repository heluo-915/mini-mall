package com.example.minimall.mapper;
import com.example.minimall.entity.*;
import org.apache.ibatis.annotations.*;
import java.util.List;
import java.time.LocalDateTime;

@Mapper
public interface RefundMapper {
    String COLUMNS="r.id,r.request_no,r.order_id,o.order_no,r.user_id,r.payment_id,r.amount,r.reason,r.status,r.review_remark,r.reviewer_id,r.create_time,r.review_time,r.refund_time";
    @Insert("""
        INSERT INTO refund_request(request_no,order_id,user_id,payment_id,amount,reason,status)
        VALUES(#{requestNo},#{orderId},#{userId},#{paymentId},#{amount},#{reason},'PENDING')
        """)
    @Options(useGeneratedKeys=true,keyProperty="id")
    int insertRequest(RefundRequest request);
    @Select("SELECT "+COLUMNS+" FROM refund_request r JOIN orders o ON o.id=r.order_id WHERE r.id=#{id}")
    RefundRequest findById(@Param("id") Long id);
    @Select("SELECT "+COLUMNS+" FROM refund_request r JOIN orders o ON o.id=r.order_id WHERE r.id=#{id} FOR UPDATE")
    RefundRequest lockById(@Param("id") Long id);
    @Select("SELECT "+COLUMNS+" FROM refund_request r JOIN orders o ON o.id=r.order_id WHERE r.order_id=#{orderId} ORDER BY r.id DESC LIMIT 1")
    RefundRequest findLatest(@Param("orderId") Long orderId);
    @Select("SELECT "+COLUMNS+" FROM refund_request r JOIN orders o ON o.id=r.order_id WHERE r.order_id=#{orderId} ORDER BY r.id DESC")
    List<RefundRequest> findHistory(@Param("orderId") Long orderId);
    @Select("SELECT "+COLUMNS+" FROM refund_request r JOIN orders o ON o.id=r.order_id WHERE (#{status}='ALL' OR r.status=#{status}) ORDER BY r.id DESC LIMIT #{limit} OFFSET #{offset}")
    List<RefundRequest> findPage(@Param("status") String status,@Param("offset") long offset,@Param("limit") int limit);
    @Select("SELECT COUNT(*) FROM refund_request WHERE (#{status}='ALL' OR status=#{status})")
    long count(@Param("status") String status);
    @Update("UPDATE refund_request SET status=#{status},reviewer_id=#{adminId},review_remark=#{remark},review_time=CURRENT_TIMESTAMP WHERE id=#{id} AND status='PENDING'")
    int review(@Param("id") Long id,@Param("status") String status,@Param("adminId") Long adminId,@Param("remark") String remark);
    @Update("UPDATE refund_request SET status='REFUNDED',refund_time=#{time} WHERE id=#{id} AND status='APPROVED'")
    int complete(@Param("id") Long id,@Param("time") LocalDateTime time);
    @Insert("""
        INSERT INTO refund_payment(refund_no,request_id,order_id,payment_id,amount,channel,status,channel_refund_no,failure_reason,refund_time)
        VALUES(#{refundNo},#{requestId},#{orderId},#{paymentId},#{amount},#{channel},#{status},#{channelRefundNo},#{failureReason},#{refundTime})
        """)
    int insertPayment(RefundPayment payment);
    @Select("SELECT id,refund_no,request_id,order_id,payment_id,amount,channel,status,channel_refund_no,failure_reason,create_time,refund_time FROM refund_payment WHERE request_id=#{id} ORDER BY id DESC")
    List<RefundPayment> findAttempts(@Param("id") Long id);
}
