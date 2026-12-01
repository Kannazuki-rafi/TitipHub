package com.titip.infrastructure.persistence;

import com.titip.domain.model.AuditEntry;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class HashChainedAuditLedgerRepository implements AuditLedgerRepository {
    private final Path logFilePath;

    // The ledger is append-only. Cache its tail so appending N events does not
    // repeatedly parse the entire history (which otherwise becomes O(N^2)).
    private boolean tailInitialized;
    private long nextSequenceId = 1L;
    private String lastEntryHash = AuditEntry.GENESIS_PREV_HASH;
    private long cachedFileSize = -1L;
    private FileTime cachedLastModified;

    public HashChainedAuditLedgerRepository() {
        this(Paths.get("data", "audit_ledger.log"));
    }

    public HashChainedAuditLedgerRepository(Path logFilePath) {
        this.logFilePath = Objects.requireNonNull(logFilePath);
    }

    @Override
    public synchronized AuditEntry appendEntry(String eventType, String unitId, String ticketCode, String details) {
        refreshCachedTailIfNeeded();
        AuditEntry entry = AuditEntry.create(nextSequenceId, eventType, unitId, ticketCode, details, lastEntryHash);

        try {
            if (logFilePath.getParent() != null) {
                Files.createDirectories(logFilePath.getParent());
            }

            try (BufferedWriter writer = Files.newBufferedWriter(logFilePath, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND, StandardOpenOption.WRITE)) {
                writer.write(entry.toLogLine());
                writer.newLine();
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to append audit ledger entry: " + e.getMessage(), e);
        }

        nextSequenceId++;
        lastEntryHash = entry.getEntryHash();
        updateCachedFileMetadata();
        return entry;
    }

    @Override
    public synchronized List<AuditEntry> loadAllEntries() {
        List<AuditEntry> entries = new ArrayList<>();
        if (!Files.exists(logFilePath)) {
            return entries;
        }

        try (BufferedReader reader = Files.newBufferedReader(logFilePath, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                try {
                    AuditEntry entry = AuditEntry.parseLogLine(line);
                    entries.add(entry);
                } catch (IllegalArgumentException e) {
                    System.err.println("Skipping malformed ledger entry: " + line);
                }
            }
        } catch (IOException e) {
            System.err.println("Failed reading audit ledger log: " + e.getMessage());
        }

        return entries;
    }

    @Override
    public synchronized boolean verifyChainIntegrity() {
        List<AuditEntry> entries = loadAllEntries();
        if (entries.isEmpty()) {
            return true;
        }

        String expectedPrevHash = AuditEntry.GENESIS_PREV_HASH;
        for (int i = 0; i < entries.size(); i++) {
            AuditEntry current = entries.get(i);

            // Verify sequence ID is strictly continuous
            if (current.getSeqId() != (i + 1)) {
                return false;
            }

            // Verify hash chaining link
            if (!current.getPrevHash().equalsIgnoreCase(expectedPrevHash)) {
                return false;
            }

            // Recompute entry hash
            if (!current.isHashValid()) {
                return false;
            }

            expectedPrevHash = current.getEntryHash();
        }

        return true;
    }

    @Override
    public synchronized String getLastEntryHash() {
        refreshCachedTailIfNeeded();
        return lastEntryHash;
    }

    private void refreshCachedTailIfNeeded() {
        try {
            if (!Files.exists(logFilePath)) {
                tailInitialized = true;
                nextSequenceId = 1L;
                lastEntryHash = AuditEntry.GENESIS_PREV_HASH;
                cachedFileSize = 0L;
                cachedLastModified = null;
                return;
            }

            long currentSize = Files.size(logFilePath);
            FileTime currentModified = Files.getLastModifiedTime(logFilePath);
            if (tailInitialized && currentSize == cachedFileSize
                    && Objects.equals(currentModified, cachedLastModified)) {
                return;
            }

            List<AuditEntry> entries = loadAllEntries();
            if (entries.isEmpty()) {
                nextSequenceId = 1L;
                lastEntryHash = AuditEntry.GENESIS_PREV_HASH;
            } else {
                AuditEntry lastEntry = entries.get(entries.size() - 1);
                nextSequenceId = lastEntry.getSeqId() + 1L;
                lastEntryHash = lastEntry.getEntryHash();
            }
            tailInitialized = true;
            cachedFileSize = currentSize;
            cachedLastModified = currentModified;
        } catch (IOException e) {
            throw new RuntimeException("Failed to inspect audit ledger metadata: " + e.getMessage(), e);
        }
    }

    private void updateCachedFileMetadata() {
        try {
            cachedFileSize = Files.exists(logFilePath) ? Files.size(logFilePath) : 0L;
            cachedLastModified = Files.exists(logFilePath) ? Files.getLastModifiedTime(logFilePath) : null;
            tailInitialized = true;
        } catch (IOException e) {
            // Force a full tail refresh on the next operation if metadata cannot be read.
            tailInitialized = false;
            cachedFileSize = -1L;
            cachedLastModified = null;
        }
    }
}
