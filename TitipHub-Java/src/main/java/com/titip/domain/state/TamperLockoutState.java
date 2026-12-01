package com.titip.domain.state;

import com.titip.domain.exception.InvalidLockerOperationException;
import com.titip.domain.exception.SecurityLockoutException;
import com.titip.domain.model.LuggageDeposit;
import com.titip.domain.model.StorageUnit;

public class TamperLockoutState implements LockerState {

    @Override
    public void assignDeposit(StorageUnit unit, LuggageDeposit deposit) {
        throw new SecurityLockoutException("Unit " + unit.getUnitId() + " is in TAMPER LOCKDOWN.");
    }

    @Override
    public void confirmDoorClosed(StorageUnit unit) {
        throw new SecurityLockoutException("Unit " + unit.getUnitId() + " is in TAMPER LOCKDOWN. Staff override required.");
    }

    @Override
    public void releaseDeposit(StorageUnit unit, String rawPin) {
        throw new SecurityLockoutException("Customer release blocked: Unit " + unit.getUnitId() + " is under tamper lockout. Contact staff.");
    }

    @Override
    public void triggerSecurityLock(StorageUnit unit, String reason) {
        // Already locked down
    }

    @Override
    public void resolveAlert(StorageUnit unit, String staffId) {
        if (unit.getActiveDeposit() != null && unit.getActiveDeposit().getDigitalPass() != null) {
            unit.getActiveDeposit().getDigitalPass().resetLockByStaff();
            unit.changeState(new OccupiedSecuredState());
        } else {
            unit.changeState(new AvailableState());
        }
    }

    @Override
    public String getStateCode() {
        return "TAMPER_LOCKOUT";
    }

    @Override
    public String toString() {
        return getStateCode();
    }
}
