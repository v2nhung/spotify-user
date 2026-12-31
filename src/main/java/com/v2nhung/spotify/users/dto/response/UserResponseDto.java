package com.v2nhung.spotify.users.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserResponseDto {
    private Long id;
    private String keycloakId;
    private String username;
    private String email;
    private String fullName;
    private String avatarUrl;
    private List<String> roles;
}
