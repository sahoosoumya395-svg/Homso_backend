package com.homso.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminRiderPerformanceDto {

    private Long riderId;
    private String riderName;

    private Long totalAssignedPickups;
    private Long acceptedPickups;
    private Long completedPickups;
    private Long cancelledPickups;
}