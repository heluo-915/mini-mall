package com.example.minimall.entity;

import java.time.LocalDateTime;

public class UserAddress {
    private Long id;
    private Long userId;
    private String receiverName;
    private String receiverPhone;
    private String province;
    private String city;
    private String district;
    private String detailAddress;
    private Boolean isDefault;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    // 读取收货地址中的记录编号
    public Long getId() {
        return id;
    }

    // 设置收货地址中的记录编号
    public void setId(Long id) {
        this.id = id;
    }

    // 读取收货地址中的用户编号
    public Long getUserId() {
        return userId;
    }

    // 设置收货地址中的用户编号
    public void setUserId(Long userId) {
        this.userId = userId;
    }

    // 读取收货地址中的收货人姓名
    public String getReceiverName() {
        return receiverName;
    }

    // 设置收货地址中的收货人姓名
    public void setReceiverName(String receiverName) {
        this.receiverName = receiverName;
    }

    // 读取收货地址中的收货人手机号
    public String getReceiverPhone() {
        return receiverPhone;
    }

    // 设置收货地址中的收货人手机号
    public void setReceiverPhone(String receiverPhone) {
        this.receiverPhone = receiverPhone;
    }

    // 读取收货地址中的省份
    public String getProvince() {
        return province;
    }

    // 设置收货地址中的省份
    public void setProvince(String province) {
        this.province = province;
    }

    // 读取收货地址中的城市
    public String getCity() {
        return city;
    }

    // 设置收货地址中的城市
    public void setCity(String city) {
        this.city = city;
    }

    // 读取收货地址中的区县
    public String getDistrict() {
        return district;
    }

    // 设置收货地址中的区县
    public void setDistrict(String district) {
        this.district = district;
    }

    // 读取收货地址中的详细地址
    public String getDetailAddress() {
        return detailAddress;
    }

    // 设置收货地址中的详细地址
    public void setDetailAddress(String detailAddress) {
        this.detailAddress = detailAddress;
    }

    // 读取收货地址中的是否为默认地址
    public Boolean getIsDefault() {
        return isDefault;
    }

    // 设置收货地址中的是否为默认地址
    public void setIsDefault(Boolean isDefault) {
        this.isDefault = isDefault;
    }

    // 读取收货地址中的创建时间
    public LocalDateTime getCreateTime() {
        return createTime;
    }

    // 设置收货地址中的创建时间
    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    // 读取收货地址中的更新时间
    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    // 设置收货地址中的更新时间
    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }
}
