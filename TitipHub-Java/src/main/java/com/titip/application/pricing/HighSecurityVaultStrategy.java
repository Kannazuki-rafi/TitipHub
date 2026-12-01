package com.titip.application.pricing;

import com.titip.domain.model.StorageUnit;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;

public class HighSecurityVaultStrategy implements TariffStrategy {
    private static final BigDecimal VAULT_INSURANCE_SURCHARGE = new BigDecimal("15000");
    private final AutoBestRateStrategy baseStrategy = new AutoBestRateStrategy();

    @Override
    public BigDecimal calculateFee(StorageUnit unit, LocalDateTime checkIn, LocalDateTime checkOut) {
        if (checkIn == null || checkOut == null) {
            return BigDecimal.ZERO;
        }

        Duration duration = Duration.between(checkIn, checkOut);
        if (duration.isNegative()) {
            duration = Duration.ZERO;
        }

        if (duration.toMinutes() <= 10) {
            return BigDecimal.ZERO;
        }

        BigDecimal baseFee = baseStrategy.calculateFee(unit, checkIn, checkOut);
        return baseFee.add(VAULT_INSURANCE_SURCHARGE);
    }

    @Override
    public String getAppliedRuleSummary(LocalDateTime checkIn, LocalDateTime checkOut, StorageUnit unit) {
        if (checkIn == null || checkOut == null) {
            return "No duration recorded";
        }

        Duration duration = Duration.between(checkIn, checkOut);
        if (duration.isNegative()) {
            duration = Duration.ZERO;
        }

        if (duration.toMinutes() <= 10) {
            return "Grace Period (<=10 mins) - 100% Free";
        }

        return baseStrategy.getAppliedRuleSummary(checkIn, checkOut, unit) + " + IDR 15,000 Vault Tamper Insurance";
    }
}
