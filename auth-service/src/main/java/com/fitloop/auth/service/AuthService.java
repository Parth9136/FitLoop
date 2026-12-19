package com.fitloop.auth.service;

import com.fitloop.auth.config.JwtService;
import com.fitloop.auth.dto.AuthResponse;
import com.fitloop.auth.dto.LoginRequest;
import com.fitloop.auth.dto.RegisterRequest;
import com.fitloop.auth.model.AppUser;
import com.fitloop.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email().toLowerCase())) {
            throw new IllegalArgumentException("Email already registered");
        }

        AppUser user = new AppUser();
        user.setEmail(request.email().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName());
        user.setRolesCsv("CUSTOMER");
        AppUser saved = userRepository.save(user);

        return toResponse(saved);
    }

    public AuthResponse login(LoginRequest request) {
        AppUser user = userRepository.findByEmail(request.email().toLowerCase())
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid email or password");
        }

        return toResponse(user);
    }

    private AuthResponse toResponse(AppUser user) {
        List<String> roles = Arrays.stream(user.getRolesCsv().split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
        return new AuthResponse(
                jwtService.generateToken(user.getId(), user.getEmail(), roles),
                user.getId(),
                user.getEmail(),
                roles
        );
    }
}
