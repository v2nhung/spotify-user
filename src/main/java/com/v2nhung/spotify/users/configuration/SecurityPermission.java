package com.v2nhung.spotify.users.configuration;

import com.v2nhung.security.repository.KeycloakUserRepository;
import com.v2nhung.spotify.users.data.entity.PermissionEntity;
import com.v2nhung.spotify.users.data.repository.UserRepository;
import jakarta.ws.rs.BadRequestException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
public class SecurityPermission implements KeycloakUserRepository {

    private final UserRepository userRepository;

    @Override
    public List<GrantedAuthority> loadUserByKeycloakId(String keycloakId) {
        try {
            if (keycloakId == null) {
                return List.of();
            }

            // find all permission by keycloak id
            List<String> permissions = userRepository.findAllPermissionByKeycloakId(keycloakId);
            if (CollectionUtils.isEmpty(permissions)) {
                return List.of();
            }

            return permissions.stream().map(SimpleGrantedAuthority::new)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("Error while loading permission by {}: {}", keycloakId, e.getMessage(), e);
            throw new BadRequestException("Has error when load user by keycloak id: " + e.getMessage(), e);
        }
    }
}
