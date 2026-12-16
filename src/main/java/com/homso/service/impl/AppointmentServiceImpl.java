
package com.homso.service.impl;

import com.homso.dto.AppointmentRequestDto;
import com.homso.dto.AppointmentResponseDto;

import com.homso.entity.Appointment;
import com.homso.entity.Doctor;
import com.homso.entity.DoctorAvailability;
import com.homso.entity.User;

import com.homso.enums.AppointmentStatus;
import com.homso.enums.RoleType;

import com.homso.repository.AppointmentRepository;
import com.homso.repository.DoctorAvailabilityRepository;
import com.homso.repository.DoctorRepository;
import com.homso.repository.UserRepository;

import com.homso.service.AppointmentService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AppointmentServiceImpl
        implements AppointmentService {

    private static final int APPOINTMENT_DURATION_MINUTES = 30;

    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final DoctorAvailabilityRepository availabilityRepository;
    private final UserRepository userRepository;

    // BOOK APPOINTMENT
    @Override
    @Transactional
    public AppointmentResponseDto bookAppointment(
            AppointmentRequestDto request) {

        User patient = userRepository.findById(
                request.getPatientId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Patient not found"));

        if (patient.getRole() != RoleType.PATIENT) {
            throw new IllegalArgumentException(
                    "Selected user is not a patient");
        }

        if (!Boolean.TRUE.equals(patient.getActive())) {
            throw new IllegalArgumentException(
                    "Patient account is inactive");
        }

        Doctor doctor = doctorRepository.findById(
                request.getDoctorId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Doctor not found"));

        if (!Boolean.TRUE.equals(doctor.getActive())) {
            throw new IllegalArgumentException(
                    "Doctor is inactive");
        }

        LocalDate date = request.getAppointmentDate();
        LocalTime startTime = request.getAppointmentTime();

        if (date == null || startTime == null) {
            throw new IllegalArgumentException(
                    "Appointment date and time are required");
        }

        LocalDateTime appointmentStart =
                LocalDateTime.of(date, startTime);

        if (!appointmentStart.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "Appointment must be in the future");
        }

        LocalDateTime appointmentEnd =
                appointmentStart.plusMinutes(
                        APPOINTMENT_DURATION_MINUTES);

        if (!appointmentEnd.toLocalDate().equals(date)) {
            throw new IllegalArgumentException(
                    "Appointment cannot cross midnight");
        }

        LocalTime endTime = appointmentEnd.toLocalTime();

        // Lock the doctor before checking availability
        // and existing bookings.
        doctorRepository.lockByDoctorId(doctor.getDoctorId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Doctor not found"));

        // Verify the entire slot fits in availability.
        List<DoctorAvailability> schedules =
                availabilityRepository
                        .findByDoctorDoctorIdAndAvailableDateAndActiveTrue(
                                doctor.getDoctorId(), date);

        boolean available = schedules.stream()
                .anyMatch(schedule ->
                        !startTime.isBefore(schedule.getStartTime())
                        && !endTime.isAfter(schedule.getEndTime()));

        if (!available) {
            throw new IllegalArgumentException(
                    "Doctor is not available for the selected time");
        }

        // Find BOOKED appointments on the same date.
        List<Appointment> bookedAppointments =
                appointmentRepository
                        .findByDoctorDoctorIdAndAppointmentDate(
                                doctor.getDoctorId(), date);

        boolean overlapping = bookedAppointments.stream()
                .filter(a -> a.getStatus() == AppointmentStatus.BOOKED)
                .anyMatch(a -> {
                    LocalTime existingStart =
                            a.getAppointmentTime();

                    LocalTime existingEnd =
                            existingStart.plusMinutes(
                                    APPOINTMENT_DURATION_MINUTES);

                    return startTime.isBefore(existingEnd)
                            && endTime.isAfter(existingStart);
                });

        if (overlapping) {
            throw new IllegalArgumentException(
                    "Doctor already has an appointment at this time");
        }

        Appointment appointment = Appointment.builder()
                .patient(patient)
                .doctor(doctor)
                .appointmentDate(date)
                .appointmentTime(startTime)
                .reason(request.getReason().trim())
                .status(AppointmentStatus.BOOKED)
                .build();

        Appointment saved =
                appointmentRepository.saveAndFlush(appointment);

        return mapToResponse(saved);
    }

    // GET APPOINTMENT BY ID
    @Override
    @Transactional(readOnly = true)
    public AppointmentResponseDto getAppointmentById(
            Long appointmentId) {

        return mapToResponse(findAppointment(appointmentId));
    }

    // GET ALL APPOINTMENTS
    @Override
    @Transactional(readOnly = true)
    public List<AppointmentResponseDto> getAllAppointments() {

        return appointmentRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // GET APPOINTMENTS BY PATIENT
    @Override
    @Transactional(readOnly = true)
    public List<AppointmentResponseDto> getAppointmentsByPatient(
            Long patientId) {

        return appointmentRepository
                .findByPatientUserId(patientId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // GET APPOINTMENTS BY DOCTOR
    @Override
    @Transactional(readOnly = true)
    public List<AppointmentResponseDto> getAppointmentsByDoctor(
            Long doctorId) {

        return appointmentRepository
                .findByDoctorDoctorId(doctorId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // CANCEL APPOINTMENT
    @Override
    @Transactional
    public AppointmentResponseDto cancelAppointment(
            Long appointmentId) {

        Appointment appointment =
                findAppointment(appointmentId);

        if (appointment.getStatus() != AppointmentStatus.BOOKED) {
            throw new IllegalArgumentException(
                    "Only booked appointments can be cancelled");
        }

        appointment.setStatus(AppointmentStatus.CANCELLED);

        return mapToResponse(
                appointmentRepository.saveAndFlush(appointment));
    }

    // COMPLETE APPOINTMENT
    @Override
    @Transactional
    public AppointmentResponseDto completeAppointment(
            Long appointmentId) {

        Appointment appointment =
                findAppointment(appointmentId);

        if (appointment.getStatus() != AppointmentStatus.BOOKED) {
            throw new IllegalArgumentException(
                    "Only booked appointments can be completed");
        }

        appointment.setStatus(AppointmentStatus.COMPLETED);

        return mapToResponse(
                appointmentRepository.saveAndFlush(appointment));
    }

    // FIND APPOINTMENT
    private Appointment findAppointment(Long appointmentId) {

        return appointmentRepository.findById(appointmentId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Appointment not found with ID: "
                                        + appointmentId));
    }

    // ENTITY TO RESPONSE DTO
    private AppointmentResponseDto mapToResponse(
            Appointment appointment) {

        User patient = appointment.getPatient();
        Doctor doctor = appointment.getDoctor();

        return AppointmentResponseDto.builder()
                .appointmentId(appointment.getAppointmentId())
                .patientId(patient.getUserId())
                .patientName(patient.getName())
                .doctorId(doctor.getDoctorId())
                .doctorName(doctor.getDoctorName())
                .specialization(doctor.getSpecialization())
                .appointmentDate(appointment.getAppointmentDate())
                .appointmentTime(appointment.getAppointmentTime())
                .reason(appointment.getReason())
                .status(appointment.getStatus())
                .createdAt(appointment.getCreatedAt())
                .updatedAt(appointment.getUpdatedAt())
                .build();
    }
}
