package com.v2nhung.spotify.users.controller;

import com.v2nhung.common.dto.UploadItemResult;
import com.v2nhung.security.GrantedPermissionConstants;
import com.v2nhung.security.SecurityConstants;
import com.v2nhung.spotify.users.dto.request.UpdateAvatarRequestDto;
import com.v2nhung.spotify.users.dto.request.UserRequestDto;
import com.v2nhung.spotify.users.dto.response.PresignedUrlResponseDto;
import com.v2nhung.spotify.users.dto.response.UserResponseDto;
import com.v2nhung.spotify.users.service.UserService;
import com.v2nhung.spotify.users.util.Constants;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.annotation.Secured;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping(Constants.USERS)
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ResponseEntity<UserResponseDto> getCurrentUser(Authentication authentication) {
        UserResponseDto currentUser = userService.getCurrentUser(authentication.getName());
        return ResponseEntity.ok(currentUser);
    }

    @PostMapping("/uploads")
    public ResponseEntity<UploadItemResult> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "folder", defaultValue = "avatars") String folder) {
        return ResponseEntity.ok(userService.uploadFile(file, folder));
    }

    @PutMapping("/avatar")
    public ResponseEntity<UserResponseDto> updateAvatar(
            Authentication authentication,
            @Valid @RequestBody UpdateAvatarRequestDto request) {
        UserResponseDto updatedUser = userService.updateAvatar(
                authentication.getName(), request.getObjectKey());
        return ResponseEntity.ok(updatedUser);
    }

    @GetMapping("/avatar/presign")
    public ResponseEntity<PresignedUrlResponseDto> getAvatarPresignedUrl(Authentication authentication) {
        PresignedUrlResponseDto response = userService.getAvatarPresignedUrl(authentication.getName());
        return ResponseEntity.ok(response);
    }

    @Secured(GrantedPermissionConstants.USER_MANAGE)
    @PutMapping("/update/roles")
    public ResponseEntity<UserResponseDto> updateUserRoles(@RequestBody UserRequestDto request) {
        UserResponseDto updatedUser = userService.updateUserRoles(request);
        return ResponseEntity.ok(updatedUser);
    }
}
