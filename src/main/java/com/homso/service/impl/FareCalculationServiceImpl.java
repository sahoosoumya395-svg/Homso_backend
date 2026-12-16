package com.homso.service.impl;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;

import com.homso.service.FareCalculationService;

@Service
public class FareCalculationServiceImpl
        implements FareCalculationService {

    @Override
    public BigDecimal calculate(long durationMinutes) {

        if (durationMinutes < 0) {

            throw new IllegalArgumentException(
                    "Duration cannot be negative"
            );
        }

        long extraHours = 0;

        // First 180 minutes cost Rs. 500
        if (durationMinutes > 180) {

            long extraMinutes = durationMinutes - 180;

            // Round additional time up to the next hour
            extraHours = 1 + (extraMinutes - 1) / 60;
        }

        long totalAmount = 500 + (150 * extraHours);

        return BigDecimal.valueOf(totalAmount);
    }
}