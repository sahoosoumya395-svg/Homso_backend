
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
public class RiderResponseDto {

    private Long riderId;

    private Long userId;

    private String riderName;

    private String email;

    private String mobileNumber;

    private Long areaId;

    private String areaName;

    private String vehicleNumber;

    private String vehicleType;

    private String drivingLicenseNumber;

    private RiderStatus status;

    private Boolean active;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
