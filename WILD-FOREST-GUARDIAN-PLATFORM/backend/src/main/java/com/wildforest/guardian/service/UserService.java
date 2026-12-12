package com.wildforest.guardian.service;

import com.wildforest.guardian.domain.UserAccount;
import com.wildforest.guardian.dto.ApiDtos.*;
import com.wildforest.guardian.exception.ApiException;
import com.wildforest.guardian.repo.UserAccountRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.wildforest.guardian.domain.Enums.Role;

@Service
public class UserService {
    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AccessPolicy accessPolicy;
    private final AuditService auditService;
    private final AuthService authService;

    public UserService(UserAccountRepository users, PasswordEncoder passwordEncoder, AccessPolicy accessPolicy,
                       AuditService auditService, AuthService authService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.accessPolicy = accessPolicy;
        this.auditService = auditService;
        this.authService = authService;
    }

    public List<UserResponse> list() {
        return users.findAllByOrderByUsernameAsc().stream().map(authService::userResponse).toList();
    }

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        if (users.existsByUsername(request.username())) {
            throw ApiException.conflict("Username already exists");
        }
        UserAccount user = UserAccount.builder()
                .username(request.username().trim())
                .passwordHash(passwordEncoder.encode(request.password()))
                .displayName(request.displayName())
                .email(request.email())
                .role(request.role())
                .active(true)
                .sensitiveLocationAccess(request.sensitiveLocationAccess())
                .build();
        users.save(user);
        auditService.record("USER", user.getId().toString(), "USER_CREATED",
                "Created user " + user.getUsername() + " with role " + user.getRole(), Map.of("role", user.getRole().name()));
        return authService.userResponse(user);
    }

    @Transactional
    public UserResponse update(UUID id, UpdateUserRequest request) {
        UserAccount user = users.findById(id).orElseThrow(() -> ApiException.notFound("User not found"));
        UserAccount actor = accessPolicy.requireUser();
        boolean demotingLastAdmin = user.getRole() == Role.ADMIN
                && ((request.role() != null && request.role() != Role.ADMIN)
                || Boolean.FALSE.equals(request.active()));
        if (demotingLastAdmin && users.countByRoleAndActiveTrue(Role.ADMIN) <= 1) {
            throw ApiException.conflict("Cannot demote or disable the last active administrator");
        }
        if (actor.getId().equals(user.getId()) && Boolean.FALSE.equals(request.active())) {
            throw ApiException.conflict("You cannot disable your own account");
        }
        StringBuilder changes = new StringBuilder();
        if (request.role() != null && request.role() != user.getRole()) {
            changes.append("role ").append(user.getRole()).append(" -> ").append(request.role()).append("; ");
            user.setRole(request.role());
        }
        if (request.active() != null && request.active() != user.isActive()) {
            changes.append("active ").append(user.isActive()).append(" -> ").append(request.active()).append("; ");
            user.setActive(request.active());
        }
        if (request.sensitiveLocationAccess() != null
                && request.sensitiveLocationAccess() != user.isSensitiveLocationAccess()) {
            changes.append("sensitiveLocationAccess ").append(user.isSensitiveLocationAccess())
                    .append(" -> ").append(request.sensitiveLocationAccess()).append("; ");
            user.setSensitiveLocationAccess(request.sensitiveLocationAccess());
        }
        users.save(user);
        if (!changes.isEmpty()) {
            auditService.record("USER", user.getId().toString(), "USER_UPDATED",
                    "Updated user " + user.getUsername() + ": " + changes, null);
        }
        return authService.userResponse(user);
    }
}
