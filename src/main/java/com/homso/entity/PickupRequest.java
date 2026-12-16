
package com.homso.entity;

import com.homso.enums.PickupRequestStatus;
import com.homso.enums.PickupJourneyStatus;

import jakarta.persistence.*;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "pickup_requests",
    indexes = {
        @Index(
            name = "idx_pickup_status",
            columnList = "status"
        ),
        @Index(
            name = "idx_pickup_appointment",
            columnList = "appointment_id"
        )
    },
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_pickup_appointment",
            columnNames = "appointment_id"
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PickupRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long pickupRequestId;

    // Appointment for which pickup is requested
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "appointment_id",
        nullable = false,
        unique = true
    )
    private Appointment appointment;

    // Patient requesting pickup
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "patient_id",
        nullable = false
    )
    private User patient;

    // Assigned rider (null until accepted)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rider_id")
    private Rider rider;

    @Column(nullable = false)
    private Double pickupLatitude;

    @Column(nullable = false)
    private Double pickupLongitude;

    @Column(nullable = false, length = 500)
    private String pickupAddress;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private PickupRequestStatus status =
            PickupRequestStatus.PENDING;

    private LocalDateTime acceptedAt;

    private LocalDateTime completedAt;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    public void onCreate() {

        LocalDateTime now = LocalDateTime.now();

        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    public void onUpdate() {

        updatedAt = LocalDateTime.now();
    }
    
    
 // ==========================================
 // JOURNEY TRACKING
 // ==========================================

 @Enumerated(EnumType.STRING)
 @Column(name = "journey_status", length = 50)
 private PickupJourneyStatus journeyStatus;

 @Column(name = "journey_updated_at")
 private LocalDateTime journeyUpdatedAt;
    
    
    
    
    
}
