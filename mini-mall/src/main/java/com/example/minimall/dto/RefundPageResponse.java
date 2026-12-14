package com.example.minimall.dto;
import com.example.minimall.entity.RefundRequest;
import java.util.List;
public record RefundPageResponse(List<RefundRequest> records,long total,int pageNum,int pageSize) {}
