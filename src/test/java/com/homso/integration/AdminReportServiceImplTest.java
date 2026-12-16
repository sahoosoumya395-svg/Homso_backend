package com.homso.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.homso.dto.AdminAppointmentReportDto;
import com.homso.dto.AdminDashboardDto;
import com.homso.dto.AdminDailyReportDto;
import com.homso.dto.AdminPickupReportDto;
import com.homso.dto.AdminRiderPerformanceDto;

import com.homso.entity.Appointment;
import com.homso.entity.PickupRequest;
import com.homso.entity.Rider;
import com.homso.entity.User;

import com.homso.enums.AppointmentStatus;
import com.homso.enums.PickupRequestStatus;

import com.homso.repository.AppointmentRepository;
import com.homso.repository.PickupRequestRepository;
import com.homso.repository.RiderRepository;

import com.homso.service.AdminDashboardService;
import com.homso.service.impl.AdminReportServiceImpl;

@ExtendWith(MockitoExtension.class)
class AdminReportServiceImplTest {

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private PickupRequestRepository pickupRequestRepository;

    @Mock
    private RiderRepository riderRepository;

    @Mock
    private AdminDashboardService adminDashboardService;

    @InjectMocks
    private AdminReportServiceImpl adminReportService;

    private LocalDate fromDate;
    private LocalDate toDate;

    private LocalDateTime start;
    private LocalDateTime end;

    @BeforeEach
    void setUp() {

        fromDate = LocalDate.of(2026, 12, 1);
        toDate = LocalDate.of(2026, 12, 7);

        start = fromDate.atStartOfDay();
        end = toDate.plusDays(1).atStartOfDay();
    }

    // ==========================================
    // TEST DATA HELPERS
    // ==========================================

    private Appointment createAppointment(
            AppointmentStatus status,
            LocalDate date) {

        Appointment appointment = mock(Appointment.class);

        lenient().when(appointment.getStatus())
                .thenReturn(status);

        lenient().when(appointment.getAppointmentDate())
                .thenReturn(date);

        return appointment;
    }

    private PickupRequest createPickup(
            PickupRequestStatus status,
            LocalDateTime createdAt,
            Rider rider) {

        PickupRequest pickup = mock(PickupRequest.class);

        lenient().when(pickup.getStatus())
                .thenReturn(status);

        lenient().when(pickup.getCreatedAt())
                .thenReturn(createdAt);

        lenient().when(pickup.getRider())
                .thenReturn(rider);

        return pickup;
    }

    private Rider createRider(
            Long riderId,
            String riderName) {

        User user = mock(User.class);

        lenient().when(user.getName())
                .thenReturn(riderName);

        Rider rider = mock(Rider.class);

        lenient().when(rider.getRiderId())
                .thenReturn(riderId);

        lenient().when(rider.getUser())
                .thenReturn(user);

        return rider;
    }

    // ==========================================
    // TEST 1: DASHBOARD OVERVIEW
    // ==========================================

    @Test
    void shouldGetDashboardOverview() {

        AdminDashboardDto dashboard =
                mock(AdminDashboardDto.class);

        when(adminDashboardService.getDashboardStatistics())
                .thenReturn(dashboard);

        AdminDashboardDto result =
                adminReportService.getOverview();

        assertSame(dashboard, result);

        verify(adminDashboardService)
                .getDashboardStatistics();
    }

    // ==========================================
    // TEST 2: APPOINTMENT REPORT COUNTS
    // ==========================================

    @Test
    void shouldCalculateAppointmentReport() {

        List<Appointment> appointments = List.of(

                createAppointment(
                        AppointmentStatus.BOOKED,
                        fromDate),

                createAppointment(
                        AppointmentStatus.BOOKED,
                        fromDate),

                createAppointment(
                        AppointmentStatus.COMPLETED,
                        fromDate.plusDays(1)),

                createAppointment(
                        AppointmentStatus.CANCELLED,
                        fromDate.plusDays(2))
        );

        when(appointmentRepository
                .findByAppointmentDateBetween(
                        fromDate,
                        toDate))
                .thenReturn(appointments);

        AdminAppointmentReportDto result =
                adminReportService.getAppointmentReport(
                        fromDate,
                        toDate);

        assertNotNull(result);

        assertEquals(4L, result.getTotalAppointments());
        assertEquals(2L, result.getBookedAppointments());
        assertEquals(1L, result.getCompletedAppointments());
        assertEquals(1L, result.getCancelledAppointments());

        assertEquals(fromDate, result.getFromDate());
        assertEquals(toDate, result.getToDate());
    }

    // ==========================================
    // TEST 3: EMPTY APPOINTMENT REPORT
    // ==========================================

    @Test
    void shouldReturnZeroForEmptyAppointmentReport() {

        when(appointmentRepository
                .findByAppointmentDateBetween(
                        fromDate,
                        toDate))
                .thenReturn(List.of());

        AdminAppointmentReportDto result =
                adminReportService.getAppointmentReport(
                        fromDate,
                        toDate);

        assertEquals(0L, result.getTotalAppointments());
        assertEquals(0L, result.getBookedAppointments());
        assertEquals(0L, result.getCompletedAppointments());
        assertEquals(0L, result.getCancelledAppointments());
    }

    // ==========================================
    // TEST 4: PICKUP REPORT COUNTS
    // ==========================================

    @Test
    void shouldCalculatePickupReport() {

        List<PickupRequest> pickups = List.of(

                createPickup(
                        PickupRequestStatus.PENDING,
                        start.plusHours(1),
                        null),

                createPickup(
                        PickupRequestStatus.ACCEPTED,
                        start.plusHours(2),
                        null),

                createPickup(
                        PickupRequestStatus.COMPLETED,
                        start.plusHours(3),
                        null),

                createPickup(
                        PickupRequestStatus.CANCELLED,
                        start.plusHours(4),
                        null),

                createPickup(
                        PickupRequestStatus.REJECTED,
                        start.plusHours(5),
                        null)
        );

        when(pickupRequestRepository
                .findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                        start,
                        end))
                .thenReturn(pickups);

        AdminPickupReportDto result =
                adminReportService.getPickupReport(
                        fromDate,
                        toDate);

        assertNotNull(result);

        assertEquals(5L, result.getTotalPickupRequests());
        assertEquals(1L, result.getPendingPickups());
        assertEquals(1L, result.getAcceptedPickups());
        assertEquals(1L, result.getCompletedPickups());
        assertEquals(1L, result.getCancelledPickups());
        assertEquals(1L, result.getRejectedPickups());
    }

    // ==========================================
    // TEST 5: EMPTY PICKUP REPORT
    // ==========================================

    @Test
    void shouldReturnZeroForEmptyPickupReport() {

        when(pickupRequestRepository
                .findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                        start,
                        end))
                .thenReturn(List.of());

        AdminPickupReportDto result =
                adminReportService.getPickupReport(
                        fromDate,
                        toDate);

        assertEquals(0L, result.getTotalPickupRequests());
        assertEquals(0L, result.getPendingPickups());
        assertEquals(0L, result.getCompletedPickups());
    }

    // ==========================================
    // TEST 6: RIDER PERFORMANCE
    // ==========================================

    @Test
    void shouldCalculateRiderPerformance() {

        Rider rider = createRider(7L, "Amit Kumar");

        List<PickupRequest> pickups = List.of(

                createPickup(
                        PickupRequestStatus.COMPLETED,
                        start.plusHours(1),
                        rider),

                createPickup(
                        PickupRequestStatus.COMPLETED,
                        start.plusHours(2),
                        rider),

                createPickup(
                        PickupRequestStatus.ACCEPTED,
                        start.plusHours(3),
                        rider)
        );

        when(pickupRequestRepository
                .findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                        start,
                        end))
                .thenReturn(pickups);

        when(riderRepository.findAll())
                .thenReturn(List.of(rider));

        List<AdminRiderPerformanceDto> result =
                adminReportService.getRiderPerformance(
                        fromDate,
                        toDate);

        assertEquals(1, result.size());

        AdminRiderPerformanceDto report = result.get(0);

        assertEquals(7L, report.getRiderId());
        assertEquals("Amit Kumar", report.getRiderName());
        assertEquals(3L, report.getTotalAssignedPickups());
        assertEquals(2L, report.getCompletedPickups());
        assertEquals(1L, report.getAcceptedPickups());
    }

    // ==========================================
    // TEST 7: RIDER PERFORMANCE SORTING
    // ==========================================

    @Test
    void shouldSortRidersByCompletedPickups() {

        Rider rider1 = createRider(1L, "Rider One");
        Rider rider2 = createRider(2L, "Rider Two");

        List<PickupRequest> pickups = List.of(

                createPickup(
                        PickupRequestStatus.COMPLETED,
                        start.plusHours(1),
                        rider1),

                createPickup(
                        PickupRequestStatus.COMPLETED,
                        start.plusHours(2),
                        rider2),

                createPickup(
                        PickupRequestStatus.COMPLETED,
                        start.plusHours(3),
                        rider2)
        );

        when(pickupRequestRepository
                .findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                        start,
                        end))
                .thenReturn(pickups);

        when(riderRepository.findAll())
                .thenReturn(List.of(rider1, rider2));

        List<AdminRiderPerformanceDto> result =
                adminReportService.getRiderPerformance(
                        fromDate,
                        toDate);

        assertEquals(2, result.size());

        assertEquals(2L, result.get(0).getRiderId());
        assertEquals(1L, result.get(1).getRiderId());
    }

    // ==========================================
    // TEST 8: RIDER WITHOUT PICKUPS
    // ==========================================

    @Test
    void shouldIncludeRiderWithoutPickups() {

        Rider rider = createRider(7L, "Amit Kumar");

        when(pickupRequestRepository
                .findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                        start,
                        end))
                .thenReturn(List.of());

        when(riderRepository.findAll())
                .thenReturn(List.of(rider));

        List<AdminRiderPerformanceDto> result =
                adminReportService.getRiderPerformance(
                        fromDate,
                        toDate);

        assertEquals(1, result.size());
        assertEquals(0L,
                result.get(0).getTotalAssignedPickups());
        assertEquals(0L,
                result.get(0).getCompletedPickups());
    }

    // ==========================================
    // TEST 9: DAILY REPORT
    // ==========================================
 // ==========================================
 // TEST 9: DAILY REPORT
 // ==========================================

 @Test
 void shouldGenerateDailyReport() {

     LocalDate date = fromDate;

     // STEP 1: CREATE APPOINTMENT FIRST

     Appointment appointment = createAppointment(
             AppointmentStatus.BOOKED,
             date
     );

     // STEP 2: CREATE PICKUP FIRST

     PickupRequest pickup = createPickup(
             PickupRequestStatus.COMPLETED,
             date.atTime(10, 0),
             null
     );

     // STEP 3: MOCK APPOINTMENT REPOSITORY

     when(appointmentRepository
             .findByAppointmentDateBetween(
                     date,
                     date
             ))
             .thenReturn(
                     List.of(appointment)
             );

     // STEP 4: MOCK PICKUP REPOSITORY

     when(pickupRequestRepository
             .findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                     date.atStartOfDay(),
                     date.plusDays(1).atStartOfDay()
             ))
             .thenReturn(
                     List.of(pickup)
             );

     // STEP 5: CALL SERVICE

     List<AdminDailyReportDto> result =
             adminReportService.getDailyReport(
                     date,
                     date
             );

     // STEP 6: VERIFY RESULTS

     assertNotNull(result);

     assertEquals(1, result.size());

     AdminDailyReportDto report = result.get(0);

     assertEquals(
             date,
             report.getDate()
     );

     assertEquals(
             1L,
             report.getTotalAppointments()
     );

     assertEquals(
             1L,
             report.getTotalPickupRequests()
     );

     assertEquals(
             1L,
             report.getCompletedPickups()
     );

     // STEP 7: VERIFY REPOSITORY CALLS

     verify(appointmentRepository, times(1))
             .findByAppointmentDateBetween(
                     date,
                     date
             );

     verify(pickupRequestRepository, times(1))
             .findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                     date.atStartOfDay(),
                     date.plusDays(1).atStartOfDay()
             );
 }
    // ==========================================
    // TEST 10: DAILY REPORT WITH NO DATA
    // ==========================================

    @Test
    void shouldGenerateZeroCountsForEmptyDailyReport() {

        when(appointmentRepository
                .findByAppointmentDateBetween(
                        fromDate,
                        toDate))
                .thenReturn(List.of());

        when(pickupRequestRepository
                .findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                        start,
                        end))
                .thenReturn(List.of());

        List<AdminDailyReportDto> result =
                adminReportService.getDailyReport(
                        fromDate,
                        toDate);

        assertEquals(7, result.size());

        for (AdminDailyReportDto report : result) {

            assertEquals(0L, report.getTotalAppointments());
            assertEquals(0L, report.getTotalPickupRequests());
            assertEquals(0L, report.getCompletedPickups());
        }
    }

    // ==========================================
    // TEST 11: NULL FROM DATE
    // ==========================================

    @Test
    void shouldRejectNullFromDate() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> adminReportService
                                .getAppointmentReport(
                                        null,
                                        toDate)
                );

        assertEquals(
                "From date and to date are required",
                exception.getMessage());

        verifyNoInteractions(appointmentRepository);
    }

    // ==========================================
    // TEST 12: NULL TO DATE
    // ==========================================

    @Test
    void shouldRejectNullToDate() {

        assertThrows(
                IllegalArgumentException.class,
                () -> adminReportService.getPickupReport(
                        fromDate,
                        null)
        );

        verifyNoInteractions(pickupRequestRepository);
    }

    // ==========================================
    // TEST 13: REVERSED DATE RANGE
    // ==========================================

    @Test
    void shouldRejectReversedDateRange() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> adminReportService
                                .getRiderPerformance(
                                        toDate,
                                        fromDate)
                );

        assertEquals(
                "From date cannot be after to date",
                exception.getMessage());

        verifyNoInteractions(riderRepository);
    }

    // ==========================================
    // TEST 14: RANGE EXCEEDING ONE YEAR
    // ==========================================

    @Test
    void shouldRejectDateRangeExceedingOneYear() {

        LocalDate invalidToDate =
                fromDate.plusYears(1).plusDays(1);

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> adminReportService.getDailyReport(
                                fromDate,
                                invalidToDate)
                );

        assertEquals(
                "Report date range cannot exceed one year",
                exception.getMessage());
    }

    // ==========================================
    // TEST 15: EXACT ONE-YEAR RANGE
    // ==========================================

    @Test
    void shouldAllowExactOneYearDateRange() {

        LocalDate exactToDate = fromDate.plusYears(1);

        when(appointmentRepository
                .findByAppointmentDateBetween(
                        fromDate,
                        exactToDate))
                .thenReturn(List.of());

        AdminAppointmentReportDto result =
                adminReportService.getAppointmentReport(
                        fromDate,
                        exactToDate);

        assertNotNull(result);
        assertEquals(0L, result.getTotalAppointments());

        verify(appointmentRepository)
                .findByAppointmentDateBetween(
                        fromDate,
                        exactToDate);
    }
}