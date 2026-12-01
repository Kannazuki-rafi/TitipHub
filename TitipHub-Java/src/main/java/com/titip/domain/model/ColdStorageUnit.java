package com.titip.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class ColdStorageUnit extends StorageUnit {
    private double targetTempCelsius = 4.0;
    private double currentTempCelsius = 4.0;

    public ColdStorageUnit(String unitId, UnitSize size) {
        super(unitId, size);
    }

    public ColdStorageUnit(String unitId, UnitSize size, double targetTempCelsius, double currentTempCelsius) {
        super(unitId, size);
        this.targetTempCelsius = targetTempCelsius;
        this.currentTempCelsius = currentTempCelsius;
    }

    @Override
    public BigDecimal calculateEffectiveHourlyRate() {
        return getSize().getBaseHourlyRate().multiply(new BigDecimal("1.30")).setScale(0, RoundingMode.HALF_UP);
    }

    @Override
    public boolean supportsCategory(ItemCategory category) {
        return category == ItemCategory.PERISHABLE_GOODS || category == ItemCategory.STANDARD_LUGGAGE;
    }

    public boolean isTemperatureSafe() {
        return currentTempCelsius <= (targetTempCelsius + 3.0);
    }

    public double getTargetTempCelsius() {
        return targetTempCelsius;
    }

    public void setTargetTempCelsius(double targetTempCelsius) {
        this.targetTempCelsius = targetTempCelsius;
    }

    public double getCurrentTempCelsius() {
        return currentTempCelsius;
    }

    public void setCurrentTempCelsius(double currentTempCelsius) {
        this.currentTempCelsius = currentTempCelsius;
    }

    @Override
    public String getUnitTypeLabel() {
        return "Cold Storage";
    }
}
