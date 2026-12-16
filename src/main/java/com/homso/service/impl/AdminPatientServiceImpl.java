package com.homso.service.impl;

import com.homso.dto.AdminPatientResponseDto;
import com.homso.entity.User;
import com.homso.enums.RoleType;
import com.homso.repository.UserRepository;
import com.homso.service.AdminPatientService;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminPatientServiceImpl
        implements AdminPatientService {

    private final UserRepository userRepository;

    // ==========================================
    // 1. GET ALL PATIENTS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public Page<AdminPatientResponseDto> getAllPatients(
            Pageable pageable) {

        return userRepository
                .findByRole(RoleType.PATIENT, pageable)
                .map(this::mapToResponse);
    }

    // ==========================================
    // 2. GET PATIENT BY ID
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public AdminPatientResponseDto getPatientById(
            Long patientId) {

        User patient = findPatient(patientId);

        return mapToResponse(patient);
    }

    // ==========================================
    // 3. SEARCH PATIENTS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public Page<AdminPatientResponseDto> searchPatients(
            String keyword,
            Pageable pageable) {

        if (keyword == null || keyword.isBlank()) {
            return getAllPatients(pageable);
        }

        String search = keyword.trim();

        return userRepository
                .findByRoleAndNameContainingIgnoreCaseOrRoleAndEmailContainingIgnoreCaseOrRoleAndMobileNumberContaining(
                        RoleType.PATIENT,
                        search,
                        RoleType.PATIENT,
                        search,
                        RoleType.PATIENT,
                        search,
                        pageable
                )
                .map(this::mapToResponse);
    }

    // ==========================================
    // 4. ACTIVATE PATIENT
    // ==========================================

    @Override
    @Transactional
    public AdminPatientResponseDto activatePatient(
            Long patientId) {

        User patient = findPatient(patientId);

        patient.setActive(true);

        User saved = userRepository.save(patient);

        return mapToResponse(saved);
    }

    // ==========================================
    // 5. DEACTIVATE PATIENT
    // ==========================================

    @Override
    @Transactional
    public AdminPatientResponseDto deactivatePatient(
            Long patientId) {

        User patient = findPatient(patientId);

        patient.setActive(false);

        User saved = userRepository.save(patient);

        return mapToResponse(saved);
    }

    // ==========================================
    // 6. FIND PATIENT
    // ==========================================

    private User findPatient(Long patientId) {

        return userRepository
                .findByUserIdAndRole(
                        patientId,
                        RoleType.PATIENT
                )
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Patient not found with ID: "
                                        + patientId
                        )
                );
    }

    // ==========================================
    // 7. ENTITY TO DTO
    // ==========================================

    private AdminPatientResponseDto mapToResponse(
            User patient) {

        return AdminPatientResponseDto.builder()

                .userId(patient.getUserId())

                .name(patient.getName())

                .email(patient.getEmail())

                .mobileNumber(patient.getMobileNumber())

                .role(patient.getRole())

                .active(patient.getActive())

                .build();
    }
}