package com.v2nhung.spotify.users.service.impl;

import com.v2nhung.common.dto.UploadItemResult;
import com.v2nhung.common.util.MediaStorageService;
import com.v2nhung.security.repository.KeycloakUserRepository;
import com.v2nhung.spotify.users.data.entity.PermissionEntity;
import com.v2nhung.spotify.users.dto.request.RegisterRequestDto;
import com.v2nhung.spotify.users.dto.request.UserRequestDto;
import com.v2nhung.spotify.users.dto.response.PresignedUrlResponseDto;
import com.v2nhung.spotify.users.dto.response.UserResponseDto;
import com.v2nhung.spotify.users.data.entity.RoleEntity;
import com.v2nhung.spotify.users.data.entity.UserEntity;
import com.v2nhung.spotify.users.data.repository.RoleRepository;
import com.v2nhung.spotify.users.data.repository.UserRepository;
import com.v2nhung.spotify.users.service.UserService;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.admin.client.CreatedResponseUtil;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

    private static final String DEFAULT_ROLE = "ROLE_USER";
    private static final Duration AVATAR_URL_TTL = Duration.ofHours(1);

    private final Keycloak keycloak;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final MediaStorageService mediaStorageService;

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

    @Override
    @Transactional(readOnly = true)
    public UserResponseDto getCurrentUser(String keycloakId) {
        UserEntity user = userRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "User not found with keycloakId: " + keycloakId));

        return mapToDto(user);
    }

    @Override
    @Transactional
    public UserResponseDto updateAvatar(String keycloakId, String objectKey) {
        UserEntity user = userRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "User not found with keycloakId: " + keycloakId));

        String oldObjectKey = user.getAvatarUrl();
        if (oldObjectKey != null && !oldObjectKey.isBlank() && !oldObjectKey.equals(objectKey)) {
            try {
                mediaStorageService.deleteObject(oldObjectKey);
            } catch (Exception e) {
                log.error("Failed to delete old avatar {} for user {}: {}",
                        oldObjectKey, keycloakId, e.getMessage(), e);
            }
        }

        user.setAvatarUrl(objectKey);
        return mapToDto(userRepository.save(user));
    }

    @Override
    @Transactional(readOnly = true)
    public PresignedUrlResponseDto getAvatarPresignedUrl(String keycloakId) {
        UserEntity user = userRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "User not found with keycloakId: " + keycloakId));

        String objectKey = user.getAvatarUrl();
        if (objectKey == null || objectKey.isBlank()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User has no avatar");
        }

        try {
            String url = mediaStorageService.generatePresignedUrl(objectKey, AVATAR_URL_TTL);
            return PresignedUrlResponseDto.builder()
                    .objectKey(objectKey)
                    .url(url)
                    .expiresInSeconds(AVATAR_URL_TTL.toSeconds())
                    .build();
        } catch (Exception e) {
            log.error("Failed to generate presigned URL for avatar {}: {}", objectKey, e.getMessage(), e);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Failed to generate avatar URL");
        }
    }

    @Override
    public UploadItemResult uploadFile(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File must not be empty");
        }

        UploadItemResult result = mediaStorageService.uploadFile(file, folder);
        if (!result.success()) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, result.error());
        }
        return result;
    }

    private String resolveAvatarUrl(String objectKey) {
        if (objectKey == null || objectKey.isBlank()) {
            return null;
        }
        try {
            return mediaStorageService.generatePresignedUrl(objectKey, AVATAR_URL_TTL);
        } catch (Exception e) {
            log.error("Failed to generate presigned URL for avatar {}: {}", objectKey, e.getMessage(), e);
            return null;
        }
    }

    private UserResponseDto mapToDto(UserEntity user) {
        return UserResponseDto.builder()
                .id(user.getId())
                .keycloakId(user.getKeycloakId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .avatarUrl(resolveAvatarUrl(user.getAvatarUrl()))
                .roles(user.getRoles().stream().map(RoleEntity::getName).collect(Collectors.toList()))
                .build();
    }
}
