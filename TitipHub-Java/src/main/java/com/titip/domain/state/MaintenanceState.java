package com.titip.domain.state;

import com.titip.domain.exception.InvalidLockerOperationException;
import com.titip.domain.model.LuggageDeposit;
import com.titip.domain.model.StorageUnit;

public class MaintenanceState implements LockerState {

    @Override
    public void assignDeposit(StorageUnit unit, LuggageDeposit deposit) {
        throw new InvalidLockerOperationException("Unit " + unit.getUnitId() + " is under MAINTENANCE. Cannot assign luggage.");
    }

    @Override
    public void confirmDoorClosed(StorageUnit unit) {
        // Maintenance action
    }

    @Override
    public void releaseDeposit(StorageUnit unit, String rawPin) {
        throw new InvalidLockerOperationException("Unit " + unit.getUnitId() + " is under MAINTENANCE. Contact facility technician.");
    }

    @Override
    public void triggerSecurityLock(StorageUnit unit, String reason) {
        // Maintenance overrides security alarms
    }

    @Override
    public void resolveAlert(StorageUnit unit, String staffId) {
        if (unit.getActiveDeposit() != null) {
            unit.changeState(new OccupiedSecuredState());
        } else {
            unit.changeState(new AvailableState());
        }
    }

    @Override
    public String getStateCode() {
        return "MAINTENANCE";
    }

    @Override
    public String toString() {
        return getStateCode();
    }
}
