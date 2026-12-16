
package com.homso.dto;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminPaymentDashboardDto {

    private BigDecimal totalRevenue;

    private BigDecimal cashRevenue;

    private BigDecimal onlineRevenue;

    private Long totalPayments;

    private Long successfulPayments;

    private Long pendingPayments;

    private Long initiatedPayments;

    private Long failedPayments;
}