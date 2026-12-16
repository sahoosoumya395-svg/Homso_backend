
package com.homso.dto;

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
public class AdminDashboardDto {

    // Patient statistics
    private Long totalPatients;

    // Rider statistics
    private Long totalRiders;
    private Long onlineRiders;
    private Long availableRiders;

    // Appointment statistics
    private Long totalAppointments;
    private Long todayAppointments;

    // Pickup statistics
    private Long totalPickupRequests;
    private Long pendingPickups;
    private Long activePickups;
    private Long completedPickups;
    private Long cancelledPickups;
}
