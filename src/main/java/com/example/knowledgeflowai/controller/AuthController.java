package com.example.knowledgeflowai.controller;

import com.example.knowledgeflowai.dto.LoginRequest;
import com.example.knowledgeflowai.dto.RegisterRequest;
import com.example.knowledgeflowai.entity.User;
import com.example.knowledgeflowai.mapper.UserMapper;
import com.example.knowledgeflowai.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final UserMapper userMapper;

    public AuthController(
            AuthService authService,
            UserMapper userMapper
    ) {
        this.authService = authService;
        this.userMapper = userMapper;
    }

    /**
     * 用户注册
     */
    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(
            @Valid @RequestBody RegisterRequest request
    ) {
        Long userId = authService.register(request);

        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("id", userId);
        userInfo.put("username", request.getUsername());
        userInfo.put("nickname", request.getNickname());

        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", "注册成功");
        result.put("data", userInfo);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(result);
    }

    /**
     * 用户登录
     */
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(
            @Valid @RequestBody LoginRequest request
    ) {
        Map<String, Object> loginData = authService.login(request);

        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", "登录成功");
        result.put("data", loginData);

        return ResponseEntity.ok(result);
    }

    /**
     * 获取当前登录用户
     */
    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> getCurrentUser(
            Authentication authentication
    ) {
        // 从 Spring Security 上下文中获取 JWT 解析出的用户 ID
        Long userId = (Long) authentication.getPrincipal();

        // 根据用户 ID 查询数据库
        User user = userMapper.findById(userId);

        if (user == null || user.getStatus() == null || user.getStatus() != 1) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        // 只返回安全的用户信息，不返回密码
        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("id", user.getId());
        userInfo.put("username", user.getUsername());
        userInfo.put("nickname", user.getNickname());

        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", "获取用户信息成功");
        result.put("data", userInfo);

        return ResponseEntity.ok(result);
    }
}