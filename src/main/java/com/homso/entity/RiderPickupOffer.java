
package com.homso.entity;

import java.time.LocalDateTime;

import com.homso.enums.RiderOfferStatus;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
	    name = "rider_pickup_offers",
	    uniqueConstraints = {
	        @UniqueConstraint(
	            name = "uk_pickup_rider_offer",
	            columnNames = {
	                "pickup_request_id",
	                "rider_id"
	            }
	        )
	    },
	    indexes = {
	        @Index(
	            name = "idx_offer_status_expiry",
	            columnList = "status, expires_at"
	        )
	    }
	)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RiderPickupOffer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long offerId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pickup_request_id", nullable = false)
    private PickupRequest pickupRequest;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rider_id", nullable = false)
    private Rider rider;

    @Column(nullable = false)
    private Double distanceKm;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private RiderOfferStatus status = RiderOfferStatus.PENDING;

    @Column(nullable = false)
    private LocalDateTime offeredAt;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    private LocalDateTime respondedAt;

    @PrePersist
    public void prePersist() {

        if (offeredAt == null) {
            offeredAt = LocalDateTime.now();
        }

        if (status == null) {
            status = RiderOfferStatus.PENDING;
        }
    }
}
