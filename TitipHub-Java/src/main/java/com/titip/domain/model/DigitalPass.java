package com.titip.domain.model;

import com.titip.domain.exception.SecurityLockoutException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Objects;

public final class DigitalPass {
    private static final String TICKET_CHARSET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final char[] HEX_DIGITS = "0123456789abcdef".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();

    private final String ticketCode;
    private final String saltHex;
    private final String pinHashHex;
    private int failedAttempts;
    private boolean locked;

    private DigitalPass(String ticketCode, String saltHex, String pinHashHex, int failedAttempts, boolean locked) {
        this.ticketCode = Objects.requireNonNull(ticketCode);
        this.saltHex = Objects.requireNonNull(saltHex);
        this.pinHashHex = Objects.requireNonNull(pinHashHex);
        this.failedAttempts = failedAttempts;
        this.locked = locked;
    }

    public static DigitalPass issueNew(String raw6DigitPin) {
        if (raw6DigitPin == null || !raw6DigitPin.matches("^\\d{6}$")) {
            throw new IllegalArgumentException("PIN must be exactly 6 digits.");
        }

        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        String saltHex = bytesToHex(salt);

        String hashHex = computeHash(saltHex, raw6DigitPin);
        String ticketCode = generateTicketCode();

        return new DigitalPass(ticketCode, saltHex, hashHex, 0, false);
    }

    public static DigitalPass reconstitute(String ticketCode, String saltHex, String pinHashHex, int failedAttempts, boolean locked) {
        return new DigitalPass(ticketCode, saltHex, pinHashHex, failedAttempts, locked);
    }

    public boolean verifyPin(String candidatePin) {
        if (locked) {
            throw new SecurityLockoutException("Digital pass is locked due to security tamper lockout.");
        }

        if (candidatePin == null || candidatePin.trim().isEmpty()) {
            recordFailedAttempt();
            return false;
        }

        String candidateHash = computeHash(this.saltHex, candidatePin.trim());
        boolean matches = MessageDigest.isEqual(
                this.pinHashHex.getBytes(StandardCharsets.UTF_8),
                candidateHash.getBytes(StandardCharsets.UTF_8)
        );

        if (matches) {
            this.failedAttempts = 0;
            return true;
        } else {
            recordFailedAttempt();
            return false;
        }
    }

    private void recordFailedAttempt() {
        this.failedAttempts++;
        if (this.failedAttempts >= 3) {
            this.locked = true;
            throw new SecurityLockoutException("Maximum PIN attempts exceeded. Bay has entered security lockout.");
        }
    }

    public void resetLockByStaff() {
        this.failedAttempts = 0;
        this.locked = false;
    }

    public String getTicketCode() {
        return ticketCode;
    }

    public String getSaltHex() {
        return saltHex;
    }

    public String getPinHashHex() {
        return pinHashHex;
    }

    public int getFailedAttempts() {
        return failedAttempts;
    }

    public boolean isLocked() {
        return locked;
    }

    private static String computeHash(String saltHex, String pin) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String payload = saltHex + ":" + pin;
            byte[] hashBytes = digest.digest(payload.getBytes(StandardCharsets.UTF_8));
            return bytesToHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable in environment.", e);
        }
    }

    private static String generateTicketCode() {
        StringBuilder sb = new StringBuilder("TTH-");
        for (int i = 0; i < 6; i++) {
            sb.append(TICKET_CHARSET.charAt(RANDOM.nextInt(TICKET_CHARSET.length())));
        }
        return sb.toString();
    }

    private static String bytesToHex(byte[] bytes) {
        char[] hex = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int value = bytes[i] & 0xFF;
            hex[i * 2] = HEX_DIGITS[value >>> 4];
            hex[i * 2 + 1] = HEX_DIGITS[value & 0x0F];
        }
        return new String(hex);
    }
}
