package com.titip.application.service;

import com.titip.domain.model.StorageUnit;

public interface StorageEventListener {
    void onUnitUpdated(StorageUnit unit);

    void onAlertRaised(String unitId, String alertType, String message);
}
