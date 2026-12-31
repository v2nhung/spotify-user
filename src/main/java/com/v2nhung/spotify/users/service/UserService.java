package com.v2nhung.spotify.users.service;

import com.v2nhung.common.dto.UploadItemResult;
import com.v2nhung.spotify.users.dto.request.RegisterRequestDto;
import com.v2nhung.spotify.users.dto.request.UserRequestDto;
import com.v2nhung.spotify.users.dto.response.PresignedUrlResponseDto;
import com.v2nhung.spotify.users.dto.response.UserResponseDto;
import org.springframework.web.multipart.MultipartFile;

public interface UserService {

    UserResponseDto updateUserRoles(UserRequestDto user);

    UserResponseDto register(RegisterRequestDto request);

    UserResponseDto getCurrentUser(String keycloakId);

    UserResponseDto updateAvatar(String keycloakId, String objectKey);

    PresignedUrlResponseDto getAvatarPresignedUrl(String keycloakId);

    UploadItemResult uploadFile(MultipartFile file, String folder);
}
