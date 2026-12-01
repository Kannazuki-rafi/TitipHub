package com.titip.domain.model;

import com.titip.domain.exception.IncompatibleStorageException;
import com.titip.domain.exception.OverweightLuggageException;
import com.titip.domain.state.AvailableState;
import com.titip.domain.state.LockerState;
import com.titip.domain.state.MaintenanceState;
import com.titip.domain.state.OccupiedSecuredState;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

public abstract class StorageUnit {
    private final String unitId;
    private final UnitSize size;
    private LockerState currentState;
    private LuggageDeposit activeDeposit;
    private LocalDateTime stateEnteredAt;
    private double currentLoadKg;

    protected StorageUnit(String unitId, UnitSize size) {
        this.unitId = Objects.requireNonNull(unitId, "unitId must not be null");
        this.size = Objects.requireNonNull(size, "size must not be null");
        this.currentState = new AvailableState();
        this.stateEnteredAt = LocalDateTime.now();
        this.currentLoadKg = 0.0;
        this.activeDeposit = null;
    }

    public abstract BigDecimal calculateEffectiveHourlyRate();

    public abstract boolean supportsCategory(ItemCategory category);

    public abstract String getUnitTypeLabel();

    public void validateCompatibility(LuggageItem item) {
        if (item.getWeightKg() > size.getMaxWeightKg()) {
            throw new OverweightLuggageException(String.format(
                    "Luggage weight %.1f kg exceeds bay %s capacity of %.1f kg.",
                    item.getWeightKg(), unitId, size.getMaxWeightKg()
            ));
        }
        if (!supportsCategory(item.getCategory())) {
            throw new IncompatibleStorageException(String.format(
                    "Unit %s (%s) does not support %s.",
                    unitId, getUnitTypeLabel(), item.getCategory().getDisplayName()
            ));
        }
    }

    public void changeState(LockerState newState) {
        this.currentState = Objects.requireNonNull(newState, "newState must not be null");
        this.stateEnteredAt = LocalDateTime.now();
    }

    public void assignDeposit(LuggageDeposit deposit) {
        currentState.assignDeposit(this, deposit);
    }

    public void confirmDoorClosed() {
        currentState.confirmDoorClosed(this);
    }

    public void releaseDeposit(String rawPin) {
        currentState.releaseDeposit(this, rawPin);
    }

    public void triggerSecurityLock(String reason) {
        currentState.triggerSecurityLock(this, reason);
    }

    public void resolveAlert(String staffId) {
        currentState.resolveAlert(this, staffId);
    }

    public void setMaintenance(boolean enabled) {
        if (enabled) {
            if (!(currentState instanceof MaintenanceState)) {
                changeState(new MaintenanceState());
            }
        } else {
            if (currentState instanceof MaintenanceState) {
                if (activeDeposit != null) {
                    changeState(new OccupiedSecuredState());
                } else {
                    changeState(new AvailableState());
                }
            }
        }
    }

    public String getUnitId() {
        return unitId;
    }

    public UnitSize getSize() {
        return size;
    }

    public LockerState getCurrentState() {
        return currentState;
    }

    public void setCurrentState(LockerState currentState) {
        this.currentState = currentState;
    }

    public LuggageDeposit getActiveDeposit() {
        return activeDeposit;
    }

    public void setActiveDeposit(LuggageDeposit activeDeposit) {
        this.activeDeposit = activeDeposit;
    }

    public LocalDateTime getStateEnteredAt() {
        return stateEnteredAt;
    }

    public void setStateEnteredAt(LocalDateTime stateEnteredAt) {
        this.stateEnteredAt = stateEnteredAt;
    }

    public double getCurrentLoadKg() {
        return currentLoadKg;
    }

    public void setCurrentLoadKg(double currentLoadKg) {
        this.currentLoadKg = currentLoadKg;
    }

    public boolean isAvailable() {
        return "AVAILABLE".equals(currentState.getStateCode());
    }

    @Override
    public String toString() {
        return String.format("%s [%s - %s] State: %s", unitId, getUnitTypeLabel(), size, currentState.getStateCode());
    }
}
