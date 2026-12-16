package com.homso.integration;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import com.homso.service.impl.FareCalculationServiceImpl;

class FareCalculationServiceTest {

    private final FareCalculationServiceImpl fareService =
            new FareCalculationServiceImpl();

    // ==========================================
    // TEST 1: BASE FARE
    // ==========================================

    @Test
    void shouldCalculateBaseFare() {

        assertEquals(
                "500",
                fareService.calculate(0).toPlainString()
        );

        assertEquals(
                "500",
                fareService.calculate(60).toPlainString()
        );

        assertEquals(
                "500",
                fareService.calculate(180).toPlainString()
        );
    }

    // ==========================================
    // TEST 2: EXTRA HOURS
    // ==========================================

    @Test
    void shouldRoundUpExtraHours() {

        assertEquals(
                "650",
                fareService.calculate(181).toPlainString()
        );

        assertEquals(
                "650",
                fareService.calculate(240).toPlainString()
        );

        assertEquals(
                "800",
                fareService.calculate(241).toPlainString()
        );

        assertEquals(
                "950",
                fareService.calculate(360).toPlainString()
        );
    }

    // ==========================================
    // TEST 3: NEGATIVE DURATION
    // ==========================================

    @Test
    void shouldRejectNegativeDuration() {

        assertThrows(
                IllegalArgumentException.class,
                () -> fareService.calculate(-1)
        );
    }
}