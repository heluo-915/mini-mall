package com.example.minimall.dto;

import com.example.minimall.entity.Product;

import java.util.List;

public class ProductPageResponse {
    private List<Product> records; // 当前页商品
    private long total;           // 商品总条数
    private int pageNum;          // 当前页码
    private int pageSize;         // 每页条数

    public List<Product> getRecords() {
        return records;
    }

    public void setRecords(List<Product> records) {
        this.records = records;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public int getPageNum() {
        return pageNum;
    }

    public void setPageNum(int pageNum) {
        this.pageNum = pageNum;
    }

    public int getPageSize() {
        return pageSize;
    }

    public void setPageSize(int pageSize) {
        this.pageSize = pageSize;
    }
}
