package com.example.minimall.service;

import com.example.minimall.dto.CategoryCreateRequest;
import com.example.minimall.entity.Category;
import com.example.minimall.exception.CategoryAlreadyExistsException;
import com.example.minimall.mapper.CategoryMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CategoryService {
    private final CategoryMapper categoryMapper;
    public CategoryService(CategoryMapper categoryMapper){
        this.categoryMapper=categoryMapper;
    }
    public List<Category> findAll(){
        return categoryMapper.findAll();
    }
    public Category findById(Long id){
        Category category=categoryMapper.findById(id);
        if(category==null){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"分类不存在");
        }
        return category;
    }
    public int insert(CategoryCreateRequest request){
        try{
        return categoryMapper.insert(request.getName());
        }catch(DuplicateKeyException ex) {
            throw new CategoryAlreadyExistsException("分类名称已存在");
        }
    }

}
