package com.titip.domain.state;

import com.titip.domain.exception.InvalidLockerOperationException;
import com.titip.domain.model.LuggageDeposit;
import com.titip.domain.model.StorageUnit;

public class DoorAjarAlertState implements LockerState {

    @Override
    public void assignDeposit(StorageUnit unit, LuggageDeposit deposit) {
        throw new InvalidLockerOperationException("Cannot assign deposit: Unit " + unit.getUnitId() + " has door ajar alert.");
    }

    @Override
    public void confirmDoorClosed(StorageUnit unit) {
        resolveAndTransition(unit);
    }

    @Override
    public void releaseDeposit(StorageUnit unit, String rawPin) {
        throw new InvalidLockerOperationException("Cannot release deposit while door ajar alert is active on unit " + unit.getUnitId());
    }

    @Override
    public void triggerSecurityLock(StorageUnit unit, String reason) {
        // Already in security alert state
    }

    @Override
    public void resolveAlert(StorageUnit unit, String staffId) {
        resolveAndTransition(unit);
    }

    private void resolveAndTransition(StorageUnit unit) {
        if (unit.getActiveDeposit() != null) {
            unit.changeState(new OccupiedSecuredState());
        } else {
            unit.changeState(new AvailableState());
        }
    }

    @Override
    public String getStateCode() {
        return "DOOR_AJAR_ALERT";
    }

    @Override
    public String toString() {
        return getStateCode();
    }
}
