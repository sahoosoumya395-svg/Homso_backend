package com.homso.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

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
import com.homso.service.PickupRequestService;
import com.homso.service.impl.RiderOfferExpirationService;

@SpringBootTest
@ActiveProfiles("test")
class RiderPickupConcurrencyTest {

    @Autowired
    private RiderPickupOfferService offerService;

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
    private PickupRequestService pickupRequestService;
    @Autowired
    private RiderOfferExpirationService expirationService;

    @Test
    void onlyOneAcceptanceShouldSucceed() throws Exception {

        // =====================================
        // 1. CREATE TEST DATA
        // =====================================

        String unique = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 8);

        Area area = areaRepository.save(
                Area.builder()
                        .areaName("Test Area " + unique)
                        .city("Bhubaneswar")
                        .active(true)
                        .build()
        );

        User patient = userRepository.save(
                User.builder()
                        .name("Test Patient")
                        .email("patient" + unique + "@test.com")
                        .password("test-password")
                        .mobileNumber("9000000001")
                        .role(RoleType.PATIENT)
                        .active(true)
                        .build()
        );

        User riderUser = userRepository.save(
                User.builder()
                        .name("Test Rider")
                        .email("rider" + unique + "@test.com")
                        .password("test-password")
                        .mobileNumber("9000000002")
                        .role(RoleType.RIDER)
                        .active(true)
                        .build()
        );

        Doctor doctor = doctorRepository.save(
                Doctor.builder()
                        .doctorName("Test Doctor")
                        .email("doctor" + unique + "@test.com")
                        .mobileNumber("9000000003")
                        .specialization("General Medicine")
                        .qualification("MBBS")
                        .experienceYears(5)
                        .medicalRegistrationNumber("REG" + unique)
                        .area(area)
                        .active(true)
                        .build()
        );

        Appointment appointment = appointmentRepository.save(
                Appointment.builder()
                        .patient(patient)
                        .doctor(doctor)
                        .appointmentDate(LocalDate.now().plusDays(1))
                        .appointmentTime(LocalTime.of(10, 0))
                        .reason("Concurrency test")
                        .status(AppointmentStatus.BOOKED)
                        .build()
        );

        Rider rider = riderRepository.save(
                Rider.builder()
                        .user(riderUser)
                        .area(area)
                        .vehicleNumber("TEST" + unique)
                        .vehicleType("Bike")
                        .drivingLicenseNumber("DL" + unique)
                        .status(RiderStatus.ONLINE)
                        .active(true)
                        .currentLatitude(20.2961)
                        .currentLongitude(85.8245)
                        .lastLocationUpdatedAt(LocalDateTime.now())
                        .build()
        );

        PickupRequest pickup = pickupRequestRepository.save(
                PickupRequest.builder()
                        .appointment(appointment)
                        .patient(patient)
                        .pickupLatitude(20.2961)
                        .pickupLongitude(85.8245)
                        .pickupAddress("Test Pickup Location")
                        .status(PickupRequestStatus.PENDING)
                        .build()
        );

        RiderPickupOffer offer = offerRepository.save(
                RiderPickupOffer.builder()
                        .pickupRequest(pickup)
                        .rider(rider)
                        .distanceKm(0.0)
                        .status(RiderOfferStatus.PENDING)
                        .offeredAt(LocalDateTime.now())
                        .expiresAt(LocalDateTime.now().plusMinutes(2))
                        .build()
        );

        Long offerId = offer.getOfferId();
        Long riderId = rider.getRiderId();
        Long pickupId = pickup.getPickupRequestId();

        // =====================================
        // 2. START TWO THREADS
        // =====================================

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        AtomicInteger successCount = new AtomicInteger();
        AtomicInteger failureCount = new AtomicInteger();

        try {

            Callable<Void> task = () -> {

                ready.countDown();

                start.await();

                try {

                    offerService.acceptOffer(offerId, riderId);

                    successCount.incrementAndGet();

                } catch (RuntimeException ex) {

                    failureCount.incrementAndGet();
                }

                return null;
            };

            Future<Void> first = executor.submit(task);
            Future<Void> second = executor.submit(task);

            assertTrue(
                    ready.await(10, TimeUnit.SECONDS),
                    "Both threads did not become ready"
            );

            start.countDown();

            first.get(30, TimeUnit.SECONDS);
            second.get(30, TimeUnit.SECONDS);

            // =====================================
            // 3. VERIFY RESULTS
            // =====================================

            assertEquals(
                    1,
                    successCount.get(),
                    "Exactly one acceptance should succeed"
            );

            assertEquals(
                    1,
                    failureCount.get(),
                    "Exactly one acceptance should fail"
            );

            RiderPickupOffer savedOffer =
                    offerRepository.findById(offerId)
                            .orElseThrow();

            PickupRequest savedPickup =
                    pickupRequestRepository.findById(pickupId)
                            .orElseThrow();

            Rider savedRider =
                    riderRepository.findById(riderId)
                            .orElseThrow();

            assertEquals(
                    RiderOfferStatus.ACCEPTED,
                    savedOffer.getStatus()
            );

            assertEquals(
                    PickupRequestStatus.ACCEPTED,
                    savedPickup.getStatus()
            );

            assertNotNull(savedPickup.getRider());

            assertEquals(
                    riderId,
                    savedPickup.getRider().getRiderId()
            );

            assertEquals(
                    RiderStatus.BUSY,
                    savedRider.getStatus()
            );

        } finally {

            start.countDown();

            executor.shutdownNow();
        }
    }
    
    
    
    @Test
    void oneRiderCannotAcceptTwoPickupsSimultaneously() throws Exception {

        String unique = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 8);

        // 1. Create area
        Area area = areaRepository.save(
                Area.builder()
                        .areaName("Concurrency Area " + unique)
                        .city("Bhubaneswar")
                        .active(true)
                        .build()
        );

        // 2. Create patient
        User patient = userRepository.save(
                User.builder()
                        .name("Concurrency Patient")
                        .email("patient2" + unique + "@test.com")
                        .password("test-password")
                        .mobileNumber("9000000011")
                        .role(RoleType.PATIENT)
                        .active(true)
                        .build()
        );

        // 3. Create rider account
        User riderUser = userRepository.save(
                User.builder()
                        .name("Concurrency Rider")
                        .email("rider2" + unique + "@test.com")
                        .password("test-password")
                        .mobileNumber("9000000012")
                        .role(RoleType.RIDER)
                        .active(true)
                        .build()
        );

        // 4. Create doctor
        Doctor doctor = doctorRepository.save(
                Doctor.builder()
                        .doctorName("Concurrency Doctor")
                        .email("doctor2" + unique + "@test.com")
                        .mobileNumber("9000000013")
                        .specialization("General Medicine")
                        .qualification("MBBS")
                        .experienceYears(5)
                        .medicalRegistrationNumber("REG2" + unique)
                        .area(area)
                        .active(true)
                        .build()
        );

        // 5. Create rider
        Rider rider = riderRepository.save(
                Rider.builder()
                        .user(riderUser)
                        .area(area)
                        .vehicleNumber("TEST2" + unique)
                        .vehicleType("Bike")
                        .drivingLicenseNumber("DL2" + unique)
                        .status(RiderStatus.ONLINE)
                        .active(true)
                        .currentLatitude(20.2961)
                        .currentLongitude(85.8245)
                        .lastLocationUpdatedAt(LocalDateTime.now())
                        .build()
        );

        // 6. Create two appointments
        Appointment appointment1 = appointmentRepository.save(
                Appointment.builder()
                        .patient(patient)
                        .doctor(doctor)
                        .appointmentDate(LocalDate.now().plusDays(1))
                        .appointmentTime(LocalTime.of(10, 0))
                        .reason("Pickup concurrency test A")
                        .status(AppointmentStatus.BOOKED)
                        .build()
        );

        Appointment appointment2 = appointmentRepository.save(
                Appointment.builder()
                        .patient(patient)
                        .doctor(doctor)
                        .appointmentDate(LocalDate.now().plusDays(2))
                        .appointmentTime(LocalTime.of(11, 0))
                        .reason("Pickup concurrency test B")
                        .status(AppointmentStatus.BOOKED)
                        .build()
        );

        // 7. Create two pickup requests
        PickupRequest pickup1 = pickupRequestRepository.save(
                PickupRequest.builder()
                        .appointment(appointment1)
                        .patient(patient)
                        .pickupLatitude(20.2961)
                        .pickupLongitude(85.8245)
                        .pickupAddress("Pickup Location A")
                        .status(PickupRequestStatus.PENDING)
                        .build()
        );

        PickupRequest pickup2 = pickupRequestRepository.save(
                PickupRequest.builder()
                        .appointment(appointment2)
                        .patient(patient)
                        .pickupLatitude(20.2961)
                        .pickupLongitude(85.8245)
                        .pickupAddress("Pickup Location B")
                        .status(PickupRequestStatus.PENDING)
                        .build()
        );

        // 8. Create two offers for the same rider
        RiderPickupOffer offer1 = offerRepository.save(
                RiderPickupOffer.builder()
                        .pickupRequest(pickup1)
                        .rider(rider)
                        .distanceKm(0.0)
                        .status(RiderOfferStatus.PENDING)
                        .offeredAt(LocalDateTime.now())
                        .expiresAt(LocalDateTime.now().plusMinutes(2))
                        .build()
        );

        RiderPickupOffer offer2 = offerRepository.save(
                RiderPickupOffer.builder()
                        .pickupRequest(pickup2)
                        .rider(rider)
                        .distanceKm(0.0)
                        .status(RiderOfferStatus.PENDING)
                        .offeredAt(LocalDateTime.now())
                        .expiresAt(LocalDateTime.now().plusMinutes(2))
                        .build()
        );

        Long riderId = rider.getRiderId();

        // 9. Execute simultaneous acceptance
        ExecutorService executor = Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        AtomicInteger successCount = new AtomicInteger();
        AtomicInteger failureCount = new AtomicInteger();

        try {

            Callable<Void> task1 = () -> {
                ready.countDown();
                start.await();

                try {
                    offerService.acceptOffer(offer1.getOfferId(), riderId);
                    successCount.incrementAndGet();
                } catch (RuntimeException ex) {
                    failureCount.incrementAndGet();
                }

                return null;
            };

            Callable<Void> task2 = () -> {
                ready.countDown();
                start.await();

                try {
                    offerService.acceptOffer(offer2.getOfferId(), riderId);
                    successCount.incrementAndGet();
                } catch (RuntimeException ex) {
                    failureCount.incrementAndGet();
                }

                return null;
            };

            Future<Void> first = executor.submit(task1);
            Future<Void> second = executor.submit(task2);

            assertTrue(ready.await(10, TimeUnit.SECONDS));

            start.countDown();

            first.get(30, TimeUnit.SECONDS);
            second.get(30, TimeUnit.SECONDS);

            // 10. Verify exactly one acceptance
            assertEquals(1, successCount.get(),
                    "Only one pickup should be accepted");

            assertEquals(1, failureCount.get(),
                    "The second acceptance must fail");

            PickupRequest savedPickup1 =
                    pickupRequestRepository.findById(
                            pickup1.getPickupRequestId()
                    ).orElseThrow();

            PickupRequest savedPickup2 =
                    pickupRequestRepository.findById(
                            pickup2.getPickupRequestId()
                    ).orElseThrow();

            long acceptedCount = java.util.stream.Stream.of(
                    savedPickup1, savedPickup2
            ).filter(p ->
                    p.getStatus() == PickupRequestStatus.ACCEPTED
            ).count();

            assertEquals(1, acceptedCount,
                    "Exactly one pickup must be ACCEPTED");

            assertEquals(
                    RiderStatus.BUSY,
                    riderRepository.findById(riderId)
                            .orElseThrow()
                            .getStatus()
            );

        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }
    
    
    @Test
    void patientCancellationAndRiderAcceptanceCannotBothSucceed()
            throws Exception {

        // ==========================================
        // 1. CREATE TEST DATA
        // ==========================================

        String unique = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 8);

        Area area = areaRepository.save(
                Area.builder()
                        .areaName("Race Test Area " + unique)
                        .city("Bhubaneswar")
                        .active(true)
                        .build()
        );

        User patient = userRepository.save(
                User.builder()
                        .name("Race Test Patient")
                        .email("racepatient" + unique + "@test.com")
                        .password("test-password")
                        .mobileNumber("9000000021")
                        .role(RoleType.PATIENT)
                        .active(true)
                        .build()
        );

        User riderUser = userRepository.save(
                User.builder()
                        .name("Race Test Rider")
                        .email("racerider" + unique + "@test.com")
                        .password("test-password")
                        .mobileNumber("9000000022")
                        .role(RoleType.RIDER)
                        .active(true)
                        .build()
        );

        Doctor doctor = doctorRepository.save(
                Doctor.builder()
                        .doctorName("Race Test Doctor")
                        .email("racedoctor" + unique + "@test.com")
                        .mobileNumber("9000000023")
                        .specialization("General Medicine")
                        .qualification("MBBS")
                        .experienceYears(5)
                        .medicalRegistrationNumber("RACE" + unique)
                        .area(area)
                        .active(true)
                        .build()
        );

        Appointment appointment = appointmentRepository.save(
                Appointment.builder()
                        .patient(patient)
                        .doctor(doctor)
                        .appointmentDate(LocalDate.now().plusDays(1))
                        .appointmentTime(LocalTime.of(10, 0))
                        .reason("Cancellation acceptance race test")
                        .status(AppointmentStatus.BOOKED)
                        .build()
        );

        Rider rider = riderRepository.save(
                Rider.builder()
                        .user(riderUser)
                        .area(area)
                        .vehicleNumber("RACE" + unique)
                        .vehicleType("Bike")
                        .drivingLicenseNumber("DLRACE" + unique)
                        .status(RiderStatus.ONLINE)
                        .active(true)
                        .currentLatitude(20.2961)
                        .currentLongitude(85.8245)
                        .lastLocationUpdatedAt(LocalDateTime.now())
                        .build()
        );

        PickupRequest pickup = pickupRequestRepository.save(
                PickupRequest.builder()
                        .appointment(appointment)
                        .patient(patient)
                        .pickupLatitude(20.2961)
                        .pickupLongitude(85.8245)
                        .pickupAddress("Race Test Pickup Location")
                        .status(PickupRequestStatus.PENDING)
                        .build()
        );

        RiderPickupOffer offer = offerRepository.save(
                RiderPickupOffer.builder()
                        .pickupRequest(pickup)
                        .rider(rider)
                        .distanceKm(0.0)
                        .status(RiderOfferStatus.PENDING)
                        .offeredAt(LocalDateTime.now())
                        .expiresAt(LocalDateTime.now().plusMinutes(2))
                        .build()
        );

        Long pickupId = pickup.getPickupRequestId();
        Long patientId = patient.getUserId();
        Long riderId = rider.getRiderId();
        Long offerId = offer.getOfferId();

        // ==========================================
        // 2. START CONCURRENT REQUESTS
        // ==========================================

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        AtomicInteger successCount = new AtomicInteger();
        AtomicInteger failureCount = new AtomicInteger();

        try {

            Callable<Void> acceptTask = () -> {

                ready.countDown();
                start.await();

                try {
                    offerService.acceptOffer(offerId, riderId);
                    successCount.incrementAndGet();

                } catch (RuntimeException ex) {
                    failureCount.incrementAndGet();
                }

                return null;
            };

            Callable<Void> cancelTask = () -> {

                ready.countDown();
                start.await();

                try {
                    pickupRequestService.cancelPickupRequest(
                            pickupId,
                            patientId
                    );

                    successCount.incrementAndGet();

                } catch (RuntimeException ex) {
                    failureCount.incrementAndGet();
                }

                return null;
            };

            Future<Void> acceptFuture =
                    executor.submit(acceptTask);

            Future<Void> cancelFuture =
                    executor.submit(cancelTask);

            assertTrue(
                    ready.await(10, TimeUnit.SECONDS),
                    "Both threads did not become ready"
            );

            start.countDown();

            acceptFuture.get(30, TimeUnit.SECONDS);
            cancelFuture.get(30, TimeUnit.SECONDS);

            // ==========================================
            // 3. VERIFY RESULTS
            // ==========================================

            assertEquals(
                    1,
                    successCount.get(),
                    "Exactly one operation must succeed"
            );

            assertEquals(
                    1,
                    failureCount.get(),
                    "Exactly one operation must fail"
            );

            PickupRequest savedPickup =
                    pickupRequestRepository.findById(pickupId)
                            .orElseThrow();

            RiderPickupOffer savedOffer =
                    offerRepository.findById(offerId)
                            .orElseThrow();

            Rider savedRider =
                    riderRepository.findById(riderId)
                            .orElseThrow();

            if (savedPickup.getStatus()
                    == PickupRequestStatus.ACCEPTED) {

                // Rider won the race

                assertEquals(
                        RiderOfferStatus.ACCEPTED,
                        savedOffer.getStatus()
                );

                assertNotNull(savedPickup.getRider());

                assertEquals(
                        riderId,
                        savedPickup.getRider().getRiderId()
                );

                assertEquals(
                        RiderStatus.BUSY,
                        savedRider.getStatus()
                );

            } else if (savedPickup.getStatus()
                    == PickupRequestStatus.CANCELLED) {

                // Patient won the race

                assertEquals(
                        RiderOfferStatus.CANCELLED,
                        savedOffer.getStatus()
                );

                assertNull(
                        savedPickup.getRider(),
                        "Cancelled pickup must not have an assigned rider"
                );

                assertEquals(
                        RiderStatus.ONLINE,
                        savedRider.getStatus()
                );

            } else {

                fail(
                        "Unexpected final pickup status: "
                                + savedPickup.getStatus()
                );
            }

        } finally {

            start.countDown();
            executor.shutdownNow();
        }
    }
    
    
    
    @Test
    void expiredOfferCannotBeAcceptedDuringConcurrentProcessing()
            throws Exception {

        String unique = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 8);

        // 1. Create area
        Area area = areaRepository.save(
                Area.builder()
                        .areaName("Expiry Test Area " + unique)
                        .city("Bhubaneswar")
                        .active(true)
                        .build()
        );

        // 2. Create patient
        User patient = userRepository.save(
                User.builder()
                        .name("Expiry Test Patient")
                        .email("expatient" + unique + "@test.com")
                        .password("test-password")
                        .mobileNumber("9000000031")
                        .role(RoleType.PATIENT)
                        .active(true)
                        .build()
        );

        // 3. Create rider user
        User riderUser = userRepository.save(
                User.builder()
                        .name("Expiry Test Rider")
                        .email("exrider" + unique + "@test.com")
                        .password("test-password")
                        .mobileNumber("9000000032")
                        .role(RoleType.RIDER)
                        .active(true)
                        .build()
        );

        // 4. Create doctor
        Doctor doctor = doctorRepository.save(
                Doctor.builder()
                        .doctorName("Expiry Test Doctor")
                        .email("exdoctor" + unique + "@test.com")
                        .mobileNumber("9000000033")
                        .specialization("General Medicine")
                        .qualification("MBBS")
                        .experienceYears(5)
                        .medicalRegistrationNumber("EXREG" + unique)
                        .area(area)
                        .active(true)
                        .build()
        );

        // 5. Create appointment
        Appointment appointment = appointmentRepository.save(
                Appointment.builder()
                        .patient(patient)
                        .doctor(doctor)
                        .appointmentDate(LocalDate.now().plusDays(1))
                        .appointmentTime(LocalTime.of(10, 0))
                        .reason("Expiration concurrency test")
                        .status(AppointmentStatus.BOOKED)
                        .build()
        );

        // 6. Create rider
        Rider rider = riderRepository.save(
                Rider.builder()
                        .user(riderUser)
                        .area(area)
                        .vehicleNumber("EX" + unique)
                        .vehicleType("Bike")
                        .drivingLicenseNumber("EXDL" + unique)
                        .status(RiderStatus.ONLINE)
                        .active(true)
                        .currentLatitude(20.2961)
                        .currentLongitude(85.8245)
                        .lastLocationUpdatedAt(LocalDateTime.now())
                        .build()
        );

        // 7. Create pickup
        PickupRequest pickup = pickupRequestRepository.save(
                PickupRequest.builder()
                        .appointment(appointment)
                        .patient(patient)
                        .pickupLatitude(20.2961)
                        .pickupLongitude(85.8245)
                        .pickupAddress("Expiry Test Location")
                        .status(PickupRequestStatus.PENDING)
                        .build()
        );

        // 8. Create already-expired offer
        RiderPickupOffer offer = offerRepository.saveAndFlush(
                RiderPickupOffer.builder()
                        .pickupRequest(pickup)
                        .rider(rider)
                        .distanceKm(0.0)
                        .status(RiderOfferStatus.PENDING)
                        .offeredAt(LocalDateTime.now().minusMinutes(2))
                        .expiresAt(LocalDateTime.now().minusSeconds(10))
                        .build()
        );

        Long offerId = offer.getOfferId();
        Long riderId = rider.getRiderId();
        Long pickupId = pickup.getPickupRequestId();

        // 9. Run acceptance and expiration simultaneously
        ExecutorService executor = Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        AtomicInteger acceptSuccess = new AtomicInteger();
        AtomicInteger acceptFailure = new AtomicInteger();

        try {

            Callable<Void> acceptTask = () -> {
                ready.countDown();
                start.await();

                try {
                    offerService.acceptOffer(offerId, riderId);
                    acceptSuccess.incrementAndGet();
                } catch (RuntimeException ex) {
                    acceptFailure.incrementAndGet();
                }

                return null;
            };

            Callable<Void> expireTask = () -> {
                ready.countDown();
                start.await();

                expirationService.expireOneOffer(offerId);

                return null;
            };

            Future<Void> acceptFuture = executor.submit(acceptTask);
            Future<Void> expireFuture = executor.submit(expireTask);

            assertTrue(
                    ready.await(10, TimeUnit.SECONDS),
                    "Both threads did not become ready"
            );

            start.countDown();

            acceptFuture.get(30, TimeUnit.SECONDS);
            expireFuture.get(30, TimeUnit.SECONDS);

            // 10. Verify final state
            assertEquals(
                    0,
                    acceptSuccess.get(),
                    "Expired offer must never be accepted"
            );

            assertEquals(
                    1,
                    acceptFailure.get(),
                    "Acceptance must fail for expired offer"
            );

            RiderPickupOffer savedOffer =
                    offerRepository.findById(offerId).orElseThrow();

            PickupRequest savedPickup =
                    pickupRequestRepository.findById(pickupId).orElseThrow();

            Rider savedRider =
                    riderRepository.findById(riderId).orElseThrow();

            assertEquals(
                    RiderOfferStatus.EXPIRED,
                    savedOffer.getStatus()
            );

            assertEquals(
                    PickupRequestStatus.PENDING,
                    savedPickup.getStatus()
            );

            assertNull(
                    savedPickup.getRider(),
                    "Expired offer must not assign a rider"
            );

            assertEquals(
                    RiderStatus.ONLINE,
                    savedRider.getStatus()
            );

        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }
    
    
    
    
    
    
    
    
    
}