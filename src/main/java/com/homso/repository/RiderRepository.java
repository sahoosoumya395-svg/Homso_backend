package com.homso.repository;

import com.homso.entity.Rider;
import com.homso.enums.RiderStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

@Repository
public interface RiderRepository
        extends JpaRepository<Rider, Long> {

    // ==========================================
    // EXISTING METHODS
    // ==========================================

    Optional<Rider> findByUserUserId(Long userId);

    boolean existsByUserUserId(Long userId);

    boolean existsByVehicleNumber(String vehicleNumber);

    boolean existsByDrivingLicenseNumber(
            String drivingLicenseNumber);

    List<Rider> findByActiveTrue();

    List<Rider> findByStatusAndActiveTrue(
            RiderStatus status);

    List<Rider> findByAreaAreaIdAndActiveTrue(
            Long areaId);

    List<Rider> findByAreaAreaIdAndStatusAndActiveTrue(
            Long areaId,
            RiderStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT r FROM Rider r
        WHERE r.riderId = :riderId
    """)
    Optional<Rider> lockByRiderId(
            @Param("riderId") Long riderId);

    long countByStatusAndActiveTrue(
            RiderStatus status);

    // ==========================================
    // ADMIN RIDER MANAGEMENT
    // ==========================================

    @Query(
        value = """
            SELECT r FROM Rider r
            JOIN r.user u
            WHERE
                LOWER(u.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR u.mobileNumber LIKE CONCAT('%', :keyword, '%')
                OR LOWER(r.vehicleNumber) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(r.vehicleType) LIKE LOWER(CONCAT('%', :keyword, '%'))
            """,
        countQuery = """
            SELECT COUNT(r) FROM Rider r
            JOIN r.user u
            WHERE
                LOWER(u.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR u.mobileNumber LIKE CONCAT('%', :keyword, '%')
                OR LOWER(r.vehicleNumber) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(r.vehicleType) LIKE LOWER(CONCAT('%', :keyword, '%'))
            """
    )
    Page<Rider> searchRiders(
            @Param("keyword") String keyword,
            Pageable pageable);
}