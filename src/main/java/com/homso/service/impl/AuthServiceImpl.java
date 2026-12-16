package com.homso.service.impl;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.homso.dto.LoginRequest;
import com.homso.dto.LoginResponse;
import com.homso.dto.RegisterRequest;
import com.homso.dto.UserResponse;
import com.homso.entity.User;
import com.homso.enums.RoleType;
import com.homso.repository.UserRepository;
import com.homso.security.JwtUtil;
import com.homso.service.AuthService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @Override
    @Transactional
    public UserResponse registerPatient(RegisterRequest request) {
        return register(request, RoleType.PATIENT);
    }

    @Override
    @Transactional
    public UserResponse registerRider(RegisterRequest request) {
        return register(request, RoleType.RIDER);
    }

    private UserResponse register(
            RegisterRequest request,
            RoleType role) {

        String email = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Email already registered"
            );
        }

        User user = User.builder()
                .name(request.getName())
                .email(email)
                .password(passwordEncoder.encode(
                    request.getPassword()
                ))
                .mobileNumber(request.getMobileNumber())
                .role(role)
                .active(true)
                .build();

        User savedUser = userRepository.save(user);

        return toResponse(savedUser);
    }

    @Override
    public LoginResponse login(LoginRequest request) {

        String email = request.getEmail().trim().toLowerCase();

        User user = userRepository
                .findByEmail(email)
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid email or password"
                    )
                );

        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPassword())) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid email or password"
            );
        }

        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Account is disabled"
            );
        }

        String token = jwtUtil.generateToken(user);

        return new LoginResponse(
                token,
                "Bearer",
                user.getUserId(),
                user.getName(),
                user.getRole()
        );
    }

    private UserResponse toResponse(User user) {

        return new UserResponse(
                user.getUserId(),
                user.getName(),
                user.getEmail(),
                user.getMobileNumber(),
                user.getRole()
        );
    }
}