package com.homso.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.homso.dto.ApiResponse;
import com.homso.dto.UserResponse;
import com.homso.entity.User;
import com.homso.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>>
            getMyProfile(Authentication authentication) {

        User user = userRepository
                .findByEmail(authentication.getName())
                .orElseThrow();

        UserResponse response = new UserResponse(
                user.getUserId(),
                user.getName(),
                user.getEmail(),
                user.getMobileNumber(),
                user.getRole()
        );

        return ResponseEntity.ok(
                new ApiResponse<>(
                    200,
                    "Profile fetched successfully",
                    response
                )
        );
    }
}