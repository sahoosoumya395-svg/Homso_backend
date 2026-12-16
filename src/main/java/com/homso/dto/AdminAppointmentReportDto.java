package com.homso.dto;

import java.time.LocalDate;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminAppointmentReportDto {

    private LocalDate fromDate;
    private LocalDate toDate;

    private Long totalAppointments;
    private Long bookedAppointments;
    private Long completedAppointments;
    private Long cancelledAppointments;
}