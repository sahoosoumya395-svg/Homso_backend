
package com.homso.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DoctorAvailabilityResponseDto {

    private Long availabilityId;

    private Long doctorId;

    private String doctorName;

    private String specialization;

    private LocalDate availableDate;

    private LocalTime startTime;

    private LocalTime endTime;

    private Boolean active;
}
