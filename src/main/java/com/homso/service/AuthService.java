package com.homso.service;

import com.homso.dto.LoginRequest;
import com.homso.dto.LoginResponse;
import com.homso.dto.RegisterRequest;
import com.homso.dto.UserResponse;

public interface AuthService {

    UserResponse registerPatient(RegisterRequest request);

    UserResponse registerRider(RegisterRequest request);

    LoginResponse login(LoginRequest request);
}