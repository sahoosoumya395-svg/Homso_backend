package com.homso.repository;

import com.homso.entity.PickupRequest;
import com.homso.enums.PickupRequestStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;


@Repository
public interface PickupRequestRepository
        extends JpaRepository<PickupRequest, Long> {

    // ==========================================
    // EXISTING METHODS
    // ==========================================

    long countByRiderRiderId(Long riderId);

    long countByRiderRiderIdAndStatus(
            Long riderId,
            PickupRequestStatus status);

    Optional<PickupRequest> findByAppointmentAppointmentId(
            Long appointmentId);

    boolean existsByAppointmentAppointmentId(
            Long appointmentId);

    List<PickupRequest> findByPatientUserId(
            Long patientId);

    List<PickupRequest> findByRiderRiderId(
            Long riderId);

    List<PickupRequest> findByStatus(
            PickupRequestStatus status);

    List<PickupRequest> findByRiderRiderIdAndStatus(
            Long riderId,
            PickupRequestStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT p FROM PickupRequest p
        WHERE p.pickupRequestId = :pickupRequestId
    """)
    Optional<PickupRequest> lockByPickupRequestId(
            @Param("pickupRequestId") Long pickupRequestId);

    boolean existsByRiderRiderIdAndStatus(
            Long riderId,
            PickupRequestStatus status);

    long countByStatus(PickupRequestStatus status);

    // ==========================================
    // NEW ADMIN PICKUP MANAGEMENT METHODS
    // ==========================================

    // Filter pickups by status
    Page<PickupRequest> findByStatus(
            PickupRequestStatus status,
            Pageable pageable);

    // Get pickups assigned to a rider
    Page<PickupRequest> findByRiderRiderId(
            Long riderId,
            Pageable pageable);

    // Get patient pickup history
    Page<PickupRequest> findByPatientUserId(
            Long patientId,
            Pageable pageable);

    // Search by patient or assigned rider
    @Query(
        value = """
            SELECT p FROM PickupRequest p
            LEFT JOIN p.rider r
            LEFT JOIN r.user ru
            JOIN p.patient patient
            WHERE
                LOWER(patient.name)
                    LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(patient.email)
                    LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR patient.mobileNumber
                    LIKE CONCAT('%', :keyword, '%')
                OR LOWER(ru.name)
                    LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(p.pickupAddress)
                    LIKE LOWER(CONCAT('%', :keyword, '%'))
            """,
        countQuery = """
            SELECT COUNT(p) FROM PickupRequest p
            LEFT JOIN p.rider r
            LEFT JOIN r.user ru
            JOIN p.patient patient
            WHERE
                LOWER(patient.name)
                    LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(patient.email)
                    LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR patient.mobileNumber
                    LIKE CONCAT('%', :keyword, '%')
                OR LOWER(ru.name)
                    LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(p.pickupAddress)
                    LIKE LOWER(CONCAT('%', :keyword, '%'))
            """
    )
    Page<PickupRequest> searchPickups(
            @Param("keyword") String keyword,
            Pageable pageable);
    
 // ==========================================
 // ADMIN REPORT METHODS
 // ==========================================

 List<PickupRequest> findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
         LocalDateTime startDateTime,
         LocalDateTime endDateTime);

 List<PickupRequest> findByRiderRiderIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
         Long riderId,
         LocalDateTime startDateTime,
         LocalDateTime endDateTime);
    
    
}