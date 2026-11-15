package com.v2nhung.spotify.users.controller;

import com.v2nhung.spotify.users.dto.request.UserRequestDto;
import com.v2nhung.spotify.users.dto.response.UserResponseDto;
import com.v2nhung.spotify.users.service.UserService;
import com.v2nhung.spotify.users.util.Constants;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(Constants.USERS)
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping("/create")
    public ResponseEntity<UserResponseDto> createUser(@RequestBody UserRequestDto request) {
        UserResponseDto createdUser = userService.createUser(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdUser);
    }

    @PutMapping("/update/roles")
    public ResponseEntity<UserResponseDto> updateUserRoles(@RequestBody UserRequestDto request) {
        UserResponseDto updatedUser = userService.updateUserRoles(request);
        return ResponseEntity.ok(updatedUser);
    }
}
