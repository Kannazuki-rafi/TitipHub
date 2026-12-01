package com.titip.domain.state;

import com.titip.domain.exception.InvalidLockerOperationException;
import com.titip.domain.model.LuggageDeposit;
import com.titip.domain.model.StorageUnit;

public class AwaitingDropOffState implements LockerState {

    @Override
    public void assignDeposit(StorageUnit unit, LuggageDeposit deposit) {
        throw new InvalidLockerOperationException("Unit " + unit.getUnitId() + " is already awaiting drop-off.");
    }

    @Override
    public void confirmDoorClosed(StorageUnit unit) {
        unit.changeState(new OccupiedSecuredState());
    }

    @Override
    public void releaseDeposit(StorageUnit unit, String rawPin) {
        throw new InvalidLockerOperationException("Cannot release deposit: Item has not been locked in bay yet.");
    }

    @Override
    public void triggerSecurityLock(StorageUnit unit, String reason) {
        unit.changeState(new DoorAjarAlertState());
    }

    @Override
    public void resolveAlert(StorageUnit unit, String staffId) {
        // Not in alert state
    }

    @Override
    public String getStateCode() {
        return "AWAITING_DROP_OFF";
    }

    @Override
    public String toString() {
        return getStateCode();
    }
}
