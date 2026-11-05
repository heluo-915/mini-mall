package com.example.minimall.mapper;

import com.example.minimall.entity.Category;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CategoryMapper {
    @Select("select id ,name,create_time from category order by id")
    List<Category> findAll();

    @Select("SELECT id,name,create_time from category where id=#{id}")
    Category findById(@Param("id") Long id);

    @Insert("INSERT INTO category (name) values (#{name})")
    int insert(@Param("name") String name);
}
