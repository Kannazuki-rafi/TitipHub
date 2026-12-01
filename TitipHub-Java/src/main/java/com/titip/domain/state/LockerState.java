package com.titip.domain.state;

import com.titip.domain.model.LuggageDeposit;
import com.titip.domain.model.StorageUnit;

public interface LockerState {
    void assignDeposit(StorageUnit unit, LuggageDeposit deposit);

    void confirmDoorClosed(StorageUnit unit);

    void releaseDeposit(StorageUnit unit, String rawPin);

    void triggerSecurityLock(StorageUnit unit, String reason);

    void resolveAlert(StorageUnit unit, String staffId);

    String getStateCode();
}
