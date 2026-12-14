package com.example.minimall.dto;
import com.example.minimall.entity.*;
import java.util.List;
public record AdminOrderDetailResponse(Order order,List<Payment> payments,List<RefundRequest> refunds) {}
