package com.homso.service.impl;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import java.util.List;
import java.util.Map;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.homso.dto.OnlinePaymentVerificationDto;
import com.homso.dto.PaymentResponseDto;

import com.homso.entity.Payment;
import com.homso.entity.PickupJourneyHistory;
import com.homso.entity.PickupRequest;
import com.homso.entity.User;

import com.homso.enums.PaymentMethod;
import com.homso.enums.PaymentStatus;
import com.homso.enums.PickupJourneyStatus;
import com.homso.enums.PickupRequestStatus;
import com.homso.enums.RoleType;

import com.homso.repository.PaymentRepository;
import com.homso.repository.PickupJourneyHistoryRepository;
import com.homso.repository.PickupRequestRepository;
import com.homso.repository.UserRepository;

import com.homso.service.FareCalculationService;
import com.homso.service.PaymentService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository payments;

    private final PickupRequestRepository pickups;

    private final PickupJourneyHistoryRepository histories;

    private final UserRepository users;

    private final FareCalculationService fares;

    private final RazorpayGateway gateway;

    // ==========================================
    // 1. FIND USER
    // ==========================================

    private User user(String email) {

        return users.findByEmail(email)
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "User not found"
                        )
                );
    }

    // ==========================================
    // 2. VERIFY PAYMENT OWNERSHIP
    // ==========================================

    private Payment owned(
            Long pickupId,
            String email) {

        User currentUser = user(email);

        Payment payment = payments
                .findByPickupPickupRequestId(pickupId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Bill not found"
                        )
                );

        Long patientId = payment.getPickup()
                .getPatient()
                .getUserId();

        if (!patientId.equals(currentUser.getUserId())) {

            throw new AccessDeniedException(
                    "You cannot access another patient's bill"
            );
        }

        return payment;
    }

    // ==========================================
    // 3. MAP PAYMENT RESPONSE
    // ==========================================

    private PaymentResponseDto dto(Payment payment) {

        return new PaymentResponseDto(

                payment.getPaymentId(),

                payment.getPickup()
                        .getPickupRequestId(),

                payment.getDurationMinutes(),

                payment.getAmount(),

                payment.getStatus(),

                payment.getMethod(),

                payment.getGatewayOrderId(),

                payment.getPaidAt()
        );
    }

    // ==========================================
    // 4. GET PATIENT BILL
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public PaymentResponseDto getBill(
            Long pickupId,
            String email) {

        return dto(owned(pickupId, email));
    }

    // ==========================================
    // 5. GET PATIENT PAYMENT HISTORY
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<PaymentResponseDto> myBills(
            String email) {

        Long patientId = user(email).getUserId();

        return payments
                .findByPickupPatientUserIdOrderByCreatedAtDesc(
                        patientId
                )
                .stream()
                .map(this::dto)
                .toList();
    }

    // ==========================================
    // 6. GENERATE FINAL BILL
    // ==========================================

    @Override
    @Transactional
    public void generateBill(Long pickupId) {

        // Prevent duplicate bills
        if (payments.findByPickupPickupRequestId(pickupId)
                .isPresent()) {

            return;
        }

        PickupRequest pickup = pickups
                .lockByPickupRequestId(pickupId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Pickup not found"
                        )
                );

        if (pickup.getStatus()
                != PickupRequestStatus.COMPLETED

                || pickup.getJourneyStatus()
                != PickupJourneyStatus.JOURNEY_COMPLETED) {

            throw new IllegalStateException(
                    "Journey is not completed"
            );
        }

        // Get journey history
        List<PickupJourneyHistory> history = histories
                .findByPickupRequestPickupRequestIdOrderByUpdatedAtAscHistoryIdAsc(
                        pickupId
                );

        // Timer starts when patient is picked up
        LocalDateTime start = history.stream()

                .filter(h ->
                        h.getJourneyStatus()
                                == PickupJourneyStatus.PATIENT_PICKED_UP
                )

                .map(PickupJourneyHistory::getUpdatedAt)

                .findFirst()

                .orElseThrow(() ->
                        new IllegalStateException(
                                "Pickup start timestamp missing"
                        )
                );

        // Timer stops when patient is dropped home
        LocalDateTime end = history.stream()

                .filter(h ->
                        h.getJourneyStatus()
                                == PickupJourneyStatus.PATIENT_DROPPED_HOME
                )

                .map(PickupJourneyHistory::getUpdatedAt)

                .findFirst()

                .orElseThrow(() ->
                        new IllegalStateException(
                                "Drop home timestamp missing"
                        )
                );

        if (end.isBefore(start)) {

            throw new IllegalStateException(
                    "Invalid journey timestamps"
            );
        }

        long seconds = ChronoUnit.SECONDS.between(
                start,
                end
        );

        // Round partial minutes up
        long minutes = (seconds + 59) / 60;

        Payment payment = new Payment();

        payment.setPickup(pickup);

        payment.setStartedAt(start);

        payment.setEndedAt(end);

        payment.setDurationMinutes(minutes);

        payment.setAmount(
                fares.calculate(minutes)
        );

        payment.setStatus(PaymentStatus.PENDING);

        payments.save(payment);
    }

    // ==========================================
    // 7. SELECT CASH PAYMENT
    // ==========================================

    @Override
    @Transactional
    public PaymentResponseDto selectCash(
            Long pickupId,
            String email) {

        Payment payment = owned(pickupId, email);

        if (payment.getStatus() == PaymentStatus.SUCCESS) {

            throw new IllegalStateException(
                    "Payment already completed"
            );
        }

        if (payment.getGatewayOrderId() != null) {

            throw new IllegalStateException(
                    "Online order already created. "
                            + "Complete or reconcile it before choosing cash."
            );
        }

        payment.setMethod(PaymentMethod.CASH);

        payment.setStatus(PaymentStatus.PENDING);

        return dto(payments.save(payment));
    }

    // ==========================================
    // 8. ADMIN CONFIRMS CASH PAYMENT
    // ==========================================

    @Override
    @Transactional
    public PaymentResponseDto confirmCash(
            Long pickupId,
            String adminEmail) {

        User admin = user(adminEmail);

        if (admin.getRole() != RoleType.ADMIN) {

            throw new AccessDeniedException(
                    "Admin access required"
            );
        }

        Payment existing = payments
                .findByPickupPickupRequestId(pickupId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Bill not found"
                        )
                );

        Payment payment = payments
                .lockById(existing.getPaymentId())
                .orElseThrow();

        if (payment.getMethod() != PaymentMethod.CASH

                || payment.getStatus() == PaymentStatus.SUCCESS) {

            throw new IllegalStateException(
                    "Cash payment is not pending"
            );
        }

        payment.setStatus(PaymentStatus.SUCCESS);

        payment.setPaidAt(LocalDateTime.now());

        return dto(payments.save(payment));
    }

    // ==========================================
    // 9. INITIATE ONLINE PAYMENT
    // ==========================================

    @Override
    @Transactional
    public Map<String, Object> initiateOnline(
            Long pickupId,
            String email) {

        Payment payment = owned(pickupId, email);

        if (payment.getStatus() == PaymentStatus.SUCCESS) {

            throw new IllegalStateException(
                    "Payment already completed"
            );
        }

        if (payment.getGatewayOrderId() == null) {

            long amountPaise = payment.getAmount()
                    .movePointRight(2)
                    .longValueExact();

            String orderId = gateway.createOrder(
                    amountPaise,
                    "homso_" + payment.getPaymentId()
            );

            payment.setGatewayOrderId(orderId);
        }

        payment.setMethod(PaymentMethod.ONLINE);

        payment.setStatus(PaymentStatus.INITIATED);

        payments.save(payment);

        return Map.of(

                "paymentId",
                payment.getPaymentId(),

                "orderId",
                payment.getGatewayOrderId(),

                "keyId",
                gateway.publicKey(),

                "amountPaise",
                payment.getAmount()
                        .movePointRight(2)
                        .longValueExact(),

                "currency",
                "INR"
        );
    }

    // ==========================================
    // 10. VERIFY ONLINE PAYMENT
    // ==========================================

    @Override
    @Transactional
    public PaymentResponseDto verifyOnline(
            Long pickupId,
            String email,
            OnlinePaymentVerificationDto request) {

        Payment payment = owned(pickupId, email);

        if (payment.getStatus() == PaymentStatus.SUCCESS) {

            return dto(payment);
        }

        if (payment.getMethod() != PaymentMethod.ONLINE

                || payment.getGatewayOrderId() == null

                || !payment.getGatewayOrderId()
                        .equals(request.orderId())) {

            throw new IllegalStateException(
                    "Payment order mismatch"
            );
        }

        boolean validSignature = gateway.verifySignature(

                request.orderId(),

                request.paymentId(),

                request.signature()
        );

        if (!validSignature) {

            throw new IllegalArgumentException(
                    "Invalid payment signature"
            );
        }

        long amountPaise = payment.getAmount()
                .movePointRight(2)
                .longValueExact();

        boolean captured = gateway.isCaptured(

                request.paymentId(),

                request.orderId(),

                amountPaise
        );

        if (!captured) {

            throw new IllegalStateException(
                    "Payment not captured by gateway"
            );
        }

        payment.setGatewayPaymentId(
                request.paymentId()
        );

        payment.setStatus(PaymentStatus.SUCCESS);

        payment.setPaidAt(LocalDateTime.now());

        return dto(payments.save(payment));
    }
}