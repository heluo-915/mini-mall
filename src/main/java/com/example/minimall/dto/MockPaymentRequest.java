package com.example.minimall.dto;

import jakarta.validation.constraints.NotNull;

public class MockPaymentRequest {
    public enum Outcome { SUCCESS, FAILURE }

    @NotNull(message = "请选择模拟支付结果")
    private Outcome outcome = Outcome.SUCCESS;

    // 读取模拟支付请求中的模拟支付或退款的预设结果
    public Outcome getOutcome() { return outcome; }
    // 设置模拟支付请求中的模拟支付或退款的预设结果
    public void setOutcome(Outcome value) { outcome = value; }
}
