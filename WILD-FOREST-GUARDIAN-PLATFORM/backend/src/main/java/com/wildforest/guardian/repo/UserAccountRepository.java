package com.wildforest.guardian.repo;

import com.wildforest.guardian.domain.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {
    Optional<UserAccount> findByUsername(String username);
    boolean existsByUsername(String username);
    List<UserAccount> findAllByOrderByUsernameAsc();
    long countByRoleAndActiveTrue(com.wildforest.guardian.domain.Enums.Role role);
}
