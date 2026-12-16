package com.homso.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.time.LocalTime;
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

import com.homso.dto.AdminAppointmentResponseDto;
import com.homso.entity.Appointment;
import com.homso.entity.Doctor;
import com.homso.entity.User;
import com.homso.enums.AppointmentStatus;
import com.homso.repository.AppointmentRepository;
import com.homso.service.impl.AdminAppointmentServiceImpl;

@ExtendWith(MockitoExtension.class)
class AdminAppointmentServiceImplTest {

    @Mock
    private AppointmentRepository appointmentRepository;

    @InjectMocks
    private AdminAppointmentServiceImpl adminAppointmentService;

    private Appointment appointment;
    private User patient;
    private Doctor doctor;
    private Pageable pageable;

    // ==========================================
    // SETUP TEST DATA
    // ==========================================

    @BeforeEach
    void setUp() {

        // PATIENT
        patient = mock(User.class);

        lenient().when(patient.getUserId())
                .thenReturn(5L);

        lenient().when(patient.getName())
                .thenReturn("Rahul Kumar");

        lenient().when(patient.getEmail())
                .thenReturn("rahul@example.com");

        lenient().when(patient.getMobileNumber())
                .thenReturn("9876543210");

        // DOCTOR
        doctor = mock(Doctor.class);

        lenient().when(doctor.getDoctorId())
                .thenReturn(3L);

        // APPOINTMENT
        appointment = mock(Appointment.class);

        lenient().when(appointment.getAppointmentId())
                .thenReturn(10L);

        lenient().when(appointment.getPatient())
                .thenReturn(patient);

        lenient().when(appointment.getDoctor())
                .thenReturn(doctor);

        lenient().when(appointment.getAppointmentDate())
                .thenReturn(LocalDate.of(2026, 12, 10));

        lenient().when(appointment.getAppointmentTime())
                .thenReturn(LocalTime.of(10, 30));

        lenient().when(appointment.getReason())
                .thenReturn("General consultation");

        // PAGINATION
        pageable = PageRequest.of(
                0,
                10,
                Sort.by("appointmentId").descending()
        );
    }

    // ==========================================
    // TEST 1: GET ALL APPOINTMENTS
    // ==========================================

    @Test
    void shouldGetAllAppointments() {

        Page<Appointment> appointmentPage =
                new PageImpl<>(
                        List.of(appointment),
                        pageable,
                        1
                );

        when(appointmentRepository.findAll(pageable))
                .thenReturn(appointmentPage);

        Page<AdminAppointmentResponseDto> result =
                adminAppointmentService
                        .getAllAppointments(pageable);

        assertNotNull(result);

        assertEquals(1, result.getTotalElements());

        assertEquals(
                10L,
                result.getContent()
                        .get(0)
                        .getAppointmentId()
        );

        verify(appointmentRepository)
                .findAll(pageable);
    }

    // ==========================================
    // TEST 2: GET APPOINTMENT BY ID
    // ==========================================

    @Test
    void shouldGetAppointmentById() {

        when(appointmentRepository.findById(10L))
                .thenReturn(Optional.of(appointment));

        AdminAppointmentResponseDto result =
                adminAppointmentService
                        .getAppointmentById(10L);

        assertNotNull(result);

        assertEquals(10L, result.getAppointmentId());

        assertEquals(5L, result.getPatientId());

        assertEquals(3L, result.getDoctorId());

        assertEquals(
                "Rahul Kumar",
                result.getPatientName()
        );

        verify(appointmentRepository)
                .findById(10L);
    }

    // ==========================================
    // TEST 3: SEARCH APPOINTMENTS
    // ==========================================

    @Test
    void shouldSearchAppointmentsByKeyword() {

        when(appointmentRepository.searchAppointments(
                "Rahul",
                pageable
        )).thenReturn(
                new PageImpl<>(
                        List.of(appointment)
                )
        );

        Page<AdminAppointmentResponseDto> result =
                adminAppointmentService
                        .searchAppointments(
                                "  Rahul  ",
                                pageable
                        );

        assertNotNull(result);

        assertEquals(1, result.getTotalElements());

        verify(appointmentRepository)
                .searchAppointments(
                        "Rahul",
                        pageable
                );
    }

    // ==========================================
    // TEST 4: BLANK SEARCH
    // ==========================================

    @Test
    void shouldReturnAllAppointmentsForBlankKeyword() {

        when(appointmentRepository.findAll(pageable))
                .thenReturn(
                        new PageImpl<>(
                                List.of(appointment)
                        )
                );

        Page<AdminAppointmentResponseDto> result =
                adminAppointmentService
                        .searchAppointments(
                                "   ",
                                pageable
                        );

        assertNotNull(result);

        assertEquals(1, result.getTotalElements());

        verify(appointmentRepository)
                .findAll(pageable);

        verify(appointmentRepository, never())
                .searchAppointments(
                        anyString(),
                        any()
                );
    }

    // ==========================================
    // TEST 5: NULL SEARCH
    // ==========================================

    @Test
    void shouldReturnAllAppointmentsForNullKeyword() {

        when(appointmentRepository.findAll(pageable))
                .thenReturn(
                        new PageImpl<>(
                                List.of(appointment)
                        )
                );

        Page<AdminAppointmentResponseDto> result =
                adminAppointmentService
                        .searchAppointments(
                                null,
                                pageable
                        );

        assertNotNull(result);

        assertEquals(1, result.getTotalElements());

        verify(appointmentRepository)
                .findAll(pageable);
    }

    // ==========================================
    // TEST 6: FILTER BY STATUS
    // ==========================================

    @Test
    void shouldFilterAppointmentsByStatus() {

        // Uses an existing enum value.
        AppointmentStatus status =
                AppointmentStatus.values()[0];

        when(appointmentRepository.findByStatus(
                status,
                pageable
        )).thenReturn(
                new PageImpl<>(
                        List.of(appointment)
                )
        );

        Page<AdminAppointmentResponseDto> result =
                adminAppointmentService
                        .getAppointmentsByStatus(
                                status,
                                pageable
                        );

        assertNotNull(result);

        assertEquals(1, result.getTotalElements());

        verify(appointmentRepository)
                .findByStatus(
                        status,
                        pageable
                );
    }

    // ==========================================
    // TEST 7: FILTER BY DATE
    // ==========================================

    @Test
    void shouldFilterAppointmentsByDate() {

        LocalDate date =
                LocalDate.of(2026, 12, 10);

        when(appointmentRepository.findByAppointmentDate(
                date,
                pageable
        )).thenReturn(
                new PageImpl<>(
                        List.of(appointment)
                )
        );

        Page<AdminAppointmentResponseDto> result =
                adminAppointmentService
                        .getAppointmentsByDate(
                                date,
                                pageable
                        );

        assertNotNull(result);

        assertEquals(1, result.getTotalElements());

        verify(appointmentRepository)
                .findByAppointmentDate(
                        date,
                        pageable
                );
    }

    // ==========================================
    // TEST 8: PAGINATION AND SORTING
    // ==========================================

    @Test
    void shouldSupportPagination() {

        Pageable customPageable =
                PageRequest.of(
                        1,
                        5,
                        Sort.by("appointmentDate")
                                .descending()
                );

        when(appointmentRepository.findAll(customPageable))
                .thenReturn(
                        new PageImpl<>(
                                List.of(appointment),
                                customPageable,
                                10
                        )
                );

        Page<AdminAppointmentResponseDto> result =
                adminAppointmentService
                        .getAllAppointments(customPageable);

        assertNotNull(result);

        assertEquals(1, result.getNumber());

        assertEquals(5, result.getSize());

        assertEquals(10, result.getTotalElements());

        verify(appointmentRepository)
                .findAll(customPageable);
    }

    // ==========================================
    // TEST 9: APPOINTMENT NOT FOUND
    // ==========================================

    @Test
    void shouldThrowExceptionWhenAppointmentNotFound() {

        when(appointmentRepository.findById(999L))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> adminAppointmentService
                                .getAppointmentById(999L)
                );

        assertEquals(
                "Appointment not found with ID: 999",
                exception.getMessage()
        );

        verify(appointmentRepository)
                .findById(999L);
    }

    // ==========================================
    // TEST 10: EMPTY APPOINTMENT LIST
    // ==========================================

    @Test
    void shouldReturnEmptyPageWhenNoAppointmentsExist() {

        when(appointmentRepository.findAll(pageable))
                .thenReturn(
                        Page.empty(pageable)
                );

        Page<AdminAppointmentResponseDto> result =
                adminAppointmentService
                        .getAllAppointments(pageable);

        assertNotNull(result);

        assertTrue(result.isEmpty());

        assertEquals(0, result.getTotalElements());

        verify(appointmentRepository)
                .findAll(pageable);
    }

    // ==========================================
    // TEST 11: COMPLETE DTO MAPPING
    // ==========================================

    @Test
    void shouldMapAppointmentToDtoCorrectly() {

        when(appointmentRepository.findById(10L))
                .thenReturn(Optional.of(appointment));

        AdminAppointmentResponseDto result =
                adminAppointmentService
                        .getAppointmentById(10L);

        assertNotNull(result);

        assertAll(
                () -> assertEquals(
                        10L,
                        result.getAppointmentId()
                ),

                () -> assertEquals(
                        5L,
                        result.getPatientId()
                ),

                () -> assertEquals(
                        "Rahul Kumar",
                        result.getPatientName()
                ),

                () -> assertEquals(
                        "rahul@example.com",
                        result.getPatientEmail()
                ),

                () -> assertEquals(
                        "9876543210",
                        result.getPatientMobileNumber()
                ),

                () -> assertEquals(
                        3L,
                        result.getDoctorId()
                ),

                () -> assertEquals(
                        LocalDate.of(2026, 12, 10),
                        result.getAppointmentDate()
                ),

                () -> assertEquals(
                        LocalTime.of(10, 30),
                        result.getAppointmentTime()
                ),

                () -> assertEquals(
                        "General consultation",
                        result.getReason()
                )
        );
    }

    // ==========================================
    // TEST 12: VERIFY REPOSITORY INTERACTION
    // ==========================================

    @Test
    void shouldCallRepositoryOnceWhenGettingAppointment() {

        when(appointmentRepository.findById(10L))
                .thenReturn(Optional.of(appointment));

        adminAppointmentService
                .getAppointmentById(10L);

        verify(appointmentRepository, times(1))
                .findById(10L);

        verifyNoMoreInteractions(
                appointmentRepository
        );
    }

}