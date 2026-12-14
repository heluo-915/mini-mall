package com.example.minimall.dto;

import com.example.minimall.entity.Product;

import java.util.List;

public class ProductPageResponse {
    private List<Product> records; // 当前页商品
    private long total;           // 商品总条数
    private int pageNum;          // 当前页码
    private int pageSize;         // 每页条数

    // 读取商品分页响应中的分页记录列表
    public List<Product> getRecords() {
        return records;
    }

    // 设置商品分页响应中的分页记录列表
    public void setRecords(List<Product> records) {
        this.records = records;
    }

    // 读取商品分页响应中的符合条件的总记录数
    public long getTotal() {
        return total;
    }

    // 设置商品分页响应中的符合条件的总记录数
    public void setTotal(long total) {
        this.total = total;
    }

    // 读取商品分页响应中的当前页码
    public int getPageNum() {
        return pageNum;
    }

    // 设置商品分页响应中的当前页码
    public void setPageNum(int pageNum) {
        this.pageNum = pageNum;
    }

    // 读取商品分页响应中的每页记录数
    public int getPageSize() {
        return pageSize;
    }

    // 设置商品分页响应中的每页记录数
    public void setPageSize(int pageSize) {
        this.pageSize = pageSize;
    }
}
