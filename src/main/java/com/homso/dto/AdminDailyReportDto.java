package com.homso.dto;

import java.time.LocalDate;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminDailyReportDto {

    private LocalDate date;
    private Long totalAppointments;
    private Long totalPickupRequests;
    private Long completedPickups;
}