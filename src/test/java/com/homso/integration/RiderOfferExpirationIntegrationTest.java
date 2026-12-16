package com.homso.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.homso.entity.Appointment;
import com.homso.entity.Area;
import com.homso.entity.Doctor;
import com.homso.entity.PickupRequest;
import com.homso.entity.Rider;
import com.homso.entity.RiderPickupOffer;
import com.homso.entity.User;

import com.homso.enums.AppointmentStatus;
import com.homso.enums.PickupRequestStatus;
import com.homso.enums.RiderOfferStatus;
import com.homso.enums.RiderStatus;
import com.homso.enums.RoleType;

import com.homso.repository.AppointmentRepository;
import com.homso.repository.AreaRepository;
import com.homso.repository.DoctorRepository;
import com.homso.repository.PickupRequestRepository;
import com.homso.repository.RiderPickupOfferRepository;
import com.homso.repository.RiderRepository;
import com.homso.repository.UserRepository;

import com.homso.service.RiderPickupOfferService;
import com.homso.service.impl.RiderOfferExpirationCoordinator;

@SpringBootTest
@ActiveProfiles("test")
class RiderOfferExpirationIntegrationTest {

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
    private PickupRequestRepository pickupRequestRepository;

    @Autowired
    private RiderPickupOfferRepository offerRepository;

    @Autowired
    private RiderPickupOfferService offerService;

    @Autowired
    private RiderOfferExpirationCoordinator coordinator;

    // ==========================================
    // TEST FIXTURE
    // ==========================================

    private record Fixture(
            PickupRequest pickup,
            Rider first,
            Rider second) {
    }

    // ==========================================
    // CREATE TEST DATA
    // ==========================================

    private Fixture createFixture(boolean includeSecondRider) {

        String id = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12);

        String phoneSuffix = String.format(
                "%09d",
                Long.parseLong(id.substring(0, 8), 16)
                        % 1_000_000_000L
        );

        // Create area
        Area area = areaRepository.save(
                Area.builder()
                        .areaName("Offer Expiry Area " + id)
                        .city("Bhubaneswar")
                        .active(true)
                        .build()
        );

        // Create patient
        User patient = userRepository.save(
                User.builder()
                        .name("Expiration Test Patient")
                        .email("exp-patient-" + id + "@test.com")
                        .password("test-password")
                        .mobileNumber("9" + phoneSuffix)
                        .role(RoleType.PATIENT)
                        .active(true)
                        .build()
        );

        // Create doctor
        Doctor doctor = doctorRepository.save(
                Doctor.builder()
                        .doctorName("Expiration Test Doctor")
                        .email("exp-doctor-" + id + "@test.com")
                        .mobileNumber("8" + phoneSuffix)
                        .specialization("General Medicine")
                        .qualification("MBBS")
                        .experienceYears(5)
                        .medicalRegistrationNumber("EXPREG" + id)
                        .area(area)
                        .active(true)
                        .build()
        );

        // Create appointment
        Appointment appointment = appointmentRepository.save(
                Appointment.builder()
                        .patient(patient)
                        .doctor(doctor)
                        .appointmentDate(LocalDate.now().plusDays(1))
                        .appointmentTime(LocalTime.of(10, 0))
                        .reason("Offer expiration integration test")
                        .status(AppointmentStatus.BOOKED)
                        .build()
        );

        // First rider
        Rider first = createRider(
                area,
                id,
                "first",
                "7" + phoneSuffix,
                20.2961,
                85.8245
        );

        // Optional second rider
        Rider second = includeSecondRider
                ? createRider(
                        area,
                        id,
                        "second",
                        "6" + phoneSuffix,
                        20.2971,
                        85.8255
                )
                : null;

        // Create pickup request
        PickupRequest pickup = pickupRequestRepository.save(
                PickupRequest.builder()
                        .appointment(appointment)
                        .patient(patient)
                        .pickupLatitude(20.2961)
                        .pickupLongitude(85.8245)
                        .pickupAddress(
                                "Expiration Test Pickup Location"
                        )
                        .status(PickupRequestStatus.PENDING)
                        .build()
        );

        return new Fixture(pickup, first, second);
    }

    // ==========================================
    // CREATE TEST RIDER
    // ==========================================

    private Rider createRider(
            Area area,
            String id,
            String suffix,
            String mobile,
            double latitude,
            double longitude) {

        User riderUser = userRepository.save(
                User.builder()
                        .name("Expiration Rider " + suffix)
                        .email(
                                "exp-rider-" + suffix
                                        + "-" + id + "@test.com"
                        )
                        .password("test-password")
                        .mobileNumber(mobile)
                        .role(RoleType.RIDER)
                        .active(true)
                        .build()
        );

        return riderRepository.save(
                Rider.builder()
                        .user(riderUser)
                        .area(area)
                        .vehicleNumber("EXP" + suffix + id)
                        .vehicleType("Bike")
                        .drivingLicenseNumber(
                                "EXPDL" + suffix + id
                        )
                        .status(RiderStatus.ONLINE)
                        .active(true)
                        .currentLatitude(latitude)
                        .currentLongitude(longitude)
                        .lastLocationUpdatedAt(
                                LocalDateTime.now()
                        )
                        .build()
        );
    }

    // ==========================================
    // CREATE TEST OFFER
    // ==========================================

    private RiderPickupOffer createOffer(
            Fixture fixture,
            LocalDateTime expiry) {

        return offerRepository.saveAndFlush(
                RiderPickupOffer.builder()
                        .pickupRequest(fixture.pickup())
                        .rider(fixture.first())
                        .distanceKm(0.0)
                        .status(RiderOfferStatus.PENDING)
                        .offeredAt(
                                expiry.minusSeconds(30)
                        )
                        .expiresAt(expiry)
                        .build()
        );
    }

    // ==========================================
    // TEST 1: EXPIRED OFFER
    // ==========================================

    @Test
    void expiredOfferBecomesExpired() {

        Fixture fixture = createFixture(false);

        RiderPickupOffer firstOffer = createOffer(
                fixture,
                LocalDateTime.now().minusSeconds(10)
        );

        Long offerId = firstOffer.getOfferId();

        Long pickupId =
                fixture.pickup().getPickupRequestId();

        // Process expired offers
        coordinator.processExpiredOffers();

        // Reload original offer
        RiderPickupOffer savedOffer = offerRepository
                .findById(offerId)
                .orElseThrow();

        // Original offer must become EXPIRED
        assertEquals(
                RiderOfferStatus.EXPIRED,
                savedOffer.getStatus(),
                "Original offer must become EXPIRED"
        );

        // Expiration response time must be recorded
        assertNotNull(
                savedOffer.getRespondedAt(),
                "Expired offer must have respondedAt"
        );

        // Pickup must remain pending
        PickupRequest savedPickup = pickupRequestRepository
                .findById(pickupId)
                .orElseThrow();

        assertEquals(
                PickupRequestStatus.PENDING,
                savedPickup.getStatus(),
                "Pickup must remain PENDING after offer expiration"
        );

        // No rider should be assigned before acceptance
        assertNull(
                savedPickup.getRider(),
                "Pickup must not have an assigned rider"
        );

        // Note:
        // Do not assert that all pending offers are empty.
        // The coordinator may create a replacement offer.
    }

    // ==========================================
    // TEST 2: NEXT RIDER DISPATCH
    // ==========================================

    @Test
    void expiredOfferIsReassignedToNextEligibleRider() {

        Fixture fixture = createFixture(true);

        RiderPickupOffer firstOffer = createOffer(
                fixture,
                LocalDateTime.now().minusSeconds(10)
        );

        // Process expired offer
        coordinator.processExpiredOffers();

        // Verify first offer expired
        RiderPickupOffer expiredOffer = offerRepository
                .findById(firstOffer.getOfferId())
                .orElseThrow();

        assertEquals(
                RiderOfferStatus.EXPIRED,
                expiredOffer.getStatus(),
                "First offer must become EXPIRED"
        );

        // Find replacement pending offers
        List<RiderPickupOffer> pending =
                offerRepository.findByPickupRequestAndStatus(
                        fixture.pickup(),
                        RiderOfferStatus.PENDING
                );

        // Exactly one replacement offer
        assertEquals(
                1,
                pending.size(),
                "Exactly one replacement offer should exist"
        );

        RiderPickupOffer replacement = pending.get(0);

        // Expired rider must not receive same offer again
        assertNotEquals(
                fixture.first().getRiderId(),
                replacement.getRider().getRiderId(),
                "Expired offer must not be reassigned to the same rider"
        );

        // Replacement offer must be pending
        assertEquals(
                RiderOfferStatus.PENDING,
                replacement.getStatus()
        );

        // Replacement must belong to same pickup
        assertEquals(
                fixture.pickup().getPickupRequestId(),
                replacement.getPickupRequest()
                        .getPickupRequestId()
        );

        // Replacement expiration must be in future
        assertNotNull(
                replacement.getExpiresAt()
        );

        assertTrue(
                replacement.getExpiresAt()
                        .isAfter(LocalDateTime.now()),
                "Replacement offer must have a future expiration"
        );

        // Pickup must still be pending
        PickupRequest savedPickup = pickupRequestRepository
                .findById(
                        fixture.pickup().getPickupRequestId()
                )
                .orElseThrow();

        assertEquals(
                PickupRequestStatus.PENDING,
                savedPickup.getStatus()
        );

        assertNull(savedPickup.getRider());
    }

    // ==========================================
    // TEST 3: ACCEPTED OFFER
    // ==========================================

    @Test
    void acceptedOfferIsNotExpiredOrReassigned() {

        Fixture fixture = createFixture(true);

        RiderPickupOffer offer = createOffer(
                fixture,
                LocalDateTime.now().plusMinutes(2)
        );

        // Rider accepts offer
        offerService.acceptOffer(
                offer.getOfferId(),
                fixture.first().getRiderId()
        );

        // Run expiration coordinator
        coordinator.processExpiredOffers();

        // Accepted offer must remain accepted
        RiderPickupOffer savedOffer = offerRepository
                .findById(offer.getOfferId())
                .orElseThrow();

        assertEquals(
                RiderOfferStatus.ACCEPTED,
                savedOffer.getStatus(),
                "Accepted offer must remain ACCEPTED"
        );

        // Verify pickup
        PickupRequest pickup = pickupRequestRepository
                .findById(
                        fixture.pickup().getPickupRequestId()
                )
                .orElseThrow();

        assertEquals(
                PickupRequestStatus.ACCEPTED,
                pickup.getStatus()
        );

        // Verify assigned rider
        assertNotNull(pickup.getRider());

        assertEquals(
                fixture.first().getRiderId(),
                pickup.getRider().getRiderId()
        );

        // Accepted pickup must not have pending offers
        List<RiderPickupOffer> pending =
                offerRepository.findByPickupRequestAndStatus(
                        fixture.pickup(),
                        RiderOfferStatus.PENDING
                );

        assertTrue(
                pending.isEmpty(),
                "Accepted pickup must not have pending offers"
        );
    }

    // ==========================================
    // TEST 4: CANCELLED PICKUP
    // ==========================================

    @Test
    void cancelledPickupDoesNotReceiveReplacementOffer() {

        Fixture fixture = createFixture(true);

        RiderPickupOffer offer = createOffer(
                fixture,
                LocalDateTime.now().minusSeconds(10)
        );

        // Cancel pickup
        PickupRequest pickup = pickupRequestRepository
                .findById(
                        fixture.pickup().getPickupRequestId()
                )
                .orElseThrow();

        pickup.setStatus(PickupRequestStatus.CANCELLED);

        pickupRequestRepository.saveAndFlush(pickup);

        // Process expiration
        coordinator.processExpiredOffers();

        // Offer must be cancelled
        RiderPickupOffer savedOffer = offerRepository
                .findById(offer.getOfferId())
                .orElseThrow();

        assertEquals(
                RiderOfferStatus.CANCELLED,
                savedOffer.getStatus(),
                "Offer must become CANCELLED"
        );

        // No replacement offer should be created
        List<RiderPickupOffer> pending =
                offerRepository.findByPickupRequestAndStatus(
                        fixture.pickup(),
                        RiderOfferStatus.PENDING
                );

        assertTrue(
                pending.isEmpty(),
                "Cancelled pickup must not receive a replacement offer"
        );

        // Pickup must remain cancelled
        PickupRequest savedPickup = pickupRequestRepository
                .findById(
                        fixture.pickup().getPickupRequestId()
                )
                .orElseThrow();

        assertEquals(
                PickupRequestStatus.CANCELLED,
                savedPickup.getStatus()
        );

        // No rider should be assigned
        assertNull(
                savedPickup.getRider(),
                "Cancelled pickup must not have an assigned rider"
        );
    }
}