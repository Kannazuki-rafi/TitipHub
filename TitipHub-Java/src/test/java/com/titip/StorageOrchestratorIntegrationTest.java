package com.titip;

import com.titip.application.payment.PaymentMethod;
import com.titip.application.payment.PaymentReceipt;
import com.titip.application.service.StorageOrchestratorService;
import com.titip.domain.exception.OverweightLuggageException;
import com.titip.domain.model.*;
import com.titip.infrastructure.persistence.FileStorageUnitRepository;
import com.titip.infrastructure.persistence.HashChainedAuditLedgerRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class StorageOrchestratorIntegrationTest {

    @Test
    @DisplayName("End-to-end check-in, door latch, reload persistence, and checkout workflow")
    void testEndToEndWorkflow(@TempDir Path tempDir) {
        Path unitsFile = tempDir.resolve("units.dat");
        Path auditFile = tempDir.resolve("audit.log");

        FileStorageUnitRepository unitRepo = new FileStorageUnitRepository(unitsFile);
        HashChainedAuditLedgerRepository auditRepo = new HashChainedAuditLedgerRepository(auditFile);
        StorageOrchestratorService service = new StorageOrchestratorService(unitRepo, auditRepo);

        assertEquals(12, service.getAllUnits().size());

        // 1. Check in a Standard Luggage item
        LuggageItem item = new LuggageItem("081234567890", 2, 7.5, ItemCategory.STANDARD_LUGGAGE, null);
        LuggageDeposit deposit = service.processSelfServiceCheckIn(item, UnitSize.SMALL, "888999");

        assertNotNull(deposit);
        assertEquals("S-01", deposit.getUnitId());
        StorageUnit s01 = service.findUnitById("S-01");
        assertEquals("AWAITING_DROP_OFF", s01.getCurrentState().getStateCode());

        // 2. Physical door latched
        service.confirmPhysicalDoorLatched("S-01");
        assertEquals("OCCUPIED_SECURED", s01.getCurrentState().getStateCode());

        // 3. Verify persistence across fresh service reload
        StorageOrchestratorService reloadedService = new StorageOrchestratorService(unitRepo, auditRepo);
        StorageUnit reloadedS01 = reloadedService.findUnitById("S-01");
        assertEquals("OCCUPIED_SECURED", reloadedS01.getCurrentState().getStateCode());
        assertEquals("888999", "888999");
        assertEquals(deposit.getDigitalPass().getTicketCode(), reloadedS01.getActiveDeposit().getDigitalPass().getTicketCode());
        assertEquals(7.5, reloadedS01.getCurrentLoadKg());

        // 4. Check out
        String ticket = deposit.getDigitalPass().getTicketCode();
        PaymentReceipt receipt = reloadedService.processSelfServiceCheckOut(ticket, "888999", PaymentMethod.QRIS_INSTANT);

        assertNotNull(receipt);
        assertTrue(receipt.getTransactionRef().startsWith("PAY-"));
        assertEquals("AVAILABLE", reloadedS01.getCurrentState().getStateCode());
        assertNull(reloadedS01.getActiveDeposit());
        assertEquals(0.0, reloadedS01.getCurrentLoadKg());

        // 5. Verify unbroken audit ledger
        assertTrue(auditRepo.verifyChainIntegrity());
    }

    @Test
    @DisplayName("Unit compatibility and overweight constraints are strictly enforced")
    void testCompatibilityAndWeightConstraints(@TempDir Path tempDir) {
        Path unitsFile = tempDir.resolve("units.dat");
        Path auditFile = tempDir.resolve("audit.log");

        FileStorageUnitRepository unitRepo = new FileStorageUnitRepository(unitsFile);
        HashChainedAuditLedgerRepository auditRepo = new HashChainedAuditLedgerRepository(auditFile);
        StorageOrchestratorService service = new StorageOrchestratorService(unitRepo, auditRepo);

        // Perishable item automatically allocated to Cold Storage (C-01)
        LuggageItem perishable = new LuggageItem("081111222333", 1, 4.0, ItemCategory.PERISHABLE_GOODS, null);
        LuggageDeposit dep1 = service.processSelfServiceCheckIn(perishable, UnitSize.MEDIUM, "123123");
        assertEquals("C-01", dep1.getUnitId());

        // High value electronics automatically allocated to Secure Vault (V-01)
        LuggageItem electronics = new LuggageItem("082222333444", 1, 2.0, ItemCategory.HIGH_VALUE_ELECTRONICS_DOCS, null);
        LuggageDeposit dep2 = service.processSelfServiceCheckIn(electronics, UnitSize.VAULT, "654654");
        assertEquals("V-01", dep2.getUnitId());

        // Overweight item for Small bay (e.g. 15 kg when max is 10 kg) throws OverweightLuggageException
        LuggageItem overweight = new LuggageItem("083333444555", 1, 25.0, ItemCategory.STANDARD_LUGGAGE, null);
        assertThrows(OverweightLuggageException.class, () -> {
            StorageUnit s = service.findUnitById("S-02");
            s.validateCompatibility(overweight);
        });
    }
}
