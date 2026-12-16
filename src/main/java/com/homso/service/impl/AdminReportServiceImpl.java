package com.homso.service.impl;

import com.homso.dto.*;
import com.homso.entity.Appointment;
import com.homso.entity.PickupRequest;
import com.homso.entity.Rider;

import com.homso.enums.AppointmentStatus;
import com.homso.enums.PickupRequestStatus;

import com.homso.repository.AppointmentRepository;
import com.homso.repository.PickupRequestRepository;
import com.homso.repository.RiderRepository;

import com.homso.service.AdminDashboardService;
import com.homso.service.AdminReportService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminReportServiceImpl
        implements AdminReportService {

    private final AppointmentRepository appointmentRepository;
    private final PickupRequestRepository pickupRequestRepository;
    private final RiderRepository riderRepository;
    private final AdminDashboardService adminDashboardService;

    // ==========================================
    // 1. OVERVIEW
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public AdminDashboardDto getOverview() {

        return adminDashboardService.getDashboardStatistics();
    }

    // ==========================================
    // 2. APPOINTMENT REPORT
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public AdminAppointmentReportDto getAppointmentReport(
            LocalDate fromDate,
            LocalDate toDate) {

        validateDateRange(fromDate, toDate);

        List<Appointment> appointments =
                appointmentRepository.findByAppointmentDateBetween(
                        fromDate,
                        toDate);

        return AdminAppointmentReportDto.builder()
                .fromDate(fromDate)
                .toDate(toDate)
                .totalAppointments((long) appointments.size())
                .bookedAppointments(countAppointments(
                        appointments, AppointmentStatus.BOOKED))
                .completedAppointments(countAppointments(
                        appointments, AppointmentStatus.COMPLETED))
                .cancelledAppointments(countAppointments(
                        appointments, AppointmentStatus.CANCELLED))
                .build();
    }

    // ==========================================
    // 3. PICKUP REPORT
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public AdminPickupReportDto getPickupReport(
            LocalDate fromDate,
            LocalDate toDate) {

        validateDateRange(fromDate, toDate);

        List<PickupRequest> pickups =
                getPickupsInRange(fromDate, toDate);

        return AdminPickupReportDto.builder()
                .fromDate(fromDate)
                .toDate(toDate)
                .totalPickupRequests((long) pickups.size())
                .pendingPickups(countPickups(
                        pickups, PickupRequestStatus.PENDING))
                .acceptedPickups(countPickups(
                        pickups, PickupRequestStatus.ACCEPTED))
                .completedPickups(countPickups(
                        pickups, PickupRequestStatus.COMPLETED))
                .cancelledPickups(countPickups(
                        pickups, PickupRequestStatus.CANCELLED))
                .rejectedPickups(countPickups(
                        pickups, PickupRequestStatus.REJECTED))
                .build();
    }

    // ==========================================
    // 4. RIDER PERFORMANCE
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<AdminRiderPerformanceDto> getRiderPerformance(
            LocalDate fromDate,
            LocalDate toDate) {

        validateDateRange(fromDate, toDate);

        List<PickupRequest> pickups =
                getPickupsInRange(fromDate, toDate);

        Map<Long, List<PickupRequest>> pickupsByRider =
                pickups.stream()
                        .filter(p -> p.getRider() != null)
                        .collect(Collectors.groupingBy(
                                p -> p.getRider().getRiderId()));

        List<Rider> riders = riderRepository.findAll();

        return riders.stream()
                .map(rider -> {

                    List<PickupRequest> riderPickups =
                            pickupsByRider.getOrDefault(
                                    rider.getRiderId(),
                                    Collections.emptyList());

                    return AdminRiderPerformanceDto.builder()
                            .riderId(rider.getRiderId())
                            .riderName(rider.getUser().getName())
                            .totalAssignedPickups(
                                    (long) riderPickups.size())
                            .acceptedPickups(countPickups(
                                    riderPickups,
                                    PickupRequestStatus.ACCEPTED))
                            .completedPickups(countPickups(
                                    riderPickups,
                                    PickupRequestStatus.COMPLETED))
                            .cancelledPickups(countPickups(
                                    riderPickups,
                                    PickupRequestStatus.CANCELLED))
                            .build();
                })
                .sorted(Comparator.comparing(
                        AdminRiderPerformanceDto::getCompletedPickups)
                        .reversed())
                .toList();
    }

    // ==========================================
    // 5. DAILY REPORT
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<AdminDailyReportDto> getDailyReport(
            LocalDate fromDate,
            LocalDate toDate) {

        validateDateRange(fromDate, toDate);

        List<Appointment> appointments =
                appointmentRepository.findByAppointmentDateBetween(
                        fromDate,
                        toDate);

        List<PickupRequest> pickups =
                getPickupsInRange(fromDate, toDate);

        Map<LocalDate, Long> appointmentsByDate =
                appointments.stream()
                        .collect(Collectors.groupingBy(
                                Appointment::getAppointmentDate,
                                Collectors.counting()));

        Map<LocalDate, Long> pickupsByDate =
                pickups.stream()
                        .collect(Collectors.groupingBy(
                                p -> p.getCreatedAt().toLocalDate(),
                                Collectors.counting()));

        Map<LocalDate, Long> completedPickupsByDate =
                pickups.stream()
                        .filter(p ->
                                p.getStatus()
                                        == PickupRequestStatus.COMPLETED)
                        .collect(Collectors.groupingBy(
                                p -> p.getCreatedAt().toLocalDate(),
                                Collectors.counting()));

        List<AdminDailyReportDto> result = new ArrayList<>();

        for (LocalDate date = fromDate;
                !date.isAfter(toDate);
                date = date.plusDays(1)) {

            result.add(AdminDailyReportDto.builder()
                    .date(date)
                    .totalAppointments(
                            appointmentsByDate.getOrDefault(date, 0L))
                    .totalPickupRequests(
                            pickupsByDate.getOrDefault(date, 0L))
                    .completedPickups(
                            completedPickupsByDate.getOrDefault(date, 0L))
                    .build());
        }

        return result;
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private List<PickupRequest> getPickupsInRange(
            LocalDate fromDate,
            LocalDate toDate) {

        LocalDateTime start = fromDate.atStartOfDay();
        LocalDateTime end = toDate.plusDays(1).atStartOfDay();

        return pickupRequestRepository
                .findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                        start,
                        end);
    }

    private long countAppointments(
            List<Appointment> appointments,
            AppointmentStatus status) {

        return appointments.stream()
                .filter(a -> a.getStatus() == status)
                .count();
    }

    private long countPickups(
            List<PickupRequest> pickups,
            PickupRequestStatus status) {

        return pickups.stream()
                .filter(p -> p.getStatus() == status)
                .count();
    }

    private void validateDateRange(
            LocalDate fromDate,
            LocalDate toDate) {

        if (fromDate == null || toDate == null) {
            throw new IllegalArgumentException(
                    "From date and to date are required");
        }

        if (fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException(
                    "From date cannot be after to date");
        }

        if (fromDate.plusYears(1).isBefore(toDate)) {
            throw new IllegalArgumentException(
                    "Report date range cannot exceed one year");
        }
    }
}