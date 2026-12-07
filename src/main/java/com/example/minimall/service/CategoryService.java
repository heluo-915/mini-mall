package com.example.minimall.service;

import com.example.minimall.dto.CategoryCreateRequest;
import com.example.minimall.entity.Category;
import com.example.minimall.exception.CategoryAlreadyExistsException;
import com.example.minimall.mapper.CategoryMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CategoryService {
    private final CategoryMapper categoryMapper;
    private final CategoryListCache categoryListCache;
    // 通过构造方法初始化CategoryService，并注入所需依赖
    public CategoryService(CategoryMapper categoryMapper, CategoryListCache categoryListCache) {
        this.categoryMapper = categoryMapper;
        this.categoryListCache = categoryListCache;
    }
    // 查询商品分类列表，缓存未命中时读数据库
    public List<Category> findAll(){
        return categoryListCache.get(categoryMapper::findAll);
    }
    // 查询指定分类，不存在时抛出分类不存在异常
    public Category findById(Long id){
        Category category=categoryMapper.findById(id);
        if(category==null){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"分类不存在");
        }
        return category;
    }
    // 商品写入与分类删除锁住同一行，防止写入已删除的分类。
    @Transactional(propagation = Propagation.MANDATORY)
    public void lockForProductWrite(Long id) {
        if (categoryMapper.lockById(id) == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "分类不存在");
        }
    }

    @Transactional
    public void delete(Long id) {
        if (categoryMapper.lockById(id) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "分类不存在");
        }
        if (categoryMapper.hasProducts(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "该分类下还有商品，请先将商品移到其他分类");
        }
        categoryMapper.deleteById(id);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                categoryListCache.evict();
            }
        });
    }

    // 去掉分类名称首尾空格，插入后回填主键并清除列表缓存；重名时抛出业务异常
    public Category insert(CategoryCreateRequest request){

        String name = request.getName().trim();
        Category category=new Category();
        category.setName(name);
        try{
            categoryMapper.insert(category);
            categoryListCache.evict();
            return category;
        }catch(DuplicateKeyException ex) {
            throw new CategoryAlreadyExistsException("分类名称已存在");
        }
    }

}
