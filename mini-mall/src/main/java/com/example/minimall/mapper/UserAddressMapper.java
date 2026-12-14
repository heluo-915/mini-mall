package com.example.minimall.mapper;

import com.example.minimall.entity.UserAddress;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface UserAddressMapper {
    String COLUMNS = "id, user_id, receiver_name, receiver_phone, province, city, district, "
            + "detail_address, is_default, create_time, update_time";

    // 查询指定用户的收货地址列表
    @Select("SELECT " + COLUMNS + " FROM user_address WHERE user_id = #{userId} ORDER BY is_default DESC, id DESC")
    List<UserAddress> findByUserId(@Param("userId") Long userId);

    // 按地址编号和用户编号查询本人收货地址
    @Select("SELECT " + COLUMNS + " FROM user_address WHERE id = #{id} AND user_id = #{userId}")
    UserAddress findOwned(@Param("id") Long id, @Param("userId") Long userId);

    // 统计用户现有地址数量，用于首条地址默认规则
    @Select("SELECT COUNT(*) FROM user_address WHERE user_id = #{userId}")
    long countByUserId(@Param("userId") Long userId);

    // 查询用户剩余地址中的首个编号，供替补默认地址
    @Select("SELECT id FROM user_address WHERE user_id = #{userId} ORDER BY id ASC LIMIT 1")
    Long findFirstId(@Param("userId") Long userId);

    // 插入收货地址并回填地址编号
    @Insert("""
        INSERT INTO user_address
            (user_id, receiver_name, receiver_phone, province, city, district, detail_address, is_default)
        VALUES
            (#{userId}, #{receiverName}, #{receiverPhone}, #{province}, #{city}, #{district}, #{detailAddress}, #{isDefault})
        """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(UserAddress address);

    // 更新指定用户拥有的收货地址
    @Update("""
        UPDATE user_address
        SET receiver_name = #{receiverName}, receiver_phone = #{receiverPhone},
            province = #{province}, city = #{city}, district = #{district},
            detail_address = #{detailAddress}, is_default = #{isDefault}
        WHERE id = #{id} AND user_id = #{userId}
        """)
    int update(UserAddress address);

    // 清除指定用户全部地址的默认标记
    @Update("UPDATE user_address SET is_default = 0 WHERE user_id = #{userId} AND is_default = 1")
    int clearDefault(@Param("userId") Long userId);

    // 按地址及用户编号设置默认地址标记
    @Update("UPDATE user_address SET is_default = 1 WHERE id = #{id} AND user_id = #{userId}")
    int setDefault(@Param("id") Long id, @Param("userId") Long userId);

    // 按地址及用户编号删除本人地址
    @Delete("DELETE FROM user_address WHERE id = #{id} AND user_id = #{userId}")
    int deleteOwned(@Param("id") Long id, @Param("userId") Long userId);
}
