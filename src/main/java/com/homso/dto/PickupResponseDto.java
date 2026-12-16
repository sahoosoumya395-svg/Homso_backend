package com.homso.dto;

import com.homso.enums.PickupRequestStatus;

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
public class PickupResponseDto {

    private Long pickupRequestId;

    private Long appointmentId;

    private Long patientId;

    private String patientName;

    private Long riderId;

    private String riderName;

    // NEW: Assigned rider vehicle details
    private String riderVehicleType;

    private String riderVehicleNumber;

    private String pickupAddress;

    private Double pickupLatitude;

    private Double pickupLongitude;

    private PickupRequestStatus status;

    private LocalDateTime acceptedAt;

    private LocalDateTime completedAt;

    private LocalDateTime createdAt;
}