package com.titip;

import com.titip.domain.exception.SecurityLockoutException;
import com.titip.domain.model.DigitalPass;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DigitalPassSecurityTest {

    @Test
    @DisplayName("issueNew requires exactly 6 numeric digits")
    void testPinValidation() {
        assertThrows(IllegalArgumentException.class, () -> DigitalPass.issueNew("12345"));
        assertThrows(IllegalArgumentException.class, () -> DigitalPass.issueNew("1234567"));
        assertThrows(IllegalArgumentException.class, () -> DigitalPass.issueNew("12345a"));
        assertThrows(IllegalArgumentException.class, () -> DigitalPass.issueNew(null));

        DigitalPass pass = DigitalPass.issueNew("859201");
        assertNotNull(pass);
        assertTrue(pass.getTicketCode().startsWith("TTH-"));
        assertEquals(10, pass.getTicketCode().length());
        assertNotNull(pass.getSaltHex());
        assertEquals(32, pass.getSaltHex().length()); // 16 bytes = 32 hex chars
        assertNotNull(pass.getPinHashHex());
        assertEquals(64, pass.getPinHashHex().length()); // SHA-256 = 64 hex chars
        assertFalse(pass.isLocked());
        assertEquals(0, pass.getFailedAttempts());
    }

    @Test
    @DisplayName("verifyPin returns true on matching PIN and resets failed attempts")
    void testVerifyPinSuccess() {
        DigitalPass pass = DigitalPass.issueNew("654321");
        assertFalse(pass.verifyPin("000000"));
        assertEquals(1, pass.getFailedAttempts());

        assertTrue(pass.verifyPin("654321"));
        assertEquals(0, pass.getFailedAttempts());
    }

    @Test
    @DisplayName("3 consecutive failures cause lockout and throw SecurityLockoutException")
    void testThreeStrikeLockout() {
        DigitalPass pass = DigitalPass.issueNew("999111");

        assertFalse(pass.verifyPin("111111"));
        assertEquals(1, pass.getFailedAttempts());

        assertFalse(pass.verifyPin("222222"));
        assertEquals(2, pass.getFailedAttempts());

        // 3rd attempt
        assertThrows(SecurityLockoutException.class, () -> pass.verifyPin("333333"));
        assertTrue(pass.isLocked());
        assertEquals(3, pass.getFailedAttempts());

        // Even with the correct PIN, subsequent attempts are blocked while locked
        assertThrows(SecurityLockoutException.class, () -> pass.verifyPin("999111"));

        // Staff reset unlocks pass
        pass.resetLockByStaff();
        assertFalse(pass.isLocked());
        assertEquals(0, pass.getFailedAttempts());

        assertTrue(pass.verifyPin("999111"));
    }

    @Test
    @DisplayName("reconstitute restores exact security parameters")
    void testReconstitution() {
        DigitalPass original = DigitalPass.issueNew("456789");
        DigitalPass restored = DigitalPass.reconstitute(
                original.getTicketCode(),
                original.getSaltHex(),
                original.getPinHashHex(),
                original.getFailedAttempts(),
                original.isLocked()
        );

        assertEquals(original.getTicketCode(), restored.getTicketCode());
        assertTrue(restored.verifyPin("456789"));
        assertFalse(restored.verifyPin("000000"));
    }
}
