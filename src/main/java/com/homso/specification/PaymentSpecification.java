package com.homso.specification;

import org.springframework.data.jpa.domain.Specification;

import com.homso.entity.Payment;
import com.homso.enums.PaymentMethod;
import com.homso.enums.PaymentStatus;

public class PaymentSpecification {

    private PaymentSpecification() {
    }

    public static Specification<Payment> filterPayments(
            PaymentStatus status,
            PaymentMethod method,
            Long patientId) {

        return (root, query, cb) -> {

            var predicate = cb.conjunction();

            if (status != null) {

                predicate = cb.and(
                        predicate,
                        cb.equal(
                                root.get("status"),
                                status));
            }

            if (method != null) {

                predicate = cb.and(
                        predicate,
                        cb.equal(
                                root.get("method"),
                                method));
            }

            if (patientId != null) {

                predicate = cb.and(
                        predicate,
                        cb.equal(
                                root.get("pickup")
                                    .get("patient")
                                    .get("userId"),
                                patientId));
            }

            return predicate;
        };
    }
}