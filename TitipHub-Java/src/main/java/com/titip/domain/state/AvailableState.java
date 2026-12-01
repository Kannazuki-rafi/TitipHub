package com.titip.domain.state;

import com.titip.domain.exception.InvalidLockerOperationException;
import com.titip.domain.model.LuggageDeposit;
import com.titip.domain.model.StorageUnit;

public class AvailableState implements LockerState {

    @Override
    public void assignDeposit(StorageUnit unit, LuggageDeposit deposit) {
        unit.validateCompatibility(deposit.getItem());
        unit.setActiveDeposit(deposit);
        unit.setCurrentLoadKg(deposit.getItem().getWeightKg());
        unit.changeState(new AwaitingDropOffState());
    }

    @Override
    public void confirmDoorClosed(StorageUnit unit) {
        throw new InvalidLockerOperationException("Cannot confirm door closure: Unit " + unit.getUnitId() + " is empty and available.");
    }

    @Override
    public void releaseDeposit(StorageUnit unit, String rawPin) {
        throw new InvalidLockerOperationException("Cannot release deposit: Unit " + unit.getUnitId() + " has no active deposit.");
    }

    @Override
    public void triggerSecurityLock(StorageUnit unit, String reason) {
        throw new InvalidLockerOperationException("Cannot trigger security lock on available unit: " + unit.getUnitId());
    }

    @Override
    public void resolveAlert(StorageUnit unit, String staffId) {
        // No alert to resolve on available unit
    }

    @Override
    public String getStateCode() {
        return "AVAILABLE";
    }

    @Override
    public String toString() {
        return getStateCode();
    }
}
