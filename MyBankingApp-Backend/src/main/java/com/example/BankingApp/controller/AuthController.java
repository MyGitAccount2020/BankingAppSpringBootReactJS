package com.example.BankingApp.controller;

import com.example.BankingApp.model.dto.request.LoginRequest;
import com.example.BankingApp.model.dto.request.RegisterRequest;
import com.example.BankingApp.model.dto.response.ApiResponse;
import com.example.BankingApp.model.dto.response.AuthResponse;
import com.example.BankingApp.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(
            @Valid @RequestBody RegisterRequest request,
            @RequestHeader(value = "X-Request-Path", required = false) String path
    ) {
        log.info("Registration request for email: {}", request.getEmail());
        AuthResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.<AuthResponse>builder()
                        .success(true)
                        .message("User registered successfully")
                        .data(response)
                        .timestamp(LocalDateTime.now())
                        .path(path != null ? path : "/api/auth/register")
                        .build()
                );
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request,
            @RequestHeader(value = "X-Request-Path", required = false) String path
    ) {
        log.info("Login request for email: {}", request.getEmail());
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(
                ApiResponse.<AuthResponse>builder()
                        .success(true)
                        .message("Login successful")
                        .data(response)
                        .timestamp(LocalDateTime.now())
                        .path(path != null ? path : "/api/auth/login")
                        .build()
        );
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refreshToken(
            @RequestHeader("Authorization") String refreshToken,
            @RequestHeader(value = "X-Request-Path", required = false) String path
    ) {
        if (refreshToken != null && refreshToken.startsWith("Bearer ")) {
            refreshToken = refreshToken.substring(7);
        }
        log.info("Token refresh request");
        AuthResponse response = authService.refreshToken(refreshToken);
        return ResponseEntity.ok(
                ApiResponse.<AuthResponse>builder()
                        .success(true)
                        .message("Token refreshed successfully")
                        .data(response)
                        .timestamp(LocalDateTime.now())
                        .path(path != null ? path : "/api/auth/refresh")
                        .build()
        );
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @RequestHeader(value = "Authorization", required = false) String token,
            @RequestHeader(value = "X-Request-Path", required = false) String path
    ) {
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        log.info("Logout request");
        authService.logout(token);
        return ResponseEntity.ok(
                ApiResponse.<Void>builder()
                        .success(true)
                        .message("Logout successful")
                        .timestamp(LocalDateTime.now())
                        .path(path != null ? path : "/api/auth/logout")
                        .build()
        );
    }

    @GetMapping("/validate")
    public ResponseEntity<ApiResponse<Boolean>> validateToken(
            @RequestHeader("Authorization") String token,
            @RequestHeader(value = "X-Request-Path", required = false) String path
    ) {
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        boolean isValid = authService.validateToken(token);
        return ResponseEntity.ok(
                ApiResponse.<Boolean>builder()
                        .success(true)
                        .message(isValid ? "Token is valid" : "Token is invalid")
                        .data(isValid)
                        .timestamp(LocalDateTime.now())
                        .path(path != null ? path : "/api/auth/validate")
                        .build()
        );
    }
}