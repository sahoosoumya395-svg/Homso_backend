package com.homso.service;

import java.math.BigDecimal;

public interface FareCalculationService {

    BigDecimal calculate(long durationMinutes);
}