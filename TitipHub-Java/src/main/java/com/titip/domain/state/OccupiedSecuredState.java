package com.titip.domain.state;

import com.titip.domain.exception.InvalidLockerOperationException;
import com.titip.domain.exception.SecurityLockoutException;
import com.titip.domain.model.LuggageDeposit;
import com.titip.domain.model.StorageUnit;

public class OccupiedSecuredState implements LockerState {

    @Override
    public void assignDeposit(StorageUnit unit, LuggageDeposit deposit) {
        throw new InvalidLockerOperationException("Unit " + unit.getUnitId() + " is already occupied.");
    }

    @Override
    public void confirmDoorClosed(StorageUnit unit) {
        // Already secured, idempotent
    }

    @Override
    public void releaseDeposit(StorageUnit unit, String rawPin) {
        LuggageDeposit deposit = unit.getActiveDeposit();
        if (deposit == null) {
            throw new InvalidLockerOperationException("No active deposit in unit " + unit.getUnitId());
        }

        try {
            boolean valid = deposit.getDigitalPass().verifyPin(rawPin);
            if (valid) {
                unit.setActiveDeposit(null);
                unit.setCurrentLoadKg(0.0);
                unit.changeState(new AvailableState());
            } else {
                throw new InvalidLockerOperationException("Invalid PIN entered for unit " + unit.getUnitId());
            }
        } catch (SecurityLockoutException e) {
            unit.changeState(new TamperLockoutState());
            throw e;
        }
    }

    @Override
    public void triggerSecurityLock(StorageUnit unit, String reason) {
        unit.changeState(new TamperLockoutState());
    }

    @Override
    public void resolveAlert(StorageUnit unit, String staffId) {
        // Not in alert state
    }

    @Override
    public String getStateCode() {
        return "OCCUPIED_SECURED";
    }

    @Override
    public String toString() {
        return getStateCode();
    }
}
