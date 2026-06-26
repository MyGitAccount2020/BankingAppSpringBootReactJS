package com.example.BankingApp.service;

import com.example.BankingApp.model.dto.request.LoginRequest;
import com.example.BankingApp.model.dto.request.RegisterRequest;
import com.example.BankingApp.model.dto.response.AuthResponse;

public interface AuthService {
    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    AuthResponse refreshToken(String refreshToken);

    void logout(String token);

    boolean validateToken(String token);
}