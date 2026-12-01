package com.titip.domain.model;

import java.math.BigDecimal;

public enum UnitSize {
    SMALL(10.0, new BigDecimal("10000")),
    MEDIUM(25.0, new BigDecimal("18000")),
    LARGE(45.0, new BigDecimal("25000")),
    VAULT(15.0, new BigDecimal("35000"));

    private final double maxWeightKg;
    private final BigDecimal baseHourlyRate;

    UnitSize(double maxWeightKg, BigDecimal baseHourlyRate) {
        this.maxWeightKg = maxWeightKg;
        this.baseHourlyRate = baseHourlyRate;
    }

    public double getMaxWeightKg() {
        return maxWeightKg;
    }

    public BigDecimal getBaseHourlyRate() {
        return baseHourlyRate;
    }
}
