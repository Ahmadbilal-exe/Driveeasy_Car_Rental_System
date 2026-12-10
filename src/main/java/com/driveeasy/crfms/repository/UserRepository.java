package com.driveeasy.crfms.repository;

import com.driveeasy.crfms.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    List<User> findByRole(User.Role role);

    @Query("SELECT u FROM User u WHERE u.role = :role AND (u.active IS NULL OR u.active = true)")
    List<User> findActiveByRole(@Param("role") User.Role role);

    @Query("SELECT u FROM User u WHERE u.role IN :roles AND (u.active IS NULL OR u.active = true)")
    List<User> findActiveByRoles(@Param("roles") List<User.Role> roles);
}
