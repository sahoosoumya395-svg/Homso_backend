
package com.homso.entity;

import com.homso.enums.RiderStatus;

import jakarta.persistence.*;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "riders",
    indexes = {
        @Index(
            name = "idx_rider_status",
            columnList = "status"
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Rider {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long riderId;

    // Rider login account
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "user_id",
        nullable = false,
        unique = true
    )
    private User user;

    // Rider service area
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "area_id",
        nullable = false
    )
    private Area area;

    @Column(nullable = false, unique = true, length = 30)
    private String vehicleNumber;

    @Column(nullable = false, length = 50)
    private String vehicleType;

    @Column(nullable = false, unique = true, length = 50)
    private String drivingLicenseNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private RiderStatus status = RiderStatus.OFFLINE;

    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;

    // Optional current rider coordinates
    private Double currentLatitude;

    private Double currentLongitude;

    private LocalDateTime lastLocationUpdatedAt;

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
}
