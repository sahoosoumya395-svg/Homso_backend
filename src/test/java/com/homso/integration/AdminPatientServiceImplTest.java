package com.homso.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import com.homso.dto.AdminPatientResponseDto;
import com.homso.entity.User;
import com.homso.enums.RoleType;
import com.homso.repository.UserRepository;
import com.homso.service.impl.AdminPatientServiceImpl;

@ExtendWith(MockitoExtension.class)
class AdminPatientServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AdminPatientServiceImpl adminPatientService;

    private User patient;
    private Pageable pageable;

    @BeforeEach
    void setUp() {

        patient = new User();

        patient.setUserId(5L);
        patient.setName("Rahul Kumar");
        patient.setEmail("rahul@example.com");
        patient.setMobileNumber("9876543210");
        patient.setRole(RoleType.PATIENT);
        patient.setActive(true);

        pageable = PageRequest.of(
                0,
                10,
                Sort.by("userId").descending()
        );
    }

    // ==========================================
    // TEST 1: GET ALL PATIENTS
    // ==========================================

    @Test
    void shouldGetAllPatients() {

        Page<User> patientPage = new PageImpl<>(
                List.of(patient),
                pageable,
                1
        );

        when(userRepository.findByRole(
                RoleType.PATIENT,
                pageable
        )).thenReturn(patientPage);

        Page<AdminPatientResponseDto> result =
                adminPatientService.getAllPatients(pageable);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());

        assertEquals(
                5L,
                result.getContent().get(0).getUserId()
        );

        verify(userRepository).findByRole(
                RoleType.PATIENT,
                pageable
        );
    }

    // ==========================================
    // TEST 2: GET PATIENT BY ID
    // ==========================================

    @Test
    void shouldGetPatientById() {

        when(userRepository.findByUserIdAndRole(
                5L,
                RoleType.PATIENT
        )).thenReturn(Optional.of(patient));

        AdminPatientResponseDto result =
                adminPatientService.getPatientById(5L);

        assertNotNull(result);

        assertEquals(5L, result.getUserId());
        assertEquals("Rahul Kumar", result.getName());
        assertEquals("rahul@example.com", result.getEmail());
        assertEquals(RoleType.PATIENT, result.getRole());
    }

    // ==========================================
    // TEST 3: SEARCH PATIENT BY NAME
    // ==========================================

    @Test
    void shouldSearchPatientByName() {

        when(userRepository
                .findByRoleAndNameContainingIgnoreCaseOrRoleAndEmailContainingIgnoreCaseOrRoleAndMobileNumberContaining(
                        RoleType.PATIENT,
                        "Rahul",
                        RoleType.PATIENT,
                        "Rahul",
                        RoleType.PATIENT,
                        "Rahul",
                        pageable
                ))
                .thenReturn(new PageImpl<>(List.of(patient)));

        Page<AdminPatientResponseDto> result =
                adminPatientService.searchPatients(
                        "Rahul",
                        pageable
                );

        assertEquals(1, result.getTotalElements());
        assertEquals("Rahul Kumar",
                result.getContent().get(0).getName());
    }

    // ==========================================
    // TEST 4: SEARCH PATIENT BY EMAIL
    // ==========================================

    @Test
    void shouldSearchPatientByEmail() {

        String keyword = "rahul@example.com";

        when(userRepository
                .findByRoleAndNameContainingIgnoreCaseOrRoleAndEmailContainingIgnoreCaseOrRoleAndMobileNumberContaining(
                        RoleType.PATIENT,
                        keyword,
                        RoleType.PATIENT,
                        keyword,
                        RoleType.PATIENT,
                        keyword,
                        pageable
                ))
                .thenReturn(new PageImpl<>(List.of(patient)));

        Page<AdminPatientResponseDto> result =
                adminPatientService.searchPatients(
                        keyword,
                        pageable
                );

        assertEquals(1, result.getTotalElements());
        assertEquals("rahul@example.com",
                result.getContent().get(0).getEmail());
    }

    // ==========================================
    // TEST 5: SEARCH PATIENT BY MOBILE
    // ==========================================

    @Test
    void shouldSearchPatientByMobileNumber() {

        String keyword = "98765";

        when(userRepository
                .findByRoleAndNameContainingIgnoreCaseOrRoleAndEmailContainingIgnoreCaseOrRoleAndMobileNumberContaining(
                        RoleType.PATIENT,
                        keyword,
                        RoleType.PATIENT,
                        keyword,
                        RoleType.PATIENT,
                        keyword,
                        pageable
                ))
                .thenReturn(new PageImpl<>(List.of(patient)));

        Page<AdminPatientResponseDto> result =
                adminPatientService.searchPatients(
                        keyword,
                        pageable
                );

        assertEquals(1, result.getTotalElements());
        assertEquals("9876543210",
                result.getContent().get(0).getMobileNumber());
    }

    // ==========================================
    // TEST 6: BLANK KEYWORD
    // ==========================================

    @Test
    void shouldReturnAllPatientsForBlankKeyword() {

        when(userRepository.findByRole(
                RoleType.PATIENT,
                pageable
        )).thenReturn(new PageImpl<>(List.of(patient)));

        Page<AdminPatientResponseDto> result =
                adminPatientService.searchPatients(
                        "   ",
                        pageable
                );

        assertEquals(1, result.getTotalElements());

        verify(userRepository).findByRole(
                RoleType.PATIENT,
                pageable
        );
    }

    // ==========================================
    // TEST 7: NULL KEYWORD
    // ==========================================

    @Test
    void shouldReturnAllPatientsForNullKeyword() {

        when(userRepository.findByRole(
                RoleType.PATIENT,
                pageable
        )).thenReturn(new PageImpl<>(List.of(patient)));

        Page<AdminPatientResponseDto> result =
                adminPatientService.searchPatients(
                        null,
                        pageable
                );

        assertEquals(1, result.getTotalElements());

        verify(userRepository).findByRole(
                RoleType.PATIENT,
                pageable
        );
    }

    // ==========================================
    // TEST 8: ACTIVATE PATIENT
    // ==========================================

    @Test
    void shouldActivatePatient() {

        patient.setActive(false);

        when(userRepository.findByUserIdAndRole(
                5L,
                RoleType.PATIENT
        )).thenReturn(Optional.of(patient));

        when(userRepository.save(patient))
                .thenReturn(patient);

        AdminPatientResponseDto result =
                adminPatientService.activatePatient(5L);

        assertNotNull(result);
        assertTrue(result.getActive());

        verify(userRepository).save(patient);
    }

    // ==========================================
    // TEST 9: DEACTIVATE PATIENT
    // ==========================================

    @Test
    void shouldDeactivatePatient() {

        when(userRepository.findByUserIdAndRole(
                5L,
                RoleType.PATIENT
        )).thenReturn(Optional.of(patient));

        when(userRepository.save(patient))
                .thenReturn(patient);

        AdminPatientResponseDto result =
                adminPatientService.deactivatePatient(5L);

        assertNotNull(result);
        assertFalse(result.getActive());

        verify(userRepository).save(patient);
    }

    // ==========================================
    // TEST 10: PATIENT NOT FOUND
    // ==========================================

    @Test
    void shouldThrowExceptionWhenPatientNotFound() {

        when(userRepository.findByUserIdAndRole(
                999L,
                RoleType.PATIENT
        )).thenReturn(Optional.empty());

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> adminPatientService
                                .getPatientById(999L)
                );

        assertEquals(
                "Patient not found with ID: 999",
                exception.getMessage()
        );
    }

    // ==========================================
    // TEST 11: ACTIVATE NONEXISTENT PATIENT
    // ==========================================

    @Test
    void shouldRejectActivationForNonexistentPatient() {

        when(userRepository.findByUserIdAndRole(
                999L,
                RoleType.PATIENT
        )).thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> adminPatientService
                        .activatePatient(999L)
        );

        verify(userRepository, never()).save(any());
    }

    // ==========================================
    // TEST 12: DEACTIVATE NONEXISTENT PATIENT
    // ==========================================

    @Test
    void shouldRejectDeactivationForNonexistentPatient() {

        when(userRepository.findByUserIdAndRole(
                999L,
                RoleType.PATIENT
        )).thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> adminPatientService
                        .deactivatePatient(999L)
        );

        verify(userRepository, never()).save(any());
    }
}