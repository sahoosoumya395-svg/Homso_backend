package com.homso.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import com.homso.enums.PickupRequestStatus;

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
public class AdminPickupResponseDto {

    private Long pickupRequestId;

    // Appointment details
    private Long appointmentId;
    private LocalDate appointmentDate;
    private LocalTime appointmentTime;

    // Patient details
    private Long patientId;
    private String patientName;
    private String patientEmail;
    private String patientMobileNumber;

    // Assigned rider details
    private Long riderId;
    private String riderName;
    private String riderMobileNumber;
    private String vehicleNumber;
    private String vehicleType;

    // Pickup location
    private String pickupAddress;
    private Double pickupLatitude;
    private Double pickupLongitude;

    // Pickup status
    private PickupRequestStatus status;

    // Timestamps
    private LocalDateTime acceptedAt;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}