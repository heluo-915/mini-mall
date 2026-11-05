package com.example.minimall.mapper;

import com.example.minimall.entity.Product;
import org.apache.ibatis.annotations.*;

import java.math.BigDecimal;
import java.util.List;

@Mapper
public interface ProductMapper {
    @Select("SELECT id,name,price,stock,status FROM product WHERE id=#{id} FOR UPDATE")
    Product findForOrder(@Param("id") Long id);
    @Select("SELECT id, name, price, stock, status, create_time, update_time,category_id,image_url FROM product WHERE id = #{id}")
    Product findById(@Param("id") Long id);

    @Insert("INSERT INTO product (name, price, stock,category_id)VALUES (#{name},#{price},#{stock},#{categoryId})")
    int addProduct(Product product);

    @Update("""
        UPDATE product
        SET image_url = #{imageUrl}
        WHERE id = #{id} AND image_url <=> #{oldImageUrl}
        """)
    int updateImage(
            @Param("id") Long id,
            @Param("imageUrl") String imageUrl,
            @Param("oldImageUrl") String oldImageUrl
    );

    @Update("""
    UPDATE product
    SET status = #{status}
    WHERE id = #{id}
    """)
    int updateStatus(@Param("id") Long id,@Param("status") Integer status);

    @Update("UPDATE product set stock=stock-#{buyNum} where id=#{id} and status=1 and stock>=#{buyNum}")
    int deductStock(@Param("id") Long id,@Param("buyNum") Integer buyNum);

    @Update("UPDATE product SET stock = stock + #{buyNum} WHERE id = #{id}")
    int restoreStock(@Param("id") Long id,@Param("buyNum") Integer buyNum);

    @Select("select id,name,price,stock,status,create_time,update_time,category_id,image_url from product WHERE name LIKE CONCAT('%', #{keyword}, '%')AND (#{categoryId} IS NULL OR category_id = #{categoryId}) order by id desc LIMIT #{pageSize} OFFSET #{offset}")
    List<Product> findPage(@Param("offset") long offset, @Param("pageSize") int pageSize,@Param("keyword") String keyword,@Param("categoryId") Long categoryId);

    @Select("SELECT COUNT(*) FROM product WHERE name LIKE CONCAT('%', #{keyword}, '%') AND (#{categoryId} IS NULL OR category_id = #{categoryId})")
    long count(@Param("keyword") String keyword,@Param("categoryId") Long categoryId);

    @Update("""
        UPDATE product
        SET name = #{name},
            price = #{price},
            category_id=#{categoryId}
        WHERE id = #{id}
        """)
    int updateInfo(
            @Param("id") Long id,
            @Param("name") String name,
            @Param("price") BigDecimal price,
            @Param("categoryId") Long categoryId
    );
}

