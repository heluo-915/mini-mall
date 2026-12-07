package com.example.minimall.mapper;

import com.example.minimall.entity.Product;
import org.apache.ibatis.annotations.*;
import org.apache.ibatis.annotations.Options;
import java.math.BigDecimal;
import java.util.List;

@Mapper
public interface ProductMapper {
    // 按编号查询并锁定商品，供下单及库存相关操作使用
    @Select("SELECT id,name,price,stock,status FROM product WHERE id=#{id} FOR UPDATE")
    Product findForOrder(@Param("id") Long id);
    // 按编号查询商品字段，包括分类和图片地址
    @Select("SELECT id, name, price, stock, status, create_time, update_time,category_id,image_url FROM product WHERE id = #{id}")
    Product findById(@Param("id") Long id);

    // 新增商品，将数据库生成的主键回填到 product.id，并返回受影响的行数
    @Insert("INSERT INTO product (name, price, stock,category_id)VALUES (#{name},#{price},#{stock},#{categoryId})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int addProduct(Product product);

    // 仅在旧图片地址仍匹配时更新主图，避免并发覆盖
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

    // 按商品编号更新上下架状态
    @Update("""
    UPDATE product
    SET status = #{status}
    WHERE id = #{id}
    """)
    int updateStatus(@Param("id") Long id,@Param("status") Integer status);

    // 仅在商品已上架且库存充足时扣减指定数量
    @Update("UPDATE product set stock=stock-#{buyNum} where id=#{id} and status=1 and stock>=#{buyNum}")
    int deductStock(@Param("id") Long id,@Param("buyNum") Integer buyNum);

    // 按商品编号增加返还的库存数量
    @Update("UPDATE product SET stock = stock + #{buyNum} WHERE id = #{id}")
    int restoreStock(@Param("id") Long id,@Param("buyNum") Integer buyNum);

    // 按关键词与可选分类筛选商品，倒序分页查询
    @Select("select id,name,price,stock,status,create_time,update_time,category_id,image_url from product WHERE name LIKE CONCAT('%', #{keyword}, '%')AND (#{categoryId} IS NULL OR category_id = #{categoryId}) order by id desc LIMIT #{pageSize} OFFSET #{offset}")
    List<Product> findPage(@Param("offset") long offset, @Param("pageSize") int pageSize,@Param("keyword") String keyword,@Param("categoryId") Long categoryId);

    // 按与商品分页相同的条件统计商品总数
    @Select("SELECT COUNT(*) FROM product WHERE name LIKE CONCAT('%', #{keyword}, '%') AND (#{categoryId} IS NULL OR category_id = #{categoryId})")
    long count(@Param("keyword") String keyword,@Param("categoryId") Long categoryId);

    // 按商品编号更新名称、价格和分类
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

