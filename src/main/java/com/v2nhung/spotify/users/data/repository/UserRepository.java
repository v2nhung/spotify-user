package com.v2nhung.spotify.users.data.repository;

import com.v2nhung.spotify.users.data.entity.PermissionEntity;
import com.v2nhung.spotify.users.data.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<UserEntity, Long> {
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);

    Optional<UserEntity> findByKeycloakId(String keycloakId);

    @Query(value = "SELECT DISTINCT p.name " +
            "FROM users.users u " +
            "JOIN users.user_roles ur ON u.id = ur.user_id " +
            "JOIN users.role_permissions rp ON ur.role_id = rp.role_id " +
            "JOIN users.permissions p ON rp.permission_id = p.id " +
            "WHERE u.keycloak_id = :keycloakId", nativeQuery = true)
    List<String> findAllPermissionByKeycloakId(String keycloakId);
}
