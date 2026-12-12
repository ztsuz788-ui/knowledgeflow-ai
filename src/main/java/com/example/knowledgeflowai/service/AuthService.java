package com.example.knowledgeflowai.service;

import com.example.knowledgeflowai.dto.LoginRequest;
import com.example.knowledgeflowai.dto.RegisterRequest;

import java.util.Map;

public interface AuthService {

    Long register(RegisterRequest request);

    Map<String, Object> login(LoginRequest request);
}