package com.example.minimall.service;

import com.example.minimall.dto.UserLoginRequest;
import com.example.minimall.dto.UserRegisterRequest;
import com.example.minimall.entity.AppUser;
import com.example.minimall.exception.ForbiddenException;
import com.example.minimall.exception.LoginFailedException;
import com.example.minimall.exception.UsernameAlreadyExistsException;
import com.example.minimall.mapper.AppUserMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final AppUserMapper appUserMapper;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            AppUserMapper appUserMapper,
            PasswordEncoder passwordEncoder) {
        this.appUserMapper = appUserMapper;
        this.passwordEncoder = passwordEncoder;
    }
    public void register(UserRegisterRequest request) {
        AppUser user = new AppUser();

        user.setUsername(request.getUsername());

        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRole("USER");

        try {
            appUserMapper.insert(user);
        } catch (DuplicateKeyException ex) {
            throw new UsernameAlreadyExistsException("用户名已存在");
        }
    }
    public AppUser authenticate(UserLoginRequest request) {
        AppUser user =appUserMapper.findByUsername(request.getUsername());

        if(user==null){
            throw new LoginFailedException("用户名或密码错误");
        } else if (!passwordEncoder.matches(request.getPassword(),user.getPasswordHash())) {
            throw new LoginFailedException("用户名或密码错误");
        }

        return user;
    }
    public void requireAdmin(Long userId) {
        AppUser user = appUserMapper.findById(userId);

        if (user == null) {
            throw new LoginFailedException("登录用户不存在，请重新登录");
        }

        if (!"ADMIN".equals(user.getRole())) {
            throw new ForbiddenException("需要管理员权限");
        }
    }
    public AppUser findById(Long id) {
        AppUser user= appUserMapper.findById(id);
        // 不存在时抛出 LoginFailedException("登录用户不存在，请重新登录")
        if(user==null){
            throw new LoginFailedException("登录用户不存在，请重新登录");
        }
        // 存在则返回
        return user;
    }
}
