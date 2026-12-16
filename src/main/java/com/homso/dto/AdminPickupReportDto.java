package com.homso.dto;

import java.time.LocalDate;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminPickupReportDto {

    private LocalDate fromDate;
    private LocalDate toDate;

    private Long totalPickupRequests;
    private Long pendingPickups;
    private Long acceptedPickups;
    private Long completedPickups;
    private Long cancelledPickups;
    private Long rejectedPickups;
}