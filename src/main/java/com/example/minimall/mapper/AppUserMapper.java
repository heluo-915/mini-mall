package com.example.minimall.mapper;

import com.example.minimall.entity.AppUser;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AppUserMapper {

    // 根据用户名查询用户
    // 按用户名查询用户，用于注册查重和登录认证
    @Select("select id,username,password_hash,role,create_time from app_user where username=#{username}")
    AppUser findByUsername(@Param("username") String username);

    // 插入用户
    // 插入用户记录并回填生成的用户编号
    @Insert("""
    INSERT INTO app_user (username, password_hash, role)
    VALUES (#{username}, #{passwordHash}, #{role})
    """)
    int insert(AppUser user);

    // 按编号查询用户记录
    @Select("select id,username,password_hash,role,create_time from app_user where id = #{id}")
    AppUser findById(@Param("id") Long id);

    // 按编号查询并锁定用户记录，协调同一用户的并发操作
    @Select("SELECT id FROM app_user WHERE id = #{id} FOR UPDATE")
    Long lockById(@Param("id") Long id);
}