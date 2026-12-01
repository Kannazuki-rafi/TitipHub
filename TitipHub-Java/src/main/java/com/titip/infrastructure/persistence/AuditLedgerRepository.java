package com.titip.infrastructure.persistence;

import com.titip.domain.model.AuditEntry;

import java.util.List;

public interface AuditLedgerRepository {
    AuditEntry appendEntry(String eventType, String unitId, String ticketCode, String details);

    List<AuditEntry> loadAllEntries();

    boolean verifyChainIntegrity();

    String getLastEntryHash();
}
