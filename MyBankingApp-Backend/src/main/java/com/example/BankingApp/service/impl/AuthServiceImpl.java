package com.example.BankingApp.service.impl;

import com.example.BankingApp.exception.CustomException;
import com.example.BankingApp.model.dto.request.LoginRequest;
import com.example.BankingApp.model.dto.request.RegisterRequest;
import com.example.BankingApp.model.dto.response.AuthResponse;
import com.example.BankingApp.model.entity.Role;
import com.example.BankingApp.model.entity.User;
import com.example.BankingApp.model.enums.RoleType;
import com.example.BankingApp.model.enums.UserStatus;
import com.example.BankingApp.repository.RoleRepository;
import com.example.BankingApp.repository.UserRepository;
import com.example.BankingApp.service.AuthService;
import com.example.BankingApp.service.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        log.info("Registering new user with email: {}", request.getEmail());

        // Check if email exists
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new CustomException("Email already registered");
        }

        // Check if username exists
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new CustomException("Username already taken");
        }

        // Create new user
        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setPhoneNumber(request.getPhoneNumber());
        user.setStatus(UserStatus.ACTIVE);
        user.setIsActive(true);
        user.setFailedAttempts(0);
        user.setAccountLocked(false);

        // Assign default role (CUSTOMER)
        Role defaultRole = roleRepository.findByName(RoleType.ROLE_CUSTOMER)
                .orElseThrow(() -> {
                    log.error("Default role CUSTOMER not found in database");
                    return new CustomException("Default role not found. Please run the database initialization script.");
                });
        user.addRole(defaultRole);

        User savedUser = userRepository.save(user);
        log.info("User registered successfully with ID: {}", savedUser.getId());

        // Generate JWT token
        UserDetails userDetails = createUserDetails(savedUser);
        String accessToken = jwtService.generateToken(userDetails);
        String refreshToken = jwtService.generateRefreshToken(userDetails);

        return buildAuthResponse(savedUser, accessToken, refreshToken, "Registration successful");
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        log.info("Login attempt for email: {}", request.getEmail());

        // Authenticate user
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);

        // Get user details
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> {
                    log.error("User not found with email: {}", request.getEmail());
                    return new CustomException("User not found");
                });

        // Check if account is locked
        if (Boolean.TRUE.equals(user.getAccountLocked())) {
            log.warn("Account locked for user: {}", user.getEmail());
            throw new CustomException("Account is locked. Please contact support or try again after some time.");
        }

        // Check if user is active
        if (user.getStatus() != UserStatus.ACTIVE) {
            log.warn("Account not active for user: {}", user.getEmail());
            throw new CustomException("Account is not active. Status: " + user.getStatus());
        }

        // Update last login
        user.setLastLogin(LocalDateTime.now());
        user.setFailedAttempts(0);
        userRepository.save(user);

        // Generate tokens
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        String accessToken = jwtService.generateToken(userDetails);
        String refreshToken = jwtService.generateRefreshToken(userDetails);

        log.info("Login successful for user: {}", user.getEmail());
        return buildAuthResponse(user, accessToken, refreshToken, "Login successful");
    }

    @Override
    public AuthResponse refreshToken(String refreshToken) {
        log.info("Refreshing token");
        if (refreshToken != null && jwtService.isTokenValid(refreshToken, null)) {
            String username = jwtService.extractUsername(refreshToken);
            User user = userRepository.findByEmail(username)
                    .orElseThrow(() -> {
                        log.error("User not found for token refresh: {}", username);
                        return new CustomException("User not found");
                    });

            UserDetails userDetails = createUserDetails(user);
            String newAccessToken = jwtService.generateToken(userDetails);

            log.info("Token refreshed successfully for user: {}", user.getEmail());
            return buildAuthResponse(user, newAccessToken, refreshToken, "Token refreshed successfully");
        }
        throw new CustomException("Invalid or expired refresh token");
    }

    @Override
    public void logout(String token) {
        log.info("Logout request");
        // In a real application, you might want to blacklist the token
        // For now, just clear the security context
        SecurityContextHolder.clearContext();
        log.info("Logout successful");
    }

    @Override
    public boolean validateToken(String token) {
        if (token == null || token.isEmpty()) {
            return false;
        }
        try {
            return jwtService.isTokenValid(token, null);
        } catch (Exception e) {
            log.error("Error validating token: {}", e.getMessage());
            return false;
        }
    }

    private UserDetails createUserDetails(User user) {
        Set<GrantedAuthority> authorities = user.getRoles().stream()
                .map(role -> new org.springframework.security.core.authority.SimpleGrantedAuthority(role.getName().name()))
                .collect(Collectors.toSet());

        return new org.springframework.security.core.userdetails.User(
                user.getEmail(),
                user.getPassword(),
                authorities
        );
    }

    private AuthResponse buildAuthResponse(User user, String accessToken, String refreshToken, String message) {
        Set<String> roles = user.getRoles().stream()
                .map(role -> role.getName().name())
                .collect(Collectors.toSet());

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .userId(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .roles(roles)
                .authenticated(true)
                .message(message)
                .build();
    }
}