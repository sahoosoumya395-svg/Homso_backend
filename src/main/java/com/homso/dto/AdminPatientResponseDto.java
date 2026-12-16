package com.homso.dto;

import com.homso.enums.RoleType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminPatientResponseDto {

    private Long userId;

    private String name;

    private String email;

    private String mobileNumber;

    private RoleType role;

    private Boolean active;
}