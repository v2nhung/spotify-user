package com.v2nhung.spotify.users.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UpdateAvatarRequestDto {
    @NotBlank(message = "objectKey must not be blank")
    private String objectKey;
}
