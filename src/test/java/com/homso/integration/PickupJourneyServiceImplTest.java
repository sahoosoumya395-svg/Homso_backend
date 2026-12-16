package com.homso.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.access.AccessDeniedException;

import com.homso.dto.JourneyUpdateRequestDto;
import com.homso.dto.PickupJourneyResponseDto;

import com.homso.entity.PickupJourneyHistory;
import com.homso.entity.PickupRequest;
import com.homso.entity.Rider;
import com.homso.entity.User;

import com.homso.enums.PickupJourneyStatus;
import com.homso.enums.PickupRequestStatus;
import com.homso.enums.RiderStatus;
import com.homso.enums.RoleType;

import com.homso.repository.PickupJourneyHistoryRepository;
import com.homso.repository.PickupRequestRepository;

import com.homso.service.impl.PickupJourneyServiceImpl;

@ExtendWith(MockitoExtension.class)
class PickupJourneyServiceImplTest {

    // ==========================================
    // MOCK REPOSITORIES
    // ==========================================

    @Mock
    private PickupRequestRepository pickupRepository;

    @Mock
    private PickupJourneyHistoryRepository historyRepository;

    @InjectMocks
    private PickupJourneyServiceImpl journeyService;

    // ==========================================
    // TEST DATA
    // ==========================================

    private static final Long PICKUP_ID = 101L;
    private static final Long RIDER_ID = 201L;
    private static final Long PATIENT_ID = 301L;

    private PickupRequest pickup;

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        User patient = User.builder()
                .userId(PATIENT_ID)
                .name("Test Patient")
                .email("patient@test.com")
                .password("password")
                .mobileNumber("9876543210")
                .role(RoleType.PATIENT)
                .active(true)
                .build();

        User riderUser = User.builder()
                .userId(401L)
                .name("Test Rider")
                .email("rider@test.com")
                .password("password")
                .mobileNumber("9876543211")
                .role(RoleType.RIDER)
                .active(true)
                .build();

        Rider rider = Rider.builder()
                .riderId(RIDER_ID)
                .user(riderUser)
                .status(RiderStatus.BUSY)
                .active(true)
                .build();

        pickup = PickupRequest.builder()
                .pickupRequestId(PICKUP_ID)
                .patient(patient)
                .rider(rider)
                .status(PickupRequestStatus.ACCEPTED)
                .journeyStatus(
                        PickupJourneyStatus.RIDER_ASSIGNED
                )
                .journeyUpdatedAt(LocalDateTime.now())
                .build();
    }

    // ==========================================
    // TEST 1
    // ASSIGNED RIDER CAN UPDATE JOURNEY
    // ==========================================

    @Test
    void assignedRiderCanUpdateJourney() {

        mockLockedPickup();
        mockEmptyHistory();

        JourneyUpdateRequestDto request =
                createRequest(
                        PickupJourneyStatus.RIDER_ON_THE_WAY
                );

        PickupJourneyResponseDto response =
                journeyService.updateJourney(
                        PICKUP_ID,
                        RIDER_ID,
                        request
                );

        assertThat(response.getJourneyStatus())
                .isEqualTo(
                        PickupJourneyStatus.RIDER_ON_THE_WAY
                );

        verify(pickupRepository).save(pickup);

        verify(historyRepository).save(
                any(PickupJourneyHistory.class)
        );
    }

    // ==========================================
    // TEST 2
    // RIDER CANNOT SKIP JOURNEY STAGES
    // ==========================================

    @Test
    void riderCannotSkipJourneyStages() {

        mockLockedPickup();

        JourneyUpdateRequestDto request =
                createRequest(
                        PickupJourneyStatus.REACHED_HOSPITAL
                );

        assertThatThrownBy(() ->
                journeyService.updateJourney(
                        PICKUP_ID,
                        RIDER_ID,
                        request
                )
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(
                        "Invalid journey transition"
                );

        verify(historyRepository, never())
                .save(any());
    }

    // ==========================================
    // TEST 3
    // OTHER RIDER CANNOT UPDATE JOURNEY
    // ==========================================

    @Test
    void otherRiderCannotUpdateJourney() {

        mockLockedPickup();

        JourneyUpdateRequestDto request =
                createRequest(
                        PickupJourneyStatus.RIDER_ON_THE_WAY
                );

        assertThatThrownBy(() ->
                journeyService.updateJourney(
                        PICKUP_ID,
                        999L,
                        request
                )
        )
                .isInstanceOf(AccessDeniedException.class);

        verify(pickupRepository, never()).save(any());
    }

    // ==========================================
    // TEST 4
    // PATIENT CAN VIEW OWN JOURNEY
    // ==========================================

    @Test
    void patientCanViewOwnJourney() {

        mockFindPickup();
        mockEmptyHistory();

        PickupJourneyResponseDto response =
                journeyService.getJourneyForPatient(
                        PICKUP_ID,
                        PATIENT_ID
                );

        assertThat(response.getPatientId())
                .isEqualTo(PATIENT_ID);

        assertThat(response.getJourneyStatus())
                .isEqualTo(
                        PickupJourneyStatus.RIDER_ASSIGNED
                );
    }

    // ==========================================
    // TEST 5
    // PATIENT CANNOT VIEW OTHER JOURNEY
    // ==========================================

    @Test
    void patientCannotViewOtherJourney() {

        mockFindPickup();

        assertThatThrownBy(() ->
                journeyService.getJourneyForPatient(
                        PICKUP_ID,
                        999L
                )
        )
                .isInstanceOf(AccessDeniedException.class);
    }

    // ==========================================
    // TEST 6
    // RIDER CAN VIEW OWN JOURNEY
    // ==========================================

    @Test
    void riderCanViewOwnJourney() {

        mockFindPickup();
        mockEmptyHistory();

        PickupJourneyResponseDto response =
                journeyService.getJourneyForRider(
                        PICKUP_ID,
                        RIDER_ID
                );

        assertThat(response.getRiderId())
                .isEqualTo(RIDER_ID);
    }

    // ==========================================
    // TEST 7
    // OTHER RIDER CANNOT VIEW JOURNEY
    // ==========================================

    @Test
    void otherRiderCannotViewJourney() {

        mockFindPickup();

        assertThatThrownBy(() ->
                journeyService.getJourneyForRider(
                        PICKUP_ID,
                        999L
                )
        )
                .isInstanceOf(AccessDeniedException.class);
    }

    // ==========================================
    // TEST 8
    // INITIALIZE JOURNEY SUCCESSFULLY
    // ==========================================

    @Test
    void initializeJourneySuccessfully() {

        pickup.setJourneyStatus(null);

        mockLockedPickup();

        journeyService.initializeJourney(PICKUP_ID);

        assertThat(pickup.getJourneyStatus())
                .isEqualTo(
                        PickupJourneyStatus.RIDER_ASSIGNED
                );

        verify(pickupRepository).save(pickup);

        verify(historyRepository).save(
                any(PickupJourneyHistory.class)
        );
    }

    // ==========================================
    // TEST 9
    // INITIALIZATION IS IDEMPOTENT
    // ==========================================

    @Test
    void initializeJourneyDoesNotDuplicateHistory() {

        mockLockedPickup();

        journeyService.initializeJourney(PICKUP_ID);

        verify(historyRepository, never()).save(any());

        verify(pickupRepository, never()).save(any());
    }

    // ==========================================
    // TEST 10
    // CANNOT INITIALIZE PENDING PICKUP
    // ==========================================

    @Test
    void cannotInitializePendingPickup() {

        pickup.setStatus(PickupRequestStatus.PENDING);

        mockLockedPickup();

        assertThatThrownBy(() ->
                journeyService.initializeJourney(PICKUP_ID)
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(
                        "Journey can start only after rider assignment"
                );
    }

    // ==========================================
    // TEST 11
    // COMPLETE JOURNEY SUCCESSFULLY
    // ==========================================

    @Test
    void completeJourneySuccessfully() {

        pickup.setStatus(PickupRequestStatus.COMPLETED);

        pickup.setJourneyStatus(
                PickupJourneyStatus.PATIENT_DROPPED_HOME
        );

        mockLockedPickup();

        journeyService.completeJourney(PICKUP_ID);

        assertThat(pickup.getJourneyStatus())
                .isEqualTo(
                        PickupJourneyStatus.JOURNEY_COMPLETED
                );

        verify(pickupRepository).save(pickup);

        verify(historyRepository).save(
                any(PickupJourneyHistory.class)
        );
    }

    // ==========================================
    // TEST 12
    // CANNOT COMPLETE BEFORE HOME DROPOFF
    // ==========================================

    @Test
    void cannotCompleteJourneyBeforeDropoff() {

        pickup.setStatus(PickupRequestStatus.COMPLETED);

        pickup.setJourneyStatus(
                PickupJourneyStatus.REACHED_HOSPITAL
        );

        mockLockedPickup();

        assertThatThrownBy(() ->
                journeyService.completeJourney(PICKUP_ID)
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(
                        "Patient must be dropped home"
                );
    }

    // ==========================================
    // TEST 13
    // COMPLETED JOURNEY CANNOT BE UPDATED
    // ==========================================

    @Test
    void completedJourneyCannotBeUpdated() {

        pickup.setStatus(PickupRequestStatus.COMPLETED);

        pickup.setJourneyStatus(
                PickupJourneyStatus.JOURNEY_COMPLETED
        );

        mockLockedPickup();

        JourneyUpdateRequestDto request =
                createRequest(
                        PickupJourneyStatus.RIDER_ON_THE_WAY
                );

        assertThatThrownBy(() ->
                journeyService.updateJourney(
                        PICKUP_ID,
                        RIDER_ID,
                        request
                )
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(
                        "Only accepted pickups"
                );
    }

    // ==========================================
    // TEST 14
    // RIDER CANNOT SET SYSTEM-ONLY STATUS
    // ==========================================

    @Test
    void riderCannotSetJourneyCompletedDirectly() {

        mockLockedPickup();

        JourneyUpdateRequestDto request =
                createRequest(
                        PickupJourneyStatus.JOURNEY_COMPLETED
                );

        assertThatThrownBy(() ->
                journeyService.updateJourney(
                        PICKUP_ID,
                        RIDER_ID,
                        request
                )
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(
                        "managed by the system"
                );
    }

    // ==========================================
    // TEST 15
    // JOURNEY CANNOT UPDATE BEFORE INITIALIZATION
    // ==========================================

    @Test
    void journeyCannotUpdateBeforeInitialization() {

        pickup.setJourneyStatus(null);

        mockLockedPickup();

        JourneyUpdateRequestDto request =
                createRequest(
                        PickupJourneyStatus.RIDER_ON_THE_WAY
                );

        assertThatThrownBy(() ->
                journeyService.updateJourney(
                        PICKUP_ID,
                        RIDER_ID,
                        request
                )
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(
                        "Journey has not been initialized"
                );
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private void mockLockedPickup() {

        when(pickupRepository.lockByPickupRequestId(PICKUP_ID))
                .thenReturn(Optional.of(pickup));
    }

    private void mockFindPickup() {

        when(pickupRepository.findById(PICKUP_ID))
                .thenReturn(Optional.of(pickup));
    }

    private void mockEmptyHistory() {

        when(historyRepository
                .findByPickupRequestPickupRequestIdOrderByUpdatedAtAscHistoryIdAsc(
                        PICKUP_ID
                ))
                .thenReturn(List.of());
    }

    private JourneyUpdateRequestDto createRequest(
            PickupJourneyStatus status) {

        JourneyUpdateRequestDto request =
                new JourneyUpdateRequestDto();

        request.setJourneyStatus(status);
        request.setRemarks("Test journey update");

        return request;
    }
}