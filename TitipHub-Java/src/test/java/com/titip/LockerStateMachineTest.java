package com.titip;

import com.titip.domain.exception.InvalidLockerOperationException;
import com.titip.domain.exception.SecurityLockoutException;
import com.titip.domain.model.*;
import com.titip.domain.state.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class LockerStateMachineTest {
    private StandardLocker locker;
    private LuggageDeposit deposit;

    @BeforeEach
    void setUp() {
        locker = new StandardLocker("S-01", UnitSize.SMALL);
        DigitalPass pass = DigitalPass.issueNew("123456");
        LuggageItem item = new LuggageItem("081234567890", 1, 5.0, ItemCategory.STANDARD_LUGGAGE, "SEAL-001");
        deposit = new LuggageDeposit(pass, item, LocalDateTime.now(), "S-01");
    }

    @Test
    @DisplayName("Locker starts in AVAILABLE state")
    void testInitialState() {
        assertEquals("AVAILABLE", locker.getCurrentState().getStateCode());
        assertTrue(locker.isAvailable());
    }

    @Test
    @DisplayName("Invalid operations on AVAILABLE throw InvalidLockerOperationException")
    void testInvalidOperationsOnAvailable() {
        assertThrows(InvalidLockerOperationException.class, () -> locker.confirmDoorClosed());
        assertThrows(InvalidLockerOperationException.class, () -> locker.releaseDeposit("123456"));
    }

    @Test
    @DisplayName("assignDeposit transitions from AVAILABLE to AWAITING_DROP_OFF")
    void testAssignDepositTransition() {
        locker.assignDeposit(deposit);
        assertEquals("AWAITING_DROP_OFF", locker.getCurrentState().getStateCode());
        assertFalse(locker.isAvailable());
        assertEquals(5.0, locker.getCurrentLoadKg());
    }

    @Test
    @DisplayName("confirmDoorClosed transitions from AWAITING_DROP_OFF to OCCUPIED_SECURED")
    void testConfirmDoorClosedTransition() {
        locker.assignDeposit(deposit);
        locker.confirmDoorClosed();
        assertEquals("OCCUPIED_SECURED", locker.getCurrentState().getStateCode());
    }

    @Test
    @DisplayName("90-second door ajar timeout escalates to DOOR_AJAR_ALERT")
    void testDoorAjarEscalation() {
        locker.assignDeposit(deposit);
        locker.triggerSecurityLock("Door ajar timeout");
        assertEquals("DOOR_AJAR_ALERT", locker.getCurrentState().getStateCode());

        // Resolving door ajar restores to OCCUPIED_SECURED
        locker.confirmDoorClosed();
        assertEquals("OCCUPIED_SECURED", locker.getCurrentState().getStateCode());
    }

    @Test
    @DisplayName("Valid PIN release transitions from OCCUPIED_SECURED to AVAILABLE")
    void testValidPinReleaseTransition() {
        locker.assignDeposit(deposit);
        locker.confirmDoorClosed();
        locker.releaseDeposit("123456");

        assertEquals("AVAILABLE", locker.getCurrentState().getStateCode());
        assertNull(locker.getActiveDeposit());
        assertEquals(0.0, locker.getCurrentLoadKg());
    }

    @Test
    @DisplayName("3 consecutive invalid PINs escalate to TAMPER_LOCKOUT and throw SecurityLockoutException")
    void testTamperLockoutEscalation() {
        locker.assignDeposit(deposit);
        locker.confirmDoorClosed();

        // 1st failed attempt
        assertThrows(InvalidLockerOperationException.class, () -> locker.releaseDeposit("000000"));
        assertEquals("OCCUPIED_SECURED", locker.getCurrentState().getStateCode());

        // 2nd failed attempt
        assertThrows(InvalidLockerOperationException.class, () -> locker.releaseDeposit("111111"));
        assertEquals("OCCUPIED_SECURED", locker.getCurrentState().getStateCode());

        // 3rd failed attempt -> triggers lockout exception and transitions to TAMPER_LOCKOUT
        assertThrows(SecurityLockoutException.class, () -> locker.releaseDeposit("222222"));
        assertEquals("TAMPER_LOCKOUT", locker.getCurrentState().getStateCode());

        // While locked out, customer access is strictly blocked
        assertThrows(SecurityLockoutException.class, () -> locker.releaseDeposit("123456"));

        // Staff alert resolution recovers to OCCUPIED_SECURED and unlocks pass
        locker.resolveAlert("STAFF-01");
        assertEquals("OCCUPIED_SECURED", locker.getCurrentState().getStateCode());

        // Now correct PIN can successfully release
        locker.releaseDeposit("123456");
        assertEquals("AVAILABLE", locker.getCurrentState().getStateCode());
    }

    @Test
    @DisplayName("Maintenance mode blocks deposits and preserves active luggage on restore")
    void testMaintenanceTransition() {
        locker.assignDeposit(deposit);
        locker.confirmDoorClosed();

        locker.setMaintenance(true);
        assertEquals("MAINTENANCE", locker.getCurrentState().getStateCode());

        assertThrows(InvalidLockerOperationException.class, () -> locker.releaseDeposit("123456"));

        locker.setMaintenance(false);
        assertEquals("OCCUPIED_SECURED", locker.getCurrentState().getStateCode());
    }
}
