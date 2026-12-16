package com.homso.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.homso.dto.AdminPaymentResponseDto;
import com.homso.entity.Payment;
import com.homso.entity.PickupRequest;
import com.homso.entity.User;
import com.homso.enums.PaymentMethod;
import com.homso.enums.PaymentStatus;
import com.homso.repository.PaymentRepository;
import com.homso.service.impl.AdminPaymentManagementServiceImpl;

@ExtendWith(MockitoExtension.class)
class AdminPaymentManagementServiceImplTest {

    @Mock
    private PaymentRepository paymentRepository;

    @InjectMocks
    private AdminPaymentManagementServiceImpl paymentService;

    private Payment payment;
    private PickupRequest pickup;
    private User patient;
    private Pageable pageable;

    @BeforeEach
    void setUp() {

        // ======================================
        // PATIENT
        // ======================================

        patient = new User();

        patient.setUserId(5L);
        patient.setName("Rahul Kumar");

        // ======================================
        // PICKUP REQUEST
        // ======================================

        pickup = new PickupRequest();

        pickup.setPickupRequestId(15L);
        pickup.setPatient(patient);

        // ======================================
        // PAYMENT
        // ======================================

        payment = new Payment();

        payment.setPaymentId(1L);
        payment.setPickup(pickup);

        payment.setAmount(new BigDecimal("500.00"));

        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setMethod(PaymentMethod.ONLINE);

        payment.setDurationMinutes(25L);

        payment.setStartedAt(
                LocalDateTime.of(2026, 12, 5, 10, 0));

        payment.setEndedAt(
                LocalDateTime.of(2026, 12, 5, 10, 25));

        payment.setGatewayOrderId("order_test123");
        payment.setGatewayPaymentId("pay_test123");

        payment.setPaidAt(
                LocalDateTime.of(2026, 12, 5, 10, 30));

        payment.setCreatedAt(
                LocalDateTime.of(2026, 12, 5, 10, 25));

        // ======================================
        // PAGINATION
        // ======================================

        pageable = PageRequest.of(
                0,
                10,
                Sort.by("createdAt").descending());
    }

    // ==========================================
    // TEST 1: GET ALL PAYMENTS
    // ==========================================

    @Test
    void shouldRetrieveAllPayments() {

        Page<Payment> paymentPage =
                new PageImpl<>(
                        List.of(payment),
                        pageable,
                        1
                );

        when(paymentRepository.findAll(
                any(Specification.class),
                eq(pageable)))
                .thenReturn(paymentPage);

        Page<AdminPaymentResponseDto> result =
                paymentService.getAllPayments(
                        null,
                        null,
                        null,
                        pageable
                );

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getContent().size());

        assertEquals(
                1L,
                result.getContent().get(0).getPaymentId());

        verify(paymentRepository).findAll(
                any(Specification.class),
                eq(pageable));
    }

    // ==========================================
    // TEST 2: FILTER BY PAYMENT STATUS
    // ==========================================

    @Test
    void shouldFilterPaymentsBySuccessStatus() {

        when(paymentRepository.findAll(
                any(Specification.class),
                eq(pageable)))
                .thenReturn(new PageImpl<>(
                        List.of(payment),
                        pageable,
                        1
                ));

        Page<AdminPaymentResponseDto> result =
                paymentService.getAllPayments(
                        PaymentStatus.SUCCESS,
                        null,
                        null,
                        pageable
                );

        assertEquals(1, result.getTotalElements());

        assertEquals(
                PaymentStatus.SUCCESS,
                result.getContent().get(0).getStatus());
    }

    // ==========================================
    // TEST 3: FILTER BY PAYMENT METHOD
    // ==========================================

    @Test
    void shouldFilterPaymentsByOnlineMethod() {

        when(paymentRepository.findAll(
                any(Specification.class),
                eq(pageable)))
                .thenReturn(new PageImpl<>(
                        List.of(payment),
                        pageable,
                        1
                ));

        Page<AdminPaymentResponseDto> result =
                paymentService.getAllPayments(
                        null,
                        PaymentMethod.ONLINE,
                        null,
                        pageable
                );

        assertEquals(1, result.getTotalElements());

        assertEquals(
                PaymentMethod.ONLINE,
                result.getContent().get(0).getMethod());
    }

    // ==========================================
    // TEST 4: FILTER BY PATIENT ID
    // ==========================================

    @Test
    void shouldFilterPaymentsByPatientId() {

        when(paymentRepository.findAll(
                any(Specification.class),
                eq(pageable)))
                .thenReturn(new PageImpl<>(
                        List.of(payment),
                        pageable,
                        1
                ));

        Page<AdminPaymentResponseDto> result =
                paymentService.getAllPayments(
                        null,
                        null,
                        5L,
                        pageable
                );

        assertEquals(1, result.getTotalElements());

        assertEquals(
                5L,
                result.getContent().get(0).getPatientId());
    }

    // ==========================================
    // TEST 5: PAGINATION AND SORTING
    // ==========================================

    @Test
    void shouldSupportPaginationAndSorting() {

        Pageable customPageable =
                PageRequest.of(
                        1,
                        5,
                        Sort.by("amount").descending());

        when(paymentRepository.findAll(
                any(Specification.class),
                eq(customPageable)))
                .thenReturn(new PageImpl<>(
                        List.of(payment),
                        customPageable,
                        10
                ));

        Page<AdminPaymentResponseDto> result =
                paymentService.getAllPayments(
                        null,
                        null,
                        null,
                        customPageable
                );

        assertEquals(1, result.getNumber());
        assertEquals(5, result.getSize());
        assertEquals(10, result.getTotalElements());

        verify(paymentRepository).findAll(
                any(Specification.class),
                eq(customPageable));
    }

    // ==========================================
    // TEST 6: GET PAYMENT BY ID
    // ==========================================

    @Test
    void shouldRetrievePaymentDetailsById() {

        when(paymentRepository.findById(1L))
                .thenReturn(Optional.of(payment));

        AdminPaymentResponseDto result =
                paymentService.getPaymentById(1L);

        assertNotNull(result);

        assertEquals(1L, result.getPaymentId());
        assertEquals(15L, result.getPickupRequestId());
        assertEquals(5L, result.getPatientId());

        assertEquals("Rahul Kumar", result.getPatientName());

        verify(paymentRepository).findById(1L);
    }

    // ==========================================
    // TEST 7: PAYMENT NOT FOUND
    // ==========================================

    @Test
    void shouldThrowNotFoundWhenPaymentDoesNotExist() {

        when(paymentRepository.findById(999L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> paymentService.getPaymentById(999L)
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode());

        verify(paymentRepository).findById(999L);
    }

    // ==========================================
    // TEST 8: VERIFY COMPLETE DTO MAPPING
    // ==========================================

    @Test
    void shouldMapPaymentEntityToDtoCorrectly() {

        when(paymentRepository.findById(1L))
                .thenReturn(Optional.of(payment));

        AdminPaymentResponseDto result =
                paymentService.getPaymentById(1L);

        assertAll(
                () -> assertEquals(1L, result.getPaymentId()),

                () -> assertEquals(15L, result.getPickupRequestId()),

                () -> assertEquals(5L, result.getPatientId()),

                () -> assertEquals(
                        "Rahul Kumar",
                        result.getPatientName()),

                () -> assertEquals(
                        0,
                        new BigDecimal("500.00")
                                .compareTo(result.getAmount())),

                () -> assertEquals(
                        PaymentStatus.SUCCESS,
                        result.getStatus()),

                () -> assertEquals(
                        PaymentMethod.ONLINE,
                        result.getMethod()),

                () -> assertEquals(
                        25L,
                        result.getDurationMinutes()),

                () -> assertEquals(
                        "order_test123",
                        result.getGatewayOrderId()),

                () -> assertEquals(
                        "pay_test123",
                        result.getGatewayPaymentId()),

                () -> assertNotNull(result.getStartedAt()),

                () -> assertNotNull(result.getEndedAt()),

                () -> assertNotNull(result.getPaidAt()),

                () -> assertNotNull(result.getCreatedAt())
        );
    }
}