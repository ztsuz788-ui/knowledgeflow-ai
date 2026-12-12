package com.example.knowledgeflowai.service.impl;

import com.example.knowledgeflowai.dto.LoginRequest;
import com.example.knowledgeflowai.dto.RegisterRequest;
import com.example.knowledgeflowai.entity.User;
import com.example.knowledgeflowai.mapper.UserMapper;
import com.example.knowledgeflowai.service.AuthService;
import com.example.knowledgeflowai.service.auth.JwtService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthServiceImpl(
            UserMapper userMapper,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    /**
     * 用户注册
     */
    @Override
    public Long register(RegisterRequest request) {

        if (userMapper.findByUsername(request.getUsername()) != null) {
            throw new IllegalArgumentException("用户名已存在");
        }

        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setNickname(request.getNickname());
        user.setStatus(1);

        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            throw new IllegalArgumentException("用户名已存在");
        }

        return user.getId();
    }

    /**
     * 用户登录
     */
    @Override
    public Map<String, Object> login(LoginRequest request) {

        // 1. 根据用户名查询用户
        User user = userMapper.findByUsername(request.getUsername());

        // 2. 校验用户是否存在、密码是否正确
        if (user == null ||
                !passwordEncoder.matches(
                        request.getPassword(),
                        user.getPassword()
                )) {
            throw new IllegalArgumentException("用户名或密码错误");
        }

        // 3. 检查账号状态
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new IllegalArgumentException("账号已被禁用");
        }

        // 4. 生成 JWT
        String token = jwtService.generateToken(
                user.getId(),
                user.getUsername()
        );

        // 5. 返回 Token 和用户基本信息
        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("id", user.getId());
        userInfo.put("username", user.getUsername());
        userInfo.put("nickname", user.getNickname());

        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("tokenType", "Bearer");
        result.put("expiresIn", jwtService.getExpirationMs());
        result.put("user", userInfo);

        return result;
    }
}