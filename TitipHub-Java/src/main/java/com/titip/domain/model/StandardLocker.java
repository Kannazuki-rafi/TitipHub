package com.titip.domain.model;

import java.math.BigDecimal;

public class StandardLocker extends StorageUnit {

    public StandardLocker(String unitId, UnitSize size) {
        super(unitId, size);
    }

    @Override
    public BigDecimal calculateEffectiveHourlyRate() {
        return getSize().getBaseHourlyRate();
    }

    @Override
    public boolean supportsCategory(ItemCategory category) {
        return category == ItemCategory.STANDARD_LUGGAGE;
    }

    @Override
    public String getUnitTypeLabel() {
        return "Standard Locker";
    }
}
