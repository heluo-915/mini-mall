package com.example.minimall.mapper;

import com.example.minimall.dto.CartItemView;
import com.example.minimall.entity.CartItem;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface CartMapper {
    @Select("SELECT id,user_id,product_id,quantity,is_checked AS checked FROM cart_item WHERE user_id=#{userId} AND is_checked=1 ORDER BY product_id FOR UPDATE")
    List<CartItem> findChecked(@Param("userId") Long userId);

    String ITEM_COLUMNS = "id, user_id, product_id, quantity, is_checked AS checked";

    @Select("SELECT " + ITEM_COLUMNS + " FROM cart_item WHERE id = #{id} AND user_id = #{userId}")
    CartItem findOwned(@Param("id") Long id, @Param("userId") Long userId);

    @Select("SELECT " + ITEM_COLUMNS + " FROM cart_item WHERE user_id = #{userId} AND product_id = #{productId}")
    CartItem findByProduct(@Param("userId") Long userId, @Param("productId") Long productId);

    @Select("""
        SELECT c.id, c.product_id, c.quantity, c.is_checked AS checked,
               p.name AS product_name, p.price AS product_price, p.image_url, p.stock, p.status
        FROM cart_item c
        LEFT JOIN product p ON p.id = c.product_id
        WHERE c.user_id = #{userId}
        ORDER BY c.id DESC
        """)
    List<CartItemView> findViews(@Param("userId") Long userId);

    @Insert("""
        INSERT INTO cart_item (user_id, product_id, quantity, is_checked)
        VALUES (#{userId}, #{productId}, #{quantity}, #{checked})
        """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(CartItem item);

    @Update("UPDATE cart_item SET quantity = #{quantity}, is_checked = 1 WHERE id = #{id} AND user_id = #{userId}")
    int mergeQuantity(@Param("id") Long id, @Param("userId") Long userId, @Param("quantity") int quantity);

    @Update("UPDATE cart_item SET quantity = #{quantity} WHERE id = #{id} AND user_id = #{userId}")
    int updateQuantity(@Param("id") Long id, @Param("userId") Long userId, @Param("quantity") int quantity);

    @Update("UPDATE cart_item SET is_checked = #{checked} WHERE id = #{id} AND user_id = #{userId}")
    int updateChecked(@Param("id") Long id, @Param("userId") Long userId, @Param("checked") boolean checked);

    @Update("UPDATE cart_item SET is_checked = 0 WHERE user_id = #{userId}")
    int clearChecked(@Param("userId") Long userId);

    @Update("""
        UPDATE cart_item c
        JOIN product p ON p.id = c.product_id
        SET c.is_checked = 1
        WHERE c.user_id = #{userId} AND p.status = 1 AND p.stock >= c.quantity
        """)
    int checkAvailable(@Param("userId") Long userId);

    @Delete("DELETE FROM cart_item WHERE id = #{id} AND user_id = #{userId}")
    int deleteOwned(@Param("id") Long id, @Param("userId") Long userId);
}
