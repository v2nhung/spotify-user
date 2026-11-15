package com.v2nhung.spotify.users.service.impl;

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
import org.keycloak.admin.client.resource.UserResource;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

    private final Keycloak keycloak;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    @Value("${keycloak.realm}")
    private String realm;

    @Override
    @Transactional
    public UserResponseDto createUser(UserRequestDto request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new RuntimeException("Username already exists: " + request.getUsername());
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already exists: " + request.getEmail());
        }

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

            UsersResource usersResource = keycloak.realm(realm).users();
            Response response = usersResource.create(kcUser);

            if (response.getStatus() != 201) {
                if (response.getStatus() == 409) {
                    throw new RuntimeException("User already exists in Keycloak");
                }
                throw new RuntimeException("Failed to create user in Keycloak, status code: " + response.getStatus());
            }

            String keycloakId = CreatedResponseUtil.getCreatedId(response);

            Set<RoleEntity> assignedRoles = new HashSet<>();
            if (CollectionUtils.isEmpty(request.getRoles())) {
                RoleEntity defaultRole = roleRepository.findByName("ROLE_USER")
                        .orElseThrow(() -> new RuntimeException("Default role ROLE_USER not found in DB"));
                assignedRoles.add(defaultRole);
            } else {
                assignedRoles = roleRepository.findAllByNameIn(request.getRoles());
            }

            // Sync roles to Keycloak
            syncRolesToKeycloak(keycloakId, assignedRoles.stream().map(RoleEntity::getName).collect(Collectors.toSet()));

            UserEntity user = UserEntity.builder()
                    .keycloakId(keycloakId)
                    .username(request.getUsername())
                    .email(request.getEmail())
                    .fullName(request.getFullName())
                    .roles(assignedRoles)
                    .build();

            UserEntity savedUser = userRepository.save(user);

            return mapToDto(savedUser);
        } catch (Exception e) {
            log.error("Has error while saving user in Keycloak, error message: {}", e.getMessage(), e);
            throw e;
        }
    }

    @Override
    @Transactional
    public UserResponseDto updateUserRoles(UserRequestDto userDto) {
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

        // Sync roles to Keycloak
        syncRolesToKeycloak(user.getKeycloakId(), userDto.getRoles());

        user.setRoles(roles);
        UserEntity updatedUser = userRepository.save(user);

        return mapToDto(updatedUser);
    }

    private void syncRolesToKeycloak(String keycloakId, Set<String> roleNames) {
        UserResource userResource = keycloak.realm(realm).users().get(keycloakId);

        // Get all available roles in realm to find the correct RoleRepresentations
        List<RoleRepresentation> realmRoles = keycloak.realm(realm).roles().list();

        List<RoleRepresentation> rolesToAdd = realmRoles.stream()
                .filter(role -> roleNames.contains(role.getName()))
                .collect(Collectors.toList());

        if (!rolesToAdd.isEmpty()) {
            // Remove existing roles first if you want to perform a full sync,
            // or just add new ones. Usually for "updateUserRoles" we replace.
            List<RoleRepresentation> currentRoles = userResource.roles().realmLevel().listAll();
            if (!currentRoles.isEmpty()) {
                userResource.roles().realmLevel().remove(currentRoles);
            }
            userResource.roles().realmLevel().add(rolesToAdd);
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
