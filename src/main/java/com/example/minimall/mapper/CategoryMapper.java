package com.example.minimall.mapper;

import com.example.minimall.entity.Category;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface CategoryMapper {
    // 按分类编号顺序查询全部分类
    @Select("select id ,name,create_time from category order by id")
    List<Category> findAll();

    // 按编号查询分类，供业务检查分类是否存在
    @Select("SELECT id,name,create_time from category where id=#{id}")
    Category findById(@Param("id") Long id);

    // 插入分类，并将数据库生成的主键回填到 category.id
    @Insert("INSERT INTO category (name) VALUES (#{name})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Category category);

    @Select("SELECT id FROM category WHERE id = #{id} FOR UPDATE")
    Long lockById(@Param("id") Long id);

    @Select("SELECT EXISTS (SELECT 1 FROM product WHERE category_id = #{id})")
    boolean hasProducts(@Param("id") Long id);

    @Delete("DELETE FROM category WHERE id = #{id}")
    int deleteById(@Param("id") Long id);
}
