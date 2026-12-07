package com.example.minimall.dto;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
public class RefundReviewRequest {
    @NotNull(message="请选择同意或拒绝")
    private Boolean approved;
    @Size(max=500,message="审核说明不能超过500字")
    private String remark;
    @NotNull(message="请选择模拟退款结果")
    private MockPaymentRequest.Outcome outcome=MockPaymentRequest.Outcome.SUCCESS;
    // 读取退款审核请求中的是否同意退款申请
    public Boolean getApproved() { return approved; }
    // 设置退款审核请求中的是否同意退款申请
    public void setApproved(Boolean value) { approved=value; }
    // 读取退款审核请求中的本次审核说明
    public String getRemark() { return remark; }
    // 设置退款审核请求中的本次审核说明
    public void setRemark(String value) { remark=value; }
    // 读取退款审核请求中的模拟支付或退款的预设结果
    public MockPaymentRequest.Outcome getOutcome() { return outcome; }
    // 设置退款审核请求中的模拟支付或退款的预设结果
    public void setOutcome(MockPaymentRequest.Outcome value) { outcome=value; }
}
