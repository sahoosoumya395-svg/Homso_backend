package com.homso.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.homso.dto.ApiResponse;
import com.homso.dto.LoginRequest;
import com.homso.dto.LoginResponse;
import com.homso.dto.RegisterRequest;
import com.homso.dto.UserResponse;
import com.homso.service.AuthService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register/patient")
    public ResponseEntity<ApiResponse<UserResponse>>
            registerPatient(
                @Valid @RequestBody RegisterRequest request) {

        UserResponse response =
                authService.registerPatient(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>(
                    201,
                    "Patient registered successfully",
                    response
                ));
    }

    @PostMapping("/register/rider")
    public ResponseEntity<ApiResponse<UserResponse>>
            registerRider(
                @Valid @RequestBody RegisterRequest request) {

        UserResponse response =
                authService.registerRider(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>(
                    201,
                    "Rider registered successfully",
                    response
                ));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>>
            login(@Valid @RequestBody LoginRequest request) {

        LoginResponse response = authService.login(request);

        return ResponseEntity.ok(
                new ApiResponse<>(
                    200,
                    "Login successful",
                    response
                )
        );
    }
}