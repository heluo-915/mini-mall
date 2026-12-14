package com.example.minimall.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
public class RefundCreateRequest {
    @NotBlank(message="请填写退款原因") @Size(max=500,message="退款原因不能超过500字")
    private String reason;
    // 读取退款申请请求中的退款申请原因
    public String getReason() { return reason; }
    // 设置退款申请请求中的退款申请原因
    public void setReason(String value) { reason=value; }
}
