
package com.homso.dto;

import com.homso.enums.RiderStatus;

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
public class RiderDashboardDto {

    // Existing rider information
    private Long riderId;
    private String riderName;
    private String areaName;
    private String vehicleType;
    private RiderStatus status;

    // New pickup statistics
    private Long totalPickups;
    private Long activePickups;
    private Long completedPickups;
}
