package com.v2nhung.spotify.users.service;

import com.v2nhung.spotify.users.dto.request.UserRequestDto;
import com.v2nhung.spotify.users.dto.response.UserResponseDto;

public interface UserService {

    UserResponseDto createUser(UserRequestDto user);

    UserResponseDto updateUserRoles(UserRequestDto user);
}
