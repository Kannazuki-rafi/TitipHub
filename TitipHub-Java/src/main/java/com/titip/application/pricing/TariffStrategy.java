package com.titip.application.pricing;

import com.titip.domain.model.StorageUnit;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface TariffStrategy {
    BigDecimal calculateFee(StorageUnit unit, LocalDateTime checkIn, LocalDateTime checkOut);

    String getAppliedRuleSummary(LocalDateTime checkIn, LocalDateTime checkOut, StorageUnit unit);
}
