package com.homso.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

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

import com.homso.dto.AdminRiderResponseDto;

import com.homso.entity.Area;
import com.homso.entity.Rider;
import com.homso.entity.User;

import com.homso.enums.PickupRequestStatus;
import com.homso.enums.RiderStatus;

import com.homso.repository.PickupRequestRepository;
import com.homso.repository.RiderRepository;

import com.homso.service.impl.AdminRiderServiceImpl;

@ExtendWith(MockitoExtension.class)
class AdminRiderServiceImplTest {

    @Mock
    private RiderRepository riderRepository;

    @Mock
    private PickupRequestRepository pickupRequestRepository;

    @InjectMocks
    private AdminRiderServiceImpl adminRiderService;

    private Rider rider;
    private User user;
    private Area area;
    private Pageable pageable;

    @BeforeEach
    void setUp() {

        rider = mock(Rider.class);
        user = mock(User.class);
        area = mock(Area.class);

        pageable = PageRequest.of(0, 10);

        // Required for DTO mapping.
        lenient().when(rider.getRiderId()).thenReturn(1L);
        lenient().when(rider.getUser()).thenReturn(user);
        lenient().when(rider.getArea()).thenReturn(area);

        lenient().when(user.getUserId()).thenReturn(5L);
        lenient().when(user.getName()).thenReturn("Rahul Kumar");
        lenient().when(user.getEmail())
                .thenReturn("rahul@example.com");

        lenient().when(area.getAreaId()).thenReturn(2L);

        lenient().when(rider.getStatus())
                .thenReturn(RiderStatus.OFFLINE);
    }

    // ==========================================
    // TEST 1: GET ALL RIDERS
    // ==========================================

    @Test
    void shouldGetAllRiders() {

        Page<Rider> riderPage =
                new PageImpl<>(List.of(rider));

        when(riderRepository.findAll(pageable))
                .thenReturn(riderPage);

        Page<AdminRiderResponseDto> result =
                adminRiderService.getAllRiders(pageable);

        assertEquals(1, result.getTotalElements());

        assertEquals(
                1L,
                result.getContent().get(0).getRiderId());

        verify(riderRepository).findAll(pageable);
    }

    // ==========================================
    // TEST 2: GET RIDER BY ID
    // ==========================================

    @Test
    void shouldGetRiderById() {

        when(riderRepository.findById(1L))
                .thenReturn(Optional.of(rider));

        AdminRiderResponseDto result =
                adminRiderService.getRiderById(1L);

        assertNotNull(result);

        assertEquals(1L, result.getRiderId());
        assertEquals(5L, result.getUserId());
        assertEquals("Rahul Kumar", result.getRiderName());
    }

    // ==========================================
    // TEST 3: SEARCH RIDERS
    // ==========================================

    @Test
    void shouldSearchRidersByKeyword() {

        when(riderRepository.searchRiders(
                "Rahul",
                pageable))
                .thenReturn(
                        new PageImpl<>(List.of(rider)));

        Page<AdminRiderResponseDto> result =
                adminRiderService.searchRiders(
                        "  Rahul  ",
                        pageable);

        assertEquals(1, result.getTotalElements());

        verify(riderRepository).searchRiders(
                "Rahul",
                pageable);
    }

    // ==========================================
    // TEST 4: BLANK SEARCH
    // ==========================================

    @Test
    void shouldReturnAllRidersForBlankKeyword() {

        when(riderRepository.findAll(pageable))
                .thenReturn(
                        new PageImpl<>(List.of(rider)));

        Page<AdminRiderResponseDto> result =
                adminRiderService.searchRiders(
                        "   ",
                        pageable);

        assertEquals(1, result.getTotalElements());

        verify(riderRepository).findAll(pageable);

        verify(riderRepository, never())
                .searchRiders(anyString(), any());
    }

    // ==========================================
    // TEST 5: ACTIVATE RIDER
    // ==========================================

    @Test
    void shouldActivateRider() {

        when(riderRepository.lockByRiderId(1L))
                .thenReturn(Optional.of(rider));

        when(riderRepository.save(rider))
                .thenReturn(rider);

        AdminRiderResponseDto result =
                adminRiderService.activateRider(1L);

        assertNotNull(result);

        verify(rider).setActive(true);

        verify(rider).setStatus(RiderStatus.OFFLINE);

        verify(riderRepository).save(rider);
    }

    // ==========================================
    // TEST 6: DEACTIVATE RIDER
    // ==========================================

    @Test
    void shouldDeactivateRiderWithoutActivePickup() {

        when(riderRepository.lockByRiderId(1L))
                .thenReturn(Optional.of(rider));

        when(pickupRequestRepository
                .existsByRiderRiderIdAndStatus(
                        1L,
                        PickupRequestStatus.ACCEPTED))
                .thenReturn(false);

        when(riderRepository.save(rider))
                .thenReturn(rider);

        AdminRiderResponseDto result =
                adminRiderService.deactivateRider(1L);

        assertNotNull(result);

        verify(rider).setActive(false);

        verify(rider).setStatus(RiderStatus.OFFLINE);

        verify(riderRepository).save(rider);
    }

    // ==========================================
    // TEST 7: ACTIVE PICKUP BLOCKS DEACTIVATION
    // ==========================================

    @Test
    void shouldPreventDeactivationWithActivePickup() {

        when(riderRepository.lockByRiderId(1L))
                .thenReturn(Optional.of(rider));

        when(pickupRequestRepository
                .existsByRiderRiderIdAndStatus(
                        1L,
                        PickupRequestStatus.ACCEPTED))
                .thenReturn(true);

        IllegalStateException exception =
                assertThrows(
                        IllegalStateException.class,
                        () -> adminRiderService
                                .deactivateRider(1L));

        assertEquals(
                "Cannot deactivate rider with an active pickup",
                exception.getMessage());

        verify(riderRepository, never()).save(any());
    }

    // ==========================================
    // TEST 8: RIDER NOT FOUND
    // ==========================================

    @Test
    void shouldThrowExceptionWhenRiderNotFound() {

        when(riderRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> adminRiderService.getRiderById(999L));
    }

    // ==========================================
    // TEST 9: ACTIVATE NONEXISTENT RIDER
    // ==========================================

    @Test
    void shouldRejectActivationForNonexistentRider() {

        when(riderRepository.lockByRiderId(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> adminRiderService.activateRider(999L));

        verify(riderRepository, never()).save(any());
    }

    // ==========================================
    // TEST 10: DEACTIVATE NONEXISTENT RIDER
    // ==========================================

    @Test
    void shouldRejectDeactivationForNonexistentRider() {

        when(riderRepository.lockByRiderId(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> adminRiderService.deactivateRider(999L));

        verify(riderRepository, never()).save(any());
    }
}