package com.titip;

import com.titip.domain.model.AuditEntry;
import com.titip.infrastructure.persistence.HashChainedAuditLedgerRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HashChainedAuditLedgerTest {

    @Test
    @DisplayName("Appends entries sequentially and verifies unbroken SHA-256 chain")
    void testAuditLedgerHashChaining(@TempDir Path tempDir) {
        Path logFile = tempDir.resolve("test_audit.log");
        HashChainedAuditLedgerRepository repo = new HashChainedAuditLedgerRepository(logFile);

        AuditEntry e1 = repo.appendEntry("SYSTEM_INIT", "SYSTEM", "-", "Default units initialized");
        AuditEntry e2 = repo.appendEntry("DEPOSIT_CREATED", "M-01", "TTH-ABC123", "Luggage deposited: 8.5 kg");
        AuditEntry e3 = repo.appendEntry("PAYMENT_SETTLED", "M-01", "TTH-ABC123", "Payment settled: IDR 36,000");

        assertEquals(1, e1.getSeqId());
        assertEquals(2, e2.getSeqId());
        assertEquals(3, e3.getSeqId());

        assertEquals(AuditEntry.GENESIS_PREV_HASH, e1.getPrevHash());
        assertEquals(e1.getEntryHash(), e2.getPrevHash());
        assertEquals(e2.getEntryHash(), e3.getPrevHash());

        assertTrue(repo.verifyChainIntegrity());

        List<AuditEntry> loaded = repo.loadAllEntries();
        assertEquals(3, loaded.size());
        assertEquals("TTH-ABC123", loaded.get(1).getTicketCode());
    }

    @Test
    @DisplayName("Detects external tampering and reports broken chain")
    void testTamperDetection(@TempDir Path tempDir) throws IOException {
        Path logFile = tempDir.resolve("test_audit.log");
        HashChainedAuditLedgerRepository repo = new HashChainedAuditLedgerRepository(logFile);

        repo.appendEntry("SYSTEM_INIT", "SYSTEM", "-", "Initial boot");
        repo.appendEntry("DEPOSIT_CREATED", "S-01", "TTH-AAA111", "Luggage deposited");
        repo.appendEntry("ITEM_RETRIEVED", "S-01", "TTH-AAA111", "Luggage retrieved");

        assertTrue(repo.verifyChainIntegrity());

        // Tamper with the 2nd line in the log file
        List<String> lines = Files.readAllLines(logFile, StandardCharsets.UTF_8);
        String tamperedLine = lines.get(1).replace("TTH-AAA111", "TTH-HACKED");
        lines.set(1, tamperedLine);
        Files.write(logFile, lines, StandardCharsets.UTF_8);

        // Chain verification MUST now fail!
        assertFalse(repo.verifyChainIntegrity());
    }
}
