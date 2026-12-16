
package com.homso.service.impl;

import com.homso.dto.AdminDashboardDto;
import com.homso.enums.PickupRequestStatus;
import com.homso.enums.RiderStatus;
import com.homso.enums.RoleType;
import com.homso.repository.AppointmentRepository;
import com.homso.repository.PickupRequestRepository;
import com.homso.repository.RiderRepository;
import com.homso.repository.UserRepository;
import com.homso.service.AdminDashboardService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminDashboardServiceImpl
        implements AdminDashboardService {

    private final UserRepository userRepository;
    private final RiderRepository riderRepository;
    private final AppointmentRepository appointmentRepository;
    private final PickupRequestRepository pickupRequestRepository;

    @Override
    @Transactional(readOnly = true)
    public AdminDashboardDto getDashboardStatistics() {

        long totalPatients =
                userRepository.countByRole(RoleType.PATIENT);

        long totalRiders = riderRepository.count();

        long onlineRiders =
                riderRepository.countByStatusAndActiveTrue(
                        RiderStatus.ONLINE);

        long totalAppointments =
                appointmentRepository.count();

        long todayAppointments =
                appointmentRepository.countByAppointmentDate(
                        LocalDate.now());

        long totalPickupRequests =
                pickupRequestRepository.count();

        long pendingPickups =
                pickupRequestRepository.countByStatus(
                        PickupRequestStatus.PENDING);

        long activePickups =
                pickupRequestRepository.countByStatus(
                        PickupRequestStatus.ACCEPTED);

        long completedPickups =
                pickupRequestRepository.countByStatus(
                        PickupRequestStatus.COMPLETED);

        long cancelledPickups =
                pickupRequestRepository.countByStatus(
                        PickupRequestStatus.CANCELLED);

        // Riders with an accepted pickup are busy.
        Set<Long> busyRiderIds =
                pickupRequestRepository
                        .findByStatus(PickupRequestStatus.ACCEPTED)
                        .stream()
                        .filter(p -> p.getRider() != null)
                        .map(p -> p.getRider().getRiderId())
                        .collect(Collectors.toSet());

        // Count active, online, eligible riders.
        long availableRiders =
                riderRepository
                        .findByStatusAndActiveTrue(RiderStatus.ONLINE)
                        .stream()
                        .filter(r -> r.getUser() != null)
                        .filter(r ->
                                Boolean.TRUE.equals(
                                        r.getUser().getActive()))
                        .filter(r -> r.getArea() != null)
                        .filter(r ->
                                Boolean.TRUE.equals(
                                        r.getArea().getActive()))
                        .filter(r ->
                                !busyRiderIds.contains(r.getRiderId()))
                        .count();

        return AdminDashboardDto.builder()
                .totalPatients(totalPatients)
                .totalRiders(totalRiders)
                .onlineRiders(onlineRiders)
                .availableRiders(availableRiders)
                .totalAppointments(totalAppointments)
                .todayAppointments(todayAppointments)
                .totalPickupRequests(totalPickupRequests)
                .pendingPickups(pendingPickups)
                .activePickups(activePickups)
                .completedPickups(completedPickups)
                .cancelledPickups(cancelledPickups)
                .build();
    }
}
