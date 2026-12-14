package com.example.minimall.controller;

import com.example.minimall.dto.UserLoginRequest;
import com.example.minimall.dto.UserLoginResponse;
import com.example.minimall.dto.UserRegisterRequest;
import com.example.minimall.entity.AppUser;
import com.example.minimall.exception.LoginFailedException;
import com.example.minimall.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UserService userService;

    // 通过构造方法初始化AuthController，并注入所需依赖
    public AuthController(UserService userService) {
        this.userService = userService;
    }

    // 校验注册参数并创建用户，成功返回201
    @PostMapping("/register")
    public ResponseEntity<Void> register(
            @Valid @RequestBody UserRegisterRequest request) {

        userService.register(request);
        // 返回201，无响应体
        return ResponseEntity.status(201).build();
    }
    // 校验账号密码，建立登录会话并返回用户信息
    @PostMapping("/login")
    public UserLoginResponse login(@Valid @RequestBody UserLoginRequest request,
                                   HttpServletRequest httpRequest) {

        AppUser user = userService.authenticate(request);

        HttpSession session = httpRequest.getSession();
        httpRequest.changeSessionId();
        session.setAttribute("LOGIN_USER_ID", user.getId());

        UserLoginResponse response = new UserLoginResponse();
        response.setId(user.getId());
        response.setUsername(user.getUsername());
        response.setRole(user.getRole());

        return response;
    }
    // 从当前会话读取登录用户并返回用户信息
    @GetMapping("/me")
    public UserLoginResponse currentUser(HttpServletRequest httpRequest) {
        HttpSession session = httpRequest.getSession(false);

        if (session == null) {
            throw new LoginFailedException("请先登录");
        }

        Long userId = (Long) session.getAttribute("LOGIN_USER_ID");

        if (userId == null) {
            throw new LoginFailedException("请先登录");
        }

        AppUser user = userService.findById(userId);

        UserLoginResponse response = new UserLoginResponse();
        response.setId(user.getId());
        response.setUsername(user.getUsername());
        response.setRole(user.getRole());

        return response;
    }
    // 注销当前会话，清除服务端登录状态
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest httpRequest) {
        HttpSession session = httpRequest.getSession(false);

        if (session != null) {
            session.invalidate();
        }

        return ResponseEntity.noContent().build();
    }
}
