package com.v2nhung.spotify.users.service.impl;

import com.v2nhung.spotify.users.dto.request.RegisterRequestDto;
import com.v2nhung.spotify.users.dto.request.UserRequestDto;
import com.v2nhung.spotify.users.dto.response.UserResponseDto;
import com.v2nhung.spotify.users.data.entity.RoleEntity;
import com.v2nhung.spotify.users.data.entity.UserEntity;
import com.v2nhung.spotify.users.data.repository.RoleRepository;
import com.v2nhung.spotify.users.data.repository.UserRepository;
import com.v2nhung.spotify.users.service.UserService;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.admin.client.CreatedResponseUtil;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

    private static final String DEFAULT_ROLE = "ROLE_USER";

    private final Keycloak keycloak;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    @Value("${keycloak.realm}")
    private String realm;

    @Override
    @Transactional
    public UserResponseDto register(RegisterRequestDto request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Username already exists: " + request.getUsername());
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Email already exists: " + request.getEmail());
        }

        RoleEntity defaultRole = roleRepository.findByName(DEFAULT_ROLE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Default role " + DEFAULT_ROLE + " not found in DB"));

        String keycloakId = null;
        try {
            UserRepresentation kcUser = new UserRepresentation();
            kcUser.setUsername(request.getUsername());
            kcUser.setEmail(request.getEmail());
            kcUser.setFirstName(request.getFullName());
            kcUser.setEnabled(true);
            kcUser.setEmailVerified(true);

            CredentialRepresentation credential = new CredentialRepresentation();
            credential.setType(CredentialRepresentation.PASSWORD);
            credential.setValue(request.getPassword());
            credential.setTemporary(false);
            kcUser.setCredentials(Collections.singletonList(credential));

            Response response = keycloak.realm(realm).users().create(kcUser);
            if (response.getStatus() != 201) {
                if (response.getStatus() == 409) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "User already exists in Keycloak");
                }
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "Failed to create user in Keycloak, status code: " + response.getStatus());
            }

            keycloakId = CreatedResponseUtil.getCreatedId(response);

            UserEntity user = UserEntity.builder()
                    .keycloakId(keycloakId)
                    .username(request.getUsername())
                    .email(request.getEmail())
                    .fullName(request.getFullName())
                    .roles(new HashSet<>(Collections.singleton(defaultRole)))
                    .build();

            return mapToDto(userRepository.saveAndFlush(user));
        } catch (Exception e) {
            if (keycloakId != null) {
                try {
                    keycloak.realm(realm).users().get(keycloakId).remove();
                } catch (Exception cleanupError) {
                    log.error("Failed to rollback Keycloak user {}: {}",
                            keycloakId, cleanupError.getMessage(), cleanupError);
                }
            }
            log.error("Error while registering user {}: {}", request.getUsername(), e.getMessage(), e);
            throw e;
        }
    }

    @Override
    @Transactional
    public UserResponseDto updateUserRoles(UserRequestDto userDto) {
        try {
            if (userDto.getId() == null) {
                throw new RuntimeException("User ID cannot be null for updating roles");
            }

            if (CollectionUtils.isEmpty(userDto.getRoles())) {
                throw new RuntimeException("Roles list cannot be null or empty");
            }

            UserEntity user = userRepository.findById(userDto.getId())
                    .orElseThrow(() -> new RuntimeException("User not found with id: " + userDto.getId()));

            Set<RoleEntity> roles = roleRepository.findAllByNameIn(userDto.getRoles());
            if (roles.isEmpty()) {
                throw new RuntimeException("No valid roles found for the provided role names");
            }

            user.setRoles(roles);
            UserEntity updatedUser = userRepository.save(user);

            return mapToDto(updatedUser);
        } catch (Exception e) {
            log.error("Error while updating user {}: {}", userDto.getUsername(), e.getMessage(), e);
            throw e;
        }
    }

    private UserResponseDto mapToDto(UserEntity user) {
        return UserResponseDto.builder()
                .id(user.getId())
                .keycloakId(user.getKeycloakId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .roles(user.getRoles().stream().map(RoleEntity::getName).collect(Collectors.toList()))
                .build();
    }
}
