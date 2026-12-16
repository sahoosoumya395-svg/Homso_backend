
package com.homso.controller;

import com.homso.dto.AppointmentRequestDto;
import com.homso.dto.AppointmentResponseDto;
import com.homso.entity.User;
import com.homso.enums.RoleType;
import com.homso.repository.UserRepository;
import com.homso.service.AppointmentService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/appointments")
@RequiredArgsConstructor
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final UserRepository userRepository;

    // PATIENT: Book own appointment
    // ADMIN: Book on behalf of a patient
    @PostMapping
    @PreAuthorize("hasAnyRole('PATIENT', 'ADMIN')")
    public ResponseEntity<AppointmentResponseDto> bookAppointment(
            @Valid @RequestBody AppointmentRequestDto request,
            Authentication authentication) {

        User currentUser = getCurrentUser(authentication);

        if (currentUser.getRole() != RoleType.ADMIN
                && !currentUser.getUserId()
                    .equals(request.getPatientId())) {
            throw new AccessDeniedException(
                    "You can only book your own appointments");
        }

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(appointmentService.bookAppointment(request));
    }

    // ADMIN or appointment owner
    @GetMapping("/{appointmentId}")
    @PreAuthorize("hasAnyRole('PATIENT', 'ADMIN')")
    public ResponseEntity<AppointmentResponseDto> getAppointmentById(
            @PathVariable Long appointmentId,
            Authentication authentication) {

        AppointmentResponseDto response =
                appointmentService.getAppointmentById(appointmentId);

        checkPatientAccess(
                authentication, response.getPatientId());

        return ResponseEntity.ok(response);
    }

    // ADMIN: Get all appointments
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AppointmentResponseDto>>
            getAllAppointments() {

        return ResponseEntity.ok(
                appointmentService.getAllAppointments());
    }

    // ADMIN or patient owner
    @GetMapping("/patient/{patientId}")
    @PreAuthorize("hasAnyRole('PATIENT', 'ADMIN')")
    public ResponseEntity<List<AppointmentResponseDto>>
            getAppointmentsByPatient(
                    @PathVariable Long patientId,
                    Authentication authentication) {

        checkPatientAccess(authentication, patientId);

        return ResponseEntity.ok(
                appointmentService.getAppointmentsByPatient(patientId));
    }

    // ADMIN: Get appointments by doctor
    @GetMapping("/doctor/{doctorId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AppointmentResponseDto>>
            getAppointmentsByDoctor(@PathVariable Long doctorId) {

        return ResponseEntity.ok(
                appointmentService.getAppointmentsByDoctor(doctorId));
    }

    // ADMIN or appointment owner: Cancel
    @PatchMapping("/{appointmentId}/cancel")
    @PreAuthorize("hasAnyRole('PATIENT', 'ADMIN')")
    public ResponseEntity<AppointmentResponseDto> cancelAppointment(
            @PathVariable Long appointmentId,
            Authentication authentication) {

        AppointmentResponseDto existing =
                appointmentService.getAppointmentById(appointmentId);

        checkPatientAccess(
                authentication, existing.getPatientId());

        return ResponseEntity.ok(
                appointmentService.cancelAppointment(appointmentId));
    }

    // ADMIN: Complete appointment
    @PatchMapping("/{appointmentId}/complete")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AppointmentResponseDto> completeAppointment(
            @PathVariable Long appointmentId) {

        return ResponseEntity.ok(
                appointmentService.completeAppointment(appointmentId));
    }

    private void checkPatientAccess(
            Authentication authentication,
            Long patientId) {

        User currentUser = getCurrentUser(authentication);

        if (currentUser.getRole() != RoleType.ADMIN
                && !currentUser.getUserId().equals(patientId)) {
            throw new AccessDeniedException(
                    "You cannot access another patient's appointment");
        }
    }

    private User getCurrentUser(Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()) {
            throw new AccessDeniedException(
                    "Authentication is required");
        }

        String email = authentication.getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "Authenticated user not found"));
    }
}
