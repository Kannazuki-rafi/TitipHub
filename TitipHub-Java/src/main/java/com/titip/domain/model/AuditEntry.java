package com.titip.domain.model;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public final class AuditEntry {
    public static final String GENESIS_PREV_HASH = "0000000000000000000000000000000000000000000000000000000000000000";

    private final long seqId;
    private final String timestampIso;
    private final String eventType;
    private final String unitId;
    private final String ticketCode;
    private final String details;
    private final String prevHash;
    private final String entryHash;

    public AuditEntry(long seqId, String timestampIso, String eventType, String unitId, String ticketCode, String details, String prevHash, String entryHash) {
        this.seqId = seqId;
        this.timestampIso = Objects.requireNonNull(timestampIso);
        this.eventType = Objects.requireNonNull(eventType);
        this.unitId = Objects.requireNonNull(unitId);
        this.ticketCode = Objects.requireNonNull(ticketCode);
        this.details = Objects.requireNonNull(details);
        this.prevHash = Objects.requireNonNull(prevHash);
        this.entryHash = Objects.requireNonNull(entryHash);
    }

    public static AuditEntry create(long seqId, String eventType, String unitId, String ticketCode, String details, String prevHash) {
        String timestampIso = DateTimeFormatter.ISO_INSTANT.format(Instant.now());
        String safeUnitId = (unitId == null || unitId.isEmpty()) ? "-" : unitId;
        String safeTicketCode = (ticketCode == null || ticketCode.isEmpty()) ? "-" : ticketCode;
        String safeDetails = (details == null || details.isEmpty()) ? "-" : details.replace('|', '/');
        String safePrevHash = (prevHash == null || prevHash.isEmpty()) ? GENESIS_PREV_HASH : prevHash;

        String entryHash = calculateHash(seqId, timestampIso, eventType, safeUnitId, safeTicketCode, safeDetails, safePrevHash);
        return new AuditEntry(seqId, timestampIso, eventType, safeUnitId, safeTicketCode, safeDetails, safePrevHash, entryHash);
    }

    public static String calculateHash(long seqId, String timestampIso, String eventType, String unitId, String ticketCode, String details, String prevHash) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String payload = seqId + "|" + timestampIso + "|" + eventType + "|" + unitId + "|" + ticketCode + "|" + details + "|" + prevHash;
            byte[] hashBytes = digest.digest(payload.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(hashBytes.length * 2);
            for (byte b : hashBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm missing", e);
        }
    }

    public boolean isHashValid() {
        String expected = calculateHash(seqId, timestampIso, eventType, unitId, ticketCode, details, prevHash);
        return entryHash.equalsIgnoreCase(expected);
    }

    public String toLogLine() {
        return seqId + "|" + timestampIso + "|" + eventType + "|" + unitId + "|" + ticketCode + "|" + details + "|" + prevHash + "|" + entryHash;
    }

    public static AuditEntry parseLogLine(String line) {
        String[] parts = line.split("\\|", -1);
        if (parts.length < 8) {
            throw new IllegalArgumentException("Malformed audit log line: " + line);
        }
        long seqId = Long.parseLong(parts[0]);
        String timestampIso = parts[1];
        String eventType = parts[2];
        String unitId = parts[3];
        String ticketCode = parts[4];
        String details = parts[5];
        String prevHash = parts[6];
        String entryHash = parts[7];
        return new AuditEntry(seqId, timestampIso, eventType, unitId, ticketCode, details, prevHash, entryHash);
    }

    public long getSeqId() {
        return seqId;
    }

    public String getTimestampIso() {
        return timestampIso;
    }

    public String getEventType() {
        return eventType;
    }

    public String getUnitId() {
        return unitId;
    }

    public String getTicketCode() {
        return ticketCode;
    }

    public String getDetails() {
        return details;
    }

    public String getPrevHash() {
        return prevHash;
    }

    public String getEntryHash() {
        return entryHash;
    }

    @Override
    public String toString() {
        return toLogLine();
    }
}
