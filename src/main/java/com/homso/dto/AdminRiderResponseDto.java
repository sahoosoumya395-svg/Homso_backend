package com.homso.dto;

import com.homso.enums.RiderStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminRiderResponseDto {

    private Long riderId;

    private Long userId;

    private String riderName;

    private String email;

    private String mobileNumber;

    private Long areaId;

    private String vehicleNumber;

    private String vehicleType;

    private String drivingLicenseNumber;

    private RiderStatus status;

    private Boolean active;

    private Boolean userActive;

    private Double currentLatitude;

    private Double currentLongitude;

    private LocalDateTime lastLocationUpdatedAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}