package com.homso.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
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

import com.homso.dto.AdminPickupResponseDto;

import com.homso.entity.Appointment;
import com.homso.entity.PickupRequest;
import com.homso.entity.Rider;
import com.homso.entity.User;

import com.homso.enums.PickupRequestStatus;

import com.homso.repository.PickupRequestRepository;
import com.homso.service.impl.AdminPickupServiceImpl;

@ExtendWith(MockitoExtension.class)
class AdminPickupServiceImplTest {

    @Mock
    private PickupRequestRepository pickupRequestRepository;

    @InjectMocks
    private AdminPickupServiceImpl adminPickupService;

    private PickupRequest pickup;
    private Appointment appointment;
    private User patient;
    private Rider rider;
    private User riderUser;

    private Pageable pageable;

    // ==========================================
    // SETUP TEST DATA
    // ==========================================

    @BeforeEach
    void setUp() {

        // PATIENT
        patient = mock(User.class);

        lenient().when(patient.getUserId())
                .thenReturn(5L);

        lenient().when(patient.getName())
                .thenReturn("Rahul Kumar");

        lenient().when(patient.getEmail())
                .thenReturn("rahul@example.com");

        lenient().when(patient.getMobileNumber())
                .thenReturn("9876543210");

        // APPOINTMENT
        appointment = mock(Appointment.class);

        lenient().when(appointment.getAppointmentId())
                .thenReturn(10L);

        lenient().when(appointment.getAppointmentDate())
                .thenReturn(LocalDate.of(2026, 12, 10));

        // RIDER USER
        riderUser = mock(User.class);

        lenient().when(riderUser.getName())
                .thenReturn("Amit Kumar");

        lenient().when(riderUser.getMobileNumber())
                .thenReturn("9123456780");

        // RIDER
        rider = mock(Rider.class);

        lenient().when(rider.getRiderId())
                .thenReturn(7L);

        lenient().when(rider.getUser())
                .thenReturn(riderUser);

        lenient().when(rider.getVehicleNumber())
                .thenReturn("OD02AB1234");

        // PICKUP
        pickup = mock(PickupRequest.class);

        lenient().when(pickup.getPickupRequestId())
                .thenReturn(20L);

        lenient().when(pickup.getAppointment())
                .thenReturn(appointment);

        lenient().when(pickup.getPatient())
                .thenReturn(patient);

        lenient().when(pickup.getPickupAddress())
                .thenReturn("Patia, Bhubaneswar");

        lenient().when(pickup.getPickupLatitude())
                .thenReturn(20.35);

        lenient().when(pickup.getPickupLongitude())
                .thenReturn(85.82);

        lenient().when(pickup.getStatus())
                .thenReturn(PickupRequestStatus.PENDING);

        // Default: no rider assigned.
        lenient().when(pickup.getRider())
                .thenReturn(null);

        // PAGINATION
        pageable = PageRequest.of(
                0,
                10,
                Sort.by("pickupRequestId").descending()
        );
    }

    // ==========================================
    // TEST 1: GET ALL PICKUPS
    // ==========================================

    @Test
    void shouldGetAllPickups() {

        Page<PickupRequest> pickupPage =
                new PageImpl<>(
                        List.of(pickup),
                        pageable,
                        1
                );

        when(pickupRequestRepository.findAll(pageable))
                .thenReturn(pickupPage);

        Page<AdminPickupResponseDto> result =
                adminPickupService.getAllPickups(pageable);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());

        assertEquals(
                20L,
                result.getContent().get(0).getPickupRequestId()
        );

        verify(pickupRequestRepository)
                .findAll(pageable);
    }

    // ==========================================
    // TEST 2: GET PICKUP BY ID
    // ==========================================

    @Test
    void shouldGetPickupById() {

        when(pickupRequestRepository.findById(20L))
                .thenReturn(Optional.of(pickup));

        AdminPickupResponseDto result =
                adminPickupService.getPickupById(20L);

        assertNotNull(result);

        assertEquals(20L, result.getPickupRequestId());
        assertEquals(10L, result.getAppointmentId());
        assertEquals(5L, result.getPatientId());

        verify(pickupRequestRepository).findById(20L);
    }

    // ==========================================
    // TEST 3: SEARCH PICKUPS
    // ==========================================

    @Test
    void shouldSearchPickupsByKeyword() {

        when(pickupRequestRepository.searchPickups(
                "Rahul",
                pageable
        )).thenReturn(
                new PageImpl<>(List.of(pickup))
        );

        Page<AdminPickupResponseDto> result =
                adminPickupService.searchPickups(
                        "  Rahul  ",
                        pageable
                );

        assertEquals(1, result.getTotalElements());

        verify(pickupRequestRepository)
                .searchPickups("Rahul", pageable);
    }

    // ==========================================
    // TEST 4: BLANK SEARCH
    // ==========================================

    @Test
    void shouldReturnAllPickupsForBlankKeyword() {

        when(pickupRequestRepository.findAll(pageable))
                .thenReturn(
                        new PageImpl<>(List.of(pickup))
                );

        Page<AdminPickupResponseDto> result =
                adminPickupService.searchPickups(
                        "   ",
                        pageable
                );

        assertEquals(1, result.getTotalElements());

        verify(pickupRequestRepository).findAll(pageable);

        verify(pickupRequestRepository, never())
                .searchPickups(anyString(), any());
    }

    // ==========================================
    // TEST 5: NULL SEARCH
    // ==========================================

    @Test
    void shouldReturnAllPickupsForNullKeyword() {

        when(pickupRequestRepository.findAll(pageable))
                .thenReturn(
                        new PageImpl<>(List.of(pickup))
                );

        Page<AdminPickupResponseDto> result =
                adminPickupService.searchPickups(
                        null,
                        pageable
                );

        assertEquals(1, result.getTotalElements());

        verify(pickupRequestRepository).findAll(pageable);
    }

    // ==========================================
    // TEST 6: FILTER BY STATUS
    // ==========================================

    @Test
    void shouldFilterPickupsByStatus() {

        PickupRequestStatus status =
                PickupRequestStatus.ACCEPTED;

        when(pickupRequestRepository.findByStatus(
                status,
                pageable
        )).thenReturn(
                new PageImpl<>(List.of(pickup))
        );

        Page<AdminPickupResponseDto> result =
                adminPickupService.getPickupsByStatus(
                        status,
                        pageable
                );

        assertEquals(1, result.getTotalElements());

        verify(pickupRequestRepository)
                .findByStatus(status, pageable);
    }

    // ==========================================
    // TEST 7: FILTER BY RIDER
    // ==========================================

    @Test
    void shouldFilterPickupsByRider() {

        when(pickupRequestRepository.findByRiderRiderId(
                7L,
                pageable
        )).thenReturn(
                new PageImpl<>(List.of(pickup))
        );

        Page<AdminPickupResponseDto> result =
                adminPickupService.getPickupsByRider(
                        7L,
                        pageable
                );

        assertEquals(1, result.getTotalElements());

        verify(pickupRequestRepository)
                .findByRiderRiderId(7L, pageable);
    }

    // ==========================================
    // TEST 8: FILTER BY PATIENT
    // ==========================================

    @Test
    void shouldFilterPickupsByPatient() {

        when(pickupRequestRepository.findByPatientUserId(
                5L,
                pageable
        )).thenReturn(
                new PageImpl<>(List.of(pickup))
        );

        Page<AdminPickupResponseDto> result =
                adminPickupService.getPickupsByPatient(
                        5L,
                        pageable
                );

        assertEquals(1, result.getTotalElements());

        verify(pickupRequestRepository)
                .findByPatientUserId(5L, pageable);
    }

    // ==========================================
    // TEST 9: PAGINATION
    // ==========================================

    @Test
    void shouldSupportPagination() {

        Pageable customPageable =
                PageRequest.of(
                        1,
                        5,
                        Sort.by("createdAt").descending()
                );

        when(pickupRequestRepository.findAll(customPageable))
                .thenReturn(
                        new PageImpl<>(
                                List.of(pickup),
                                customPageable,
                                10
                        )
                );

        Page<AdminPickupResponseDto> result =
                adminPickupService.getAllPickups(customPageable);

        assertEquals(1, result.getNumber());
        assertEquals(5, result.getSize());
        assertEquals(10, result.getTotalElements());

        verify(pickupRequestRepository)
                .findAll(customPageable);
    }

    // ==========================================
    // TEST 10: PICKUP NOT FOUND
    // ==========================================

    @Test
    void shouldThrowExceptionWhenPickupNotFound() {

        when(pickupRequestRepository.findById(999L))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> adminPickupService.getPickupById(999L)
                );

        assertEquals(
                "Pickup request not found with ID: 999",
                exception.getMessage()
        );
    }

    // ==========================================
    // TEST 11: EMPTY PICKUP LIST
    // ==========================================

    @Test
    void shouldReturnEmptyPageWhenNoPickupsExist() {

        when(pickupRequestRepository.findAll(pageable))
                .thenReturn(Page.empty(pageable));

        Page<AdminPickupResponseDto> result =
                adminPickupService.getAllPickups(pageable);

        assertNotNull(result);
        assertTrue(result.isEmpty());
        assertEquals(0, result.getTotalElements());
    }

    // ==========================================
    // TEST 12: DTO MAPPING WITHOUT RIDER
    // ==========================================

    @Test
    void shouldMapPickupWithoutRider() {

        when(pickupRequestRepository.findById(20L))
                .thenReturn(Optional.of(pickup));

        AdminPickupResponseDto result =
                adminPickupService.getPickupById(20L);

        assertNotNull(result);

        assertEquals(20L, result.getPickupRequestId());
        assertEquals("Rahul Kumar", result.getPatientName());
        assertEquals("Patia, Bhubaneswar", result.getPickupAddress());

        assertNull(result.getRiderId());
        assertNull(result.getRiderName());
    }

    // ==========================================
    // TEST 13: DTO MAPPING WITH RIDER
    // ==========================================

    @Test
    void shouldMapPickupWithAssignedRider() {

        when(pickupRequestRepository.findById(20L))
                .thenReturn(Optional.of(pickup));

        when(pickup.getRider()).thenReturn(rider);

        AdminPickupResponseDto result =
                adminPickupService.getPickupById(20L);

        assertNotNull(result);

        assertEquals(7L, result.getRiderId());
        assertEquals("Amit Kumar", result.getRiderName());

        assertEquals(
                "9123456780",
                result.getRiderMobileNumber()
        );

        assertEquals(
                "OD02AB1234",
                result.getVehicleNumber()
        );
    }

    // ==========================================
    // TEST 14: VERIFY REPOSITORY INTERACTION
    // ==========================================

    @Test
    void shouldCallRepositoryOnceWhenGettingPickup() {

        when(pickupRequestRepository.findById(20L))
                .thenReturn(Optional.of(pickup));

        adminPickupService.getPickupById(20L);

        verify(pickupRequestRepository, times(1))
                .findById(20L);

        verifyNoMoreInteractions(pickupRequestRepository);
    }
}