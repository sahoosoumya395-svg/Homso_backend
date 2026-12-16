package com.homso.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.homso.enums.PaymentMethod;
import com.homso.enums.PaymentStatus;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
    name = "payments",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_payment_pickup",
        columnNames = "pickup_id"
    )
)
@Getter
@Setter
@NoArgsConstructor
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long paymentId;

    @OneToOne(
        fetch = FetchType.LAZY,
        optional = false
    )
    @JoinColumn(
        name = "pickup_id",
        nullable = false,
        unique = true
    )
    private PickupRequest pickup;

    @Column(nullable = false)
    private LocalDateTime startedAt;

    @Column(nullable = false)
    private LocalDateTime endedAt;

    @Column(nullable = false)
    private Long durationMinutes;

    @Column(
        nullable = false,
        precision = 12,
        scale = 2
    )
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status = PaymentStatus.PENDING;

    @Enumerated(EnumType.STRING)
    private PaymentMethod method;

    @Column(unique = true)
    private String gatewayOrderId;

    @Column(unique = true)
    private String gatewayPaymentId;

    private LocalDateTime paidAt;

    private LocalDateTime createdAt;

    @PrePersist
    void init() {

        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}