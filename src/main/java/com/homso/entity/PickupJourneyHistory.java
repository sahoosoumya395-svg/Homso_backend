package com.homso.entity;

import java.time.LocalDateTime;

import com.homso.enums.PickupJourneyStatus;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
    name = "pickup_journey_history",
    indexes = {
        @Index(
            name = "idx_journey_pickup",
            columnList = "pickup_request_id"
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PickupJourneyHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long historyId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "pickup_request_id",
        nullable = false
    )
    private PickupRequest pickupRequest;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private PickupJourneyStatus journeyStatus;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @Column(length = 500)
    private String remarks;
}