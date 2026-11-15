package com.v2nhung.spotify.users.controller;

import com.v2nhung.spotify.users.dto.request.RegisterRequestDto;
import com.v2nhung.spotify.users.dto.response.UserResponseDto;
import com.v2nhung.spotify.users.service.UserService;
import com.v2nhung.spotify.users.util.Constants;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(Constants.AUTH)
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    @PostMapping("/register")
    public ResponseEntity<UserResponseDto> register(@Valid @RequestBody RegisterRequestDto request) {
        UserResponseDto registeredUser = userService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(registeredUser);
    }
}
