package com.titip.application.service;

import com.titip.domain.model.AuditEntry;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;

public class ReportExportService {

    public void exportShiftReportToCsv(Path targetFile, List<AuditEntry> entries) throws IOException {
        if (targetFile.getParent() != null) {
            Files.createDirectories(targetFile.getParent());
        }

        try (BufferedWriter writer = Files.newBufferedWriter(targetFile, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            writer.write("SeqID,Timestamp,EventType,UnitID,TicketCode,Details,PrevHash,EntryHash");
            writer.newLine();

            for (AuditEntry entry : entries) {
                String line = String.format("%d,\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",\"%s\"",
                        entry.getSeqId(),
                        escapeCsv(entry.getTimestampIso()),
                        escapeCsv(entry.getEventType()),
                        escapeCsv(entry.getUnitId()),
                        escapeCsv(entry.getTicketCode()),
                        escapeCsv(entry.getDetails()),
                        escapeCsv(entry.getPrevHash()),
                        escapeCsv(entry.getEntryHash())
                );
                writer.write(line);
                writer.newLine();
            }
        }
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        return value.replace("\"", "\"\"");
    }
}
