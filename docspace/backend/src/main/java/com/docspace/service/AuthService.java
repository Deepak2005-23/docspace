package com.docspace.service;

import com.docspace.config.JwtService;
import com.docspace.dto.AuthResponse;
import com.docspace.dto.LoginRequest;
import com.docspace.dto.RegisterRequest;
import com.docspace.dto.UserResponse;
import com.docspace.entity.User;
import com.docspace.exception.ApiException;
import com.docspace.exception.ConflictException;
import com.docspace.exception.NotFoundException;
import com.docspace.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public AuthResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        User user = userRepository.save(new User(req.name().trim(), email, passwordEncoder.encode(req.password())));
        return new AuthResponse(jwtService.generateToken(user.getId(), user.getEmail()), UserResponse.from(user));
    }

    public AuthResponse login(LoginRequest req) {
        User user = userRepository.findByEmailIgnoreCase(req.email().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        if (!passwordEncoder.matches(req.password(), user.getPassword())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        return new AuthResponse(jwtService.generateToken(user.getId(), user.getEmail()), UserResponse.from(user));
    }

    public UserResponse me(Long userId) {
        return userRepository.findById(userId)
                .map(UserResponse::from)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }
}
