package com.homso.dto;

import com.homso.enums.RoleType;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class UserResponse {

    private Long userId;
    private String name;
    private String email;
    private String mobileNumber;
    private RoleType role;
}