package com.homso.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import com.homso.enums.AppointmentStatus;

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
public class AdminAppointmentResponseDto {

    private Long appointmentId;

    // Patient details
    private Long patientId;
    private String patientName;
    private String patientEmail;
    private String patientMobileNumber;

    // Doctor details
    private Long doctorId;

    // Appointment details
    private LocalDate appointmentDate;
    private LocalTime appointmentTime;
    private String reason;
    private AppointmentStatus status;

    // Audit timestamps
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}