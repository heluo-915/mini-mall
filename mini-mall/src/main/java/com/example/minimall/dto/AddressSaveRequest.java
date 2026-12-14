package com.example.minimall.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class AddressSaveRequest {
    @NotBlank(message = "收货人不能为空")
    @Size(max = 50, message = "收货人不能超过50个字符")
    private String receiverName;

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[0-9]{10}$", message = "手机号须为1开头的11位数字")
    private String receiverPhone;

    @NotBlank(message = "省份不能为空")
    @Size(max = 50, message = "省份不能超过50个字符")
    private String province;

    @NotBlank(message = "城市不能为空")
    @Size(max = 50, message = "城市不能超过50个字符")
    private String city;

    @NotBlank(message = "区县不能为空")
    @Size(max = 50, message = "区县不能超过50个字符")
    private String district;

    @NotBlank(message = "详细地址不能为空")
    @Size(max = 200, message = "详细地址不能超过200个字符")
    private String detailAddress;

    @NotNull(message = "请选择是否设为默认地址")
    private Boolean isDefault = false;

    // 读取地址保存请求中的收货人姓名
    public String getReceiverName() { return receiverName; }
    // 设置地址保存请求中的收货人姓名
    public void setReceiverName(String receiverName) { this.receiverName = receiverName; }

    // 读取地址保存请求中的收货人手机号
    public String getReceiverPhone() { return receiverPhone; }
    // 设置地址保存请求中的收货人手机号
    public void setReceiverPhone(String receiverPhone) { this.receiverPhone = receiverPhone; }

    // 读取地址保存请求中的省份
    public String getProvince() { return province; }
    // 设置地址保存请求中的省份
    public void setProvince(String province) { this.province = province; }

    // 读取地址保存请求中的城市
    public String getCity() { return city; }
    // 设置地址保存请求中的城市
    public void setCity(String city) { this.city = city; }

    // 读取地址保存请求中的区县
    public String getDistrict() { return district; }
    // 设置地址保存请求中的区县
    public void setDistrict(String district) { this.district = district; }

    // 读取地址保存请求中的详细地址
    public String getDetailAddress() { return detailAddress; }
    // 设置地址保存请求中的详细地址
    public void setDetailAddress(String detailAddress) { this.detailAddress = detailAddress; }

    // 读取地址保存请求中的是否为默认地址
    public Boolean getIsDefault() { return isDefault; }
    // 设置地址保存请求中的是否为默认地址
    public void setIsDefault(Boolean isDefault) { this.isDefault = isDefault; }
}
