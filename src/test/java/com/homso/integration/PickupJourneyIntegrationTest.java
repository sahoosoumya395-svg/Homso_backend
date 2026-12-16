package com.homso.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.homso.dto.JourneyUpdateRequestDto;
import com.homso.dto.PickupJourneyResponseDto;
import com.homso.dto.PickupResponseDto;

import com.homso.entity.Appointment;
import com.homso.entity.Area;
import com.homso.entity.Doctor;
import com.homso.entity.PickupJourneyHistory;
import com.homso.entity.PickupRequest;
import com.homso.entity.Rider;
import com.homso.entity.RiderPickupOffer;
import com.homso.entity.User;

import com.homso.enums.AppointmentStatus;
import com.homso.enums.PickupJourneyStatus;
import com.homso.enums.PickupRequestStatus;
import com.homso.enums.RiderOfferStatus;
import com.homso.enums.RiderStatus;
import com.homso.enums.RoleType;

import com.homso.repository.AppointmentRepository;
import com.homso.repository.AreaRepository;
import com.homso.repository.DoctorRepository;
import com.homso.repository.PickupJourneyHistoryRepository;
import com.homso.repository.PickupRequestRepository;
import com.homso.repository.RiderPickupOfferRepository;
import com.homso.repository.RiderRepository;
import com.homso.repository.UserRepository;

import com.homso.service.PickupJourneyService;
import com.homso.service.RiderPickupOfferService;
import com.homso.service.RiderPickupService;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PickupJourneyIntegrationTest {

    // ==========================================
    // REPOSITORIES
    // ==========================================

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AreaRepository areaRepository;

    @Autowired
    private DoctorRepository doctorRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private RiderRepository riderRepository;

    @Autowired
    private PickupRequestRepository pickupRepository;

    @Autowired
    private RiderPickupOfferRepository offerRepository;

    @Autowired
    private PickupJourneyHistoryRepository historyRepository;

    // ==========================================
    // SERVICES
    // ==========================================

    @Autowired
    private RiderPickupOfferService offerService;

    @Autowired
    private PickupJourneyService journeyService;

    @Autowired
    private RiderPickupService riderPickupService;

    // ==========================================
    // TEST DATA
    // ==========================================

    private User patient;

    private Rider rider;

    private PickupRequest pickup;

    private RiderPickupOffer offer;

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        String unique = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 8);

        // Create area
        Area area = areaRepository.save(
                Area.builder()
                        .areaName("Journey Area " + unique)
                        .city("Bhubaneswar")
                        .active(true)
                        .build()
        );

        // Create patient
        patient = userRepository.save(
                User.builder()
                        .name("Journey Test Patient")
                        .email("journeypatient" + unique + "@test.com")
                        .password("test-password")
                        .mobileNumber("9000000001")
                        .role(RoleType.PATIENT)
                        .active(true)
                        .build()
        );

        // Create rider account
        User riderUser = userRepository.save(
                User.builder()
                        .name("Journey Test Rider")
                        .email("journeyrider" + unique + "@test.com")
                        .password("test-password")
                        .mobileNumber("9000000002")
                        .role(RoleType.RIDER)
                        .active(true)
                        .build()
        );

        // Create doctor
        Doctor doctor = doctorRepository.save(
                Doctor.builder()
                        .doctorName("Journey Test Doctor")
                        .email("journeydoctor" + unique + "@test.com")
                        .mobileNumber("9000000003")
                        .specialization("General Medicine")
                        .qualification("MBBS")
                        .experienceYears(5)
                        .medicalRegistrationNumber("JREG" + unique)
                        .area(area)
                        .active(true)
                        .build()
        );

        // Create appointment
        Appointment appointment = appointmentRepository.save(
                Appointment.builder()
                        .patient(patient)
                        .doctor(doctor)
                        .appointmentDate(
                                LocalDate.now().plusDays(1)
                        )
                        .appointmentTime(
                                LocalTime.of(10, 0)
                        )
                        .reason("Journey integration test")
                        .status(AppointmentStatus.BOOKED)
                        .build()
        );

        // Create rider
        rider = riderRepository.save(
                Rider.builder()
                        .user(riderUser)
                        .area(area)
                        .vehicleNumber("JTEST" + unique)
                        .vehicleType("Bike")
                        .drivingLicenseNumber("JDL" + unique)
                        .status(RiderStatus.ONLINE)
                        .active(true)
                        .currentLatitude(20.2961)
                        .currentLongitude(85.8245)
                        .lastLocationUpdatedAt(
                                LocalDateTime.now()
                        )
                        .build()
        );

        // Create pickup request
        pickup = pickupRepository.save(
                PickupRequest.builder()
                        .appointment(appointment)
                        .patient(patient)
                        .pickupLatitude(20.2961)
                        .pickupLongitude(85.8245)
                        .pickupAddress("Journey Test Pickup Location")
                        .status(PickupRequestStatus.PENDING)
                        .build()
        );

        // Create rider offer
        offer = offerRepository.save(
                RiderPickupOffer.builder()
                        .pickupRequest(pickup)
                        .rider(rider)
                        .distanceKm(0.0)
                        .status(RiderOfferStatus.PENDING)
                        .offeredAt(LocalDateTime.now())
                        .expiresAt(
                                LocalDateTime.now().plusMinutes(2)
                        )
                        .build()
        );

        // Flush initial test data
        offerRepository.flush();
    }

    // ==========================================
    // TEST 1
    // ACCEPT OFFER INITIALIZES JOURNEY
    // ==========================================

    @Test
    void riderAcceptanceInitializesJourney() {

        acceptTestOffer();

        PickupRequest saved = pickupRepository
                .findById(pickup.getPickupRequestId())
                .orElseThrow();

        assertEquals(
                PickupRequestStatus.ACCEPTED,
                saved.getStatus()
        );

        assertEquals(
                PickupJourneyStatus.RIDER_ASSIGNED,
                saved.getJourneyStatus()
        );

        assertNotNull(saved.getJourneyUpdatedAt());

        List<PickupJourneyHistory> history =
                getJourneyHistory();

        assertEquals(1, history.size());

        assertEquals(
                PickupJourneyStatus.RIDER_ASSIGNED,
                history.get(0).getJourneyStatus()
        );

        assertEquals(
                RiderStatus.BUSY,
                riderRepository.findById(rider.getRiderId())
                        .orElseThrow()
                        .getStatus()
        );
    }

    // ==========================================
    // TEST 2
    // JOURNEY UPDATE IS SAVED
    // ==========================================

    @Test
    void journeyUpdatePersistsSuccessfully() {

        acceptTestOffer();

        updateJourney(
                PickupJourneyStatus.RIDER_ON_THE_WAY
        );

        PickupRequest saved = pickupRepository
                .findById(pickup.getPickupRequestId())
                .orElseThrow();

        assertEquals(
                PickupJourneyStatus.RIDER_ON_THE_WAY,
                saved.getJourneyStatus()
        );

        List<PickupJourneyHistory> history =
                getJourneyHistory();

        assertEquals(2, history.size());

        assertEquals(
                PickupJourneyStatus.RIDER_ASSIGNED,
                history.get(0).getJourneyStatus()
        );

        assertEquals(
                PickupJourneyStatus.RIDER_ON_THE_WAY,
                history.get(1).getJourneyStatus()
        );
    }

    // ==========================================
    // TEST 3
    // INVALID TRANSITION IS REJECTED
    // ==========================================

    @Test
    void invalidJourneyTransitionIsRejected() {

        acceptTestOffer();

        assertThrows(
                IllegalStateException.class,
                () -> updateJourney(
                        PickupJourneyStatus.REACHED_HOSPITAL
                )
        );

        PickupRequest saved = pickupRepository
                .findById(pickup.getPickupRequestId())
                .orElseThrow();

        assertEquals(
                PickupJourneyStatus.RIDER_ASSIGNED,
                saved.getJourneyStatus()
        );

        assertEquals(
                1,
                getJourneyHistory().size()
        );
    }

    // ==========================================
    // TEST 4
    // PATIENT CAN VIEW JOURNEY HISTORY
    // ==========================================

    @Test
    void patientCanViewJourneyHistory() {

        acceptTestOffer();

        updateJourney(
                PickupJourneyStatus.RIDER_ON_THE_WAY
        );

        PickupJourneyResponseDto response =
                journeyService.getJourneyForPatient(
                        pickup.getPickupRequestId(),
                        patient.getUserId()
                );

        assertNotNull(response);

        assertEquals(
                patient.getUserId(),
                response.getPatientId()
        );

        assertEquals(
                PickupJourneyStatus.RIDER_ON_THE_WAY,
                response.getJourneyStatus()
        );

        assertEquals(
                2,
                response.getHistory().size()
        );
    }

    // ==========================================
    // TEST 5
    // OTHER PATIENT CANNOT VIEW JOURNEY
    // ==========================================

    @Test
    void otherPatientCannotViewJourney() {

        acceptTestOffer();

        assertThrows(
                AccessDeniedException.class,
                () -> journeyService.getJourneyForPatient(
                        pickup.getPickupRequestId(),
                        999999L
                )
        );
    }

    // ==========================================
    // TEST 6
    // PICKUP CANNOT COMPLETE BEFORE DROPOFF
    // ==========================================

    @Test
    void pickupCannotCompleteBeforeDropoff() {

        acceptTestOffer();

        assertThrows(
                IllegalStateException.class,
                () -> riderPickupService.completePickup(
                        pickup.getPickupRequestId(),
                        rider.getRiderId()
                )
        );

        PickupRequest saved = pickupRepository
                .findById(pickup.getPickupRequestId())
                .orElseThrow();

        assertEquals(
                PickupRequestStatus.ACCEPTED,
                saved.getStatus()
        );

        assertEquals(
                PickupJourneyStatus.RIDER_ASSIGNED,
                saved.getJourneyStatus()
        );
    }

    // ==========================================
    // TEST 7
    // COMPLETE JOURNEY AND RESTORE RIDER
    // ==========================================

    @Test
    void pickupCompletesAfterPatientDroppedHome() {

        acceptTestOffer();

        // Complete all journey stages
        completeAllJourneyStages();

        PickupRequest beforeCompletion = pickupRepository
                .findById(pickup.getPickupRequestId())
                .orElseThrow();

        assertEquals(
                PickupJourneyStatus.PATIENT_DROPPED_HOME,
                beforeCompletion.getJourneyStatus()
        );

        // Complete pickup
        PickupResponseDto response =
                riderPickupService.completePickup(
                        pickup.getPickupRequestId(),
                        rider.getRiderId()
                );

        assertEquals(
                PickupRequestStatus.COMPLETED,
                response.getStatus()
        );

        PickupRequest saved = pickupRepository
                .findById(pickup.getPickupRequestId())
                .orElseThrow();

        assertEquals(
                PickupRequestStatus.COMPLETED,
                saved.getStatus()
        );

        assertEquals(
                PickupJourneyStatus.JOURNEY_COMPLETED,
                saved.getJourneyStatus()
        );

        assertNotNull(saved.getCompletedAt());

        // Rider should become available again
        Rider savedRider = riderRepository
                .findById(rider.getRiderId())
                .orElseThrow();

        assertEquals(
                RiderStatus.ONLINE,
                savedRider.getStatus()
        );

        // 1 assignment + 8 updates + 1 completion
        List<PickupJourneyHistory> history =
                getJourneyHistory();

        assertEquals(10, history.size());

        assertEquals(
                PickupJourneyStatus.JOURNEY_COMPLETED,
                history.get(history.size() - 1)
                        .getJourneyStatus()
        );
    }

    // ==========================================
    // HELPER 1 - ACCEPT TEST OFFER
    // ==========================================

    private void acceptTestOffer() {

        offerService.acceptOffer(
                offer.getOfferId(),
                rider.getRiderId()
        );
    }

    // ==========================================
    // HELPER 2 - UPDATE JOURNEY
    // ==========================================

    private void updateJourney(
            PickupJourneyStatus status) {

        JourneyUpdateRequestDto request =
                new JourneyUpdateRequestDto();

        request.setJourneyStatus(status);

        request.setRemarks(
                "Integration test: " + status
        );

        journeyService.updateJourney(
                pickup.getPickupRequestId(),
                rider.getRiderId(),
                request
        );
    }

    // ==========================================
    // HELPER 3 - COMPLETE ALL JOURNEY STAGES
    // ==========================================

    private void completeAllJourneyStages() {

        updateJourney(
                PickupJourneyStatus.RIDER_ON_THE_WAY
        );

        updateJourney(
                PickupJourneyStatus.RIDER_ARRIVED
        );

        updateJourney(
                PickupJourneyStatus.PATIENT_PICKED_UP
        );

        updateJourney(
                PickupJourneyStatus.REACHED_HOSPITAL
        );

        updateJourney(
                PickupJourneyStatus.CONSULTATION_IN_PROGRESS
        );

        updateJourney(
                PickupJourneyStatus.CONSULTATION_COMPLETED
        );

        updateJourney(
                PickupJourneyStatus.RETURN_JOURNEY_STARTED
        );

        updateJourney(
                PickupJourneyStatus.PATIENT_DROPPED_HOME
        );
    }

    // ==========================================
    // HELPER 4 - GET JOURNEY HISTORY
    // ==========================================

    private List<PickupJourneyHistory> getJourneyHistory() {

        return historyRepository
                .findByPickupRequestPickupRequestIdOrderByUpdatedAtAscHistoryIdAsc(
                        pickup.getPickupRequestId()
                );
    }
}