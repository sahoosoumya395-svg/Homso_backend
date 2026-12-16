package com.homso.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.homso.entity.Payment;

import jakarta.persistence.LockModeType;

import java.math.BigDecimal;


import com.homso.enums.PaymentMethod;
import com.homso.enums.PaymentStatus;


public interface PaymentRepository
extends JpaRepository<Payment, Long>,
        JpaSpecificationExecutor<Payment> {

    Optional<Payment> findByPickupPickupRequestId(
            Long pickupId
    );

    List<Payment> findByPickupPatientUserIdOrderByCreatedAtDesc(
            Long patientId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(
        "SELECT p FROM Payment p " +
        "WHERE p.paymentId = :id"
    )
    Optional<Payment> lockById(
            @Param("id") Long id
    );
    
 // ==========================================
 // PHASE 8.1 - ADMIN PAYMENT DASHBOARD
 // ==========================================

 // Count payments by status
 long countByStatus(PaymentStatus status);

 // Calculate total revenue for a status
 @Query("""
     SELECT COALESCE(SUM(p.amount), 0)
     FROM Payment p
     WHERE p.status = :status
     """)
 BigDecimal sumRevenueByStatus(
         @Param("status") PaymentStatus status
 );

 // Calculate revenue by status and method
 @Query("""
     SELECT COALESCE(SUM(p.amount), 0)
     FROM Payment p
     WHERE p.status = :status
       AND p.method = :method
     """)
 BigDecimal sumRevenueByStatusAndMethod(
         @Param("status") PaymentStatus status,
         @Param("method") PaymentMethod method
 );
    
    
    
    
    
    
}