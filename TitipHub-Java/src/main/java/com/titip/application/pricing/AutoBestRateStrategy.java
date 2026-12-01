package com.titip.application.pricing;

import com.titip.domain.model.StorageUnit;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;

public class AutoBestRateStrategy implements TariffStrategy {

    @Override
    public BigDecimal calculateFee(StorageUnit unit, LocalDateTime checkIn, LocalDateTime checkOut) {
        if (checkIn == null || checkOut == null) {
            return BigDecimal.ZERO;
        }

        Duration duration = Duration.between(checkIn, checkOut);
        if (duration.isNegative()) {
            duration = Duration.ZERO;
        }

        // 10-minute grace period
        if (duration.toMinutes() <= 10) {
            return BigDecimal.ZERO;
        }

        long billableHours = (long) Math.ceil(duration.toMinutes() / 60.0);
        BigDecimal hourlyRate = unit.calculateEffectiveHourlyRate();
        BigDecimal dailyCap = hourlyRate.multiply(BigDecimal.valueOf(8));

        long fullDays = duration.toHours() / 24;
        long remainingHours = billableHours - (fullDays * 24);

        BigDecimal daysTotal = dailyCap.multiply(BigDecimal.valueOf(fullDays));
        BigDecimal remHoursTotal = hourlyRate.multiply(BigDecimal.valueOf(Math.max(0, remainingHours)));
        BigDecimal finalRem = remHoursTotal.min(dailyCap);

        return daysTotal.add(finalRem);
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

        long billableHours = (long) Math.ceil(duration.toMinutes() / 60.0);
        long fullDays = duration.toHours() / 24;
        long remainingHours = billableHours - (fullDays * 24);

        if (fullDays > 0) {
            return String.format("%d Day(s) Capped (8h flat) + %d Billable Hour(s) (Total: %d hrs)",
                    fullDays, Math.max(0, remainingHours), billableHours);
        } else {
            return String.format("%d Billable Hour(s) @ IDR %,d/hr", billableHours, unit.calculateEffectiveHourlyRate().longValue());
        }
    }
}
