package com.example.minimall.dto;

import jakarta.validation.constraints.NotNull;

public class MockPaymentRequest {
    public enum Outcome { SUCCESS, FAILURE }

    @NotNull(message = "请选择模拟支付结果")
    private Outcome outcome = Outcome.SUCCESS;

    public Outcome getOutcome() { return outcome; }
    public void setOutcome(Outcome value) { outcome = value; }
}
