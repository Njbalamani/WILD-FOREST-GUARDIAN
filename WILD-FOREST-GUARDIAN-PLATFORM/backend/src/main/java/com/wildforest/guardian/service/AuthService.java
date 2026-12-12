package com.wildforest.guardian.service;

import com.wildforest.guardian.domain.UserAccount;
import com.wildforest.guardian.dto.ApiDtos.*;
import com.wildforest.guardian.exception.ApiException;
import com.wildforest.guardian.repo.UserAccountRepository;
import com.wildforest.guardian.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

@Service
public class AuthService {
    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AccessPolicy accessPolicy;
    private final AuditService auditService;
    private final CacheService cacheService;

    public AuthService(UserAccountRepository users, PasswordEncoder passwordEncoder, JwtService jwtService,
                       AccessPolicy accessPolicy, AuditService auditService, CacheService cacheService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.accessPolicy = accessPolicy;
        this.auditService = auditService;
        this.cacheService = cacheService;
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        String rateKey = "login:fail:" + request.username().toLowerCase();
        long failures = cacheService.increment("login:probe:" + rateKey, Duration.ofMinutes(5));
        if (failures > 20) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Too many login attempts. Try again later.");
        }
        UserAccount user = users.findByUsername(request.username()).orElse(null);
        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            cacheService.increment(rateKey, Duration.ofMinutes(5));
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }
        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This account is disabled");
        }
        user.setLastLoginAt(Instant.now());
        users.save(user);
        cacheService.delete(rateKey);
        String token = jwtService.generate(user);
        auditService.recordSystem("USER", user.getId().toString(), "LOGIN",
                "User " + user.getUsername() + " signed in", null);
        return new LoginResponse(token, "Bearer", jwtService.getTtlSeconds(), userResponse(user));
    }

    public UserResponse profile() {
        UserAccount user = accessPolicy.requireUser();
        return userResponse(user);
    }

    public UserResponse userResponse(UserAccount user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getDisplayName(), user.getEmail(),
                user.getRole().name(), user.isActive(), user.isSensitiveLocationAccess(),
                accessPolicy.permissionsFor(user));
    }
}
