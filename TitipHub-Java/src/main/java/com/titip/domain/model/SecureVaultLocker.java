package com.titip.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class SecureVaultLocker extends StorageUnit {

    public SecureVaultLocker(String unitId, UnitSize size) {
        super(unitId, size);
    }

    @Override
    public BigDecimal calculateEffectiveHourlyRate() {
        return getSize().getBaseHourlyRate().multiply(new BigDecimal("1.50")).setScale(0, RoundingMode.HALF_UP);
    }

    @Override
    public boolean supportsCategory(ItemCategory category) {
        return category == ItemCategory.HIGH_VALUE_ELECTRONICS_DOCS || category == ItemCategory.STANDARD_LUGGAGE;
    }

    @Override
    public String getUnitTypeLabel() {
        return "Secure Vault";
    }
}
