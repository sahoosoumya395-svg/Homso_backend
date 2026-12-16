package com.homso.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.homso.dto.AdminPaymentDashboardDto;
import com.homso.enums.PaymentMethod;
import com.homso.enums.PaymentStatus;
import com.homso.repository.PaymentRepository;
import com.homso.service.impl.AdminPaymentDashboardServiceImpl;

@ExtendWith(MockitoExtension.class)
class AdminPaymentDashboardServiceImplTest {

    @Mock
    private PaymentRepository paymentRepository;

    @InjectMocks
    private AdminPaymentDashboardServiceImpl dashboardService;

    @BeforeEach
    void setUp() {

        // No setup required.
        // Mockito initializes mocks automatically.
    }

    // ==========================================
    // TEST 1: SUCCESSFUL REVENUE CALCULATION
    // ==========================================

    @Test
    void shouldCalculateTotalCashAndOnlineRevenue() {

        when(paymentRepository.count()).thenReturn(10L);

        when(paymentRepository.countByStatus(
                PaymentStatus.SUCCESS)).thenReturn(7L);

        when(paymentRepository.countByStatus(
                PaymentStatus.PENDING)).thenReturn(1L);

        when(paymentRepository.countByStatus(
                PaymentStatus.INITIATED)).thenReturn(1L);

        when(paymentRepository.countByStatus(
                PaymentStatus.FAILED)).thenReturn(1L);

        when(paymentRepository.sumRevenueByStatus(
                PaymentStatus.SUCCESS))
                .thenReturn(new BigDecimal("3500.00"));

        when(paymentRepository.sumRevenueByStatusAndMethod(
                PaymentStatus.SUCCESS,
                PaymentMethod.CASH))
                .thenReturn(new BigDecimal("1500.00"));

        when(paymentRepository.sumRevenueByStatusAndMethod(
                PaymentStatus.SUCCESS,
                PaymentMethod.ONLINE))
                .thenReturn(new BigDecimal("2000.00"));

        AdminPaymentDashboardDto result =
                dashboardService.getDashboardStatistics();

        assertNotNull(result);

        assertEquals(
                0,
                new BigDecimal("3500.00")
                        .compareTo(result.getTotalRevenue()));

        assertEquals(
                0,
                new BigDecimal("1500.00")
                        .compareTo(result.getCashRevenue()));

        assertEquals(
                0,
                new BigDecimal("2000.00")
                        .compareTo(result.getOnlineRevenue()));

        assertEquals(10L, result.getTotalPayments());
        assertEquals(7L, result.getSuccessfulPayments());
    }

    // ==========================================
    // TEST 2: EMPTY PAYMENT DATABASE
    // ==========================================

    @Test
    void shouldReturnZeroWhenNoPaymentsExist() {

        when(paymentRepository.count()).thenReturn(0L);

        AdminPaymentDashboardDto result =
                dashboardService.getDashboardStatistics();

        assertNotNull(result);

        assertEquals(0L, result.getTotalPayments());
        assertEquals(0L, result.getSuccessfulPayments());
        assertEquals(0L, result.getPendingPayments());
        assertEquals(0L, result.getInitiatedPayments());
        assertEquals(0L, result.getFailedPayments());

        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(result.getTotalRevenue()));

        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(result.getCashRevenue()));

        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(result.getOnlineRevenue()));
    }

    // ==========================================
    // TEST 3: PAYMENT STATUS COUNTS
    // ==========================================

    @Test
    void shouldReturnCorrectPaymentStatusCounts() {

        when(paymentRepository.count()).thenReturn(20L);

        when(paymentRepository.countByStatus(
                PaymentStatus.SUCCESS)).thenReturn(12L);

        when(paymentRepository.countByStatus(
                PaymentStatus.PENDING)).thenReturn(4L);

        when(paymentRepository.countByStatus(
                PaymentStatus.INITIATED)).thenReturn(2L);

        when(paymentRepository.countByStatus(
                PaymentStatus.FAILED)).thenReturn(2L);

        AdminPaymentDashboardDto result =
                dashboardService.getDashboardStatistics();

        assertEquals(20L, result.getTotalPayments());
        assertEquals(12L, result.getSuccessfulPayments());
        assertEquals(4L, result.getPendingPayments());
        assertEquals(2L, result.getInitiatedPayments());
        assertEquals(2L, result.getFailedPayments());
    }

    // ==========================================
    // TEST 4: PENDING/FAILED EXCLUDED FROM REVENUE
    // ==========================================

    @Test
    void shouldCalculateRevenueOnlyFromSuccessfulPayments() {

        when(paymentRepository.sumRevenueByStatus(
                PaymentStatus.SUCCESS))
                .thenReturn(new BigDecimal("1000.00"));

        when(paymentRepository.sumRevenueByStatusAndMethod(
                PaymentStatus.SUCCESS,
                PaymentMethod.CASH))
                .thenReturn(new BigDecimal("500.00"));

        when(paymentRepository.sumRevenueByStatusAndMethod(
                PaymentStatus.SUCCESS,
                PaymentMethod.ONLINE))
                .thenReturn(new BigDecimal("500.00"));

        AdminPaymentDashboardDto result =
                dashboardService.getDashboardStatistics();

        assertEquals(
                0,
                new BigDecimal("1000.00")
                        .compareTo(result.getTotalRevenue()));

        verify(paymentRepository).sumRevenueByStatus(
                PaymentStatus.SUCCESS);

        verify(paymentRepository).sumRevenueByStatusAndMethod(
                PaymentStatus.SUCCESS,
                PaymentMethod.CASH);

        verify(paymentRepository).sumRevenueByStatusAndMethod(
                PaymentStatus.SUCCESS,
                PaymentMethod.ONLINE);

        verify(paymentRepository, never()).sumRevenueByStatus(
                PaymentStatus.PENDING);

        verify(paymentRepository, never()).sumRevenueByStatus(
                PaymentStatus.FAILED);
    }

    // ==========================================
    // TEST 5: NULL REVENUE SAFETY
    // ==========================================

    @Test
    void shouldHandleNullRevenueValues() {

        when(paymentRepository.sumRevenueByStatus(
                PaymentStatus.SUCCESS))
                .thenReturn(null);

        when(paymentRepository.sumRevenueByStatusAndMethod(
                PaymentStatus.SUCCESS,
                PaymentMethod.CASH))
                .thenReturn(null);

        when(paymentRepository.sumRevenueByStatusAndMethod(
                PaymentStatus.SUCCESS,
                PaymentMethod.ONLINE))
                .thenReturn(null);

        AdminPaymentDashboardDto result =
                dashboardService.getDashboardStatistics();

        assertNotNull(result.getTotalRevenue());
        assertNotNull(result.getCashRevenue());
        assertNotNull(result.getOnlineRevenue());

        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(result.getTotalRevenue()));

        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(result.getCashRevenue()));

        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(result.getOnlineRevenue()));
    }

    // ==========================================
    // TEST 6: VERIFY REPOSITORY INTERACTIONS
    // ==========================================

    @Test
    void shouldCallAllRequiredRepositoryMethods() {

        dashboardService.getDashboardStatistics();

        verify(paymentRepository).count();

        verify(paymentRepository).countByStatus(
                PaymentStatus.SUCCESS);

        verify(paymentRepository).countByStatus(
                PaymentStatus.PENDING);

        verify(paymentRepository).countByStatus(
                PaymentStatus.INITIATED);

        verify(paymentRepository).countByStatus(
                PaymentStatus.FAILED);

        verify(paymentRepository).sumRevenueByStatus(
                PaymentStatus.SUCCESS);

        verify(paymentRepository).sumRevenueByStatusAndMethod(
                PaymentStatus.SUCCESS,
                PaymentMethod.CASH);

        verify(paymentRepository).sumRevenueByStatusAndMethod(
                PaymentStatus.SUCCESS,
                PaymentMethod.ONLINE);

        verifyNoMoreInteractions(paymentRepository);
    }
}