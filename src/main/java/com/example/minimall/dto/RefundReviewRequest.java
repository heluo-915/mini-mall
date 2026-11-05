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
    public Boolean getApproved() { return approved; }
    public void setApproved(Boolean value) { approved=value; }
    public String getRemark() { return remark; }
    public void setRemark(String value) { remark=value; }
    public MockPaymentRequest.Outcome getOutcome() { return outcome; }
    public void setOutcome(MockPaymentRequest.Outcome value) { outcome=value; }
}
