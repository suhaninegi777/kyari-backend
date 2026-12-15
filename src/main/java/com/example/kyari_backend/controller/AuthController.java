package com.example.kyari_backend.controller;

import com.example.kyari_backend.dto.AppDtos;
import com.example.kyari_backend.entity.User;
import com.example.kyari_backend.enums.Role;
import com.example.kyari_backend.repository.UserRepository;
import com.example.kyari_backend.security.JwtService;
import jakarta.validation.Valid;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserRepository userRepo;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;

    public AuthController(UserRepository userRepo, PasswordEncoder encoder, JwtService jwtService) {
        this.userRepo = userRepo;
        this.encoder = encoder;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    public AppDtos.AuthResponse register(@Valid @RequestBody AppDtos.RegisterRequest req) {
        if (userRepo.existsByEmail(req.email())) throw new IllegalArgumentException("Email already registered");
        User u = new User();
        u.setFullName(req.fullName());
        u.setEmail(req.email());
        u.setMobileNumber(req.mobileNumber());
        u.setPasswordHash(encoder.encode(req.password()));
        u.setAddress(req.address());
        u.setRole(Role.CUSTOMER);
        User saved = userRepo.save(u);
        return new AppDtos.AuthResponse(jwtService.generateToken(saved), saved.getRole().name(), saved.getFullName(), saved.getId(), saved.getMobileNumber(), saved.getAddress());
    }

    @PostMapping("/login")
    public AppDtos.AuthResponse login(@Valid @RequestBody AppDtos.LoginRequest req) {
        User u = userRepo.findByEmail(req.email()).orElseThrow(() -> new IllegalArgumentException("Invalid credentials"));
        if (!encoder.matches(req.password(), u.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid credentials");
        }
        return new AppDtos.AuthResponse(jwtService.generateToken(u), u.getRole().name(), u.getFullName(), u.getId(), u.getMobileNumber(), u.getAddress());
    }
}
