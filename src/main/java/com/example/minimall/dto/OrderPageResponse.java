package com.example.minimall.dto;

import com.example.minimall.entity.Order;

import java.util.List;

public class OrderPageResponse {
    private List<Order> records;
    private long total;
    private int pageNum;
    private int pageSize;

    // 读取订单分页响应中的分页记录列表
    public List<Order> getRecords() {
        return records;
    }

    // 设置订单分页响应中的分页记录列表
    public void setRecords(List<Order> records) {
        this.records = records;
    }

    // 读取订单分页响应中的符合条件的总记录数
    public long getTotal() {
        return total;
    }

    // 设置订单分页响应中的符合条件的总记录数
    public void setTotal(long total) {
        this.total = total;
    }

    // 读取订单分页响应中的当前页码
    public int getPageNum() {
        return pageNum;
    }

    // 设置订单分页响应中的当前页码
    public void setPageNum(int pageNum) {
        this.pageNum = pageNum;
    }

    // 读取订单分页响应中的每页记录数
    public int getPageSize() {
        return pageSize;
    }

    // 设置订单分页响应中的每页记录数
    public void setPageSize(int pageSize) {
        this.pageSize = pageSize;
    }
}