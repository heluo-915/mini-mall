package com.example.minimall.service;

import com.example.minimall.entity.Category;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;

@Component
public class CategoryListCache {
    private static final Logger log = LoggerFactory.getLogger(CategoryListCache.class);
    private static final Duration TTL = Duration.ofSeconds(30);
    private static final TypeReference<List<Category>> CATEGORY_LIST = new TypeReference<>() {};

    private final StringRedisTemplate redis;
    private final JsonMapper json;
    private final boolean enabled;
    private final String key;

    // 读取本环境的缓存开关和键名前缀
    public CategoryListCache(StringRedisTemplate redis, JsonMapper json,
            @Value("${app.category-cache.enabled:false}") boolean enabled,
            @Value("${app.category-cache.namespace:mini-mall:local}") String namespace) {
        this.redis = redis;
        this.json = json;
        this.enabled = enabled;
        this.key = namespace + ":categories:v1";
    }

    // 缓存命中时返回列表，否则查询数据库并写入短期缓存
    public List<Category> get(Supplier<List<Category>> loadFromDatabase) {
        if (!enabled) {
            return loadFromDatabase.get();
        }
        try {
            String cached = redis.opsForValue().get(key);
            if (cached != null) {
                List<Category> categories = json.readValue(cached, CATEGORY_LIST);
                if (categories != null) {
                    return categories;
                }
            }
        } catch (DataAccessException | JacksonException ex) {
            log.warn("读取分类缓存失败，改查数据库：{}", ex.getClass().getSimpleName());
        }

        List<Category> categories = loadFromDatabase.get();
        try {
            redis.opsForValue().set(key, json.writeValueAsString(categories), TTL);
        } catch (DataAccessException | JacksonException ex) {
            log.warn("写入分类缓存失败：{}", ex.getClass().getSimpleName());
        }
        return categories;
    }

    // 新增分类成功后使旧列表失效
    public void evict() {
        if (!enabled) {
            return;
        }
        try {
            redis.delete(key);
        } catch (DataAccessException ex) {
            log.warn("删除分类缓存失败，将等待缓存过期：{}", ex.getClass().getSimpleName());
        }
    }
}
