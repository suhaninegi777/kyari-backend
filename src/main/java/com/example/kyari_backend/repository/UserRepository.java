package com.example.kyari_backend.repository;

import com.example.kyari_backend.entity.User;
import com.example.kyari_backend.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    List<User> findByRoleAndActiveTrue(Role role);
    boolean existsByEmail(String email);
    boolean existsByMobileNumber(String mobileNumber);
}