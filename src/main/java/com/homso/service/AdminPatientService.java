package com.homso.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.homso.dto.AdminPatientResponseDto;

public interface AdminPatientService {

    Page<AdminPatientResponseDto> getAllPatients(
            Pageable pageable
    );

    AdminPatientResponseDto getPatientById(
            Long patientId
    );

    Page<AdminPatientResponseDto> searchPatients(
            String keyword,
            Pageable pageable
    );

    AdminPatientResponseDto activatePatient(
            Long patientId
    );

    AdminPatientResponseDto deactivatePatient(
            Long patientId
    );
}