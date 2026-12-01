package com.titip.infrastructure.persistence;

import com.titip.domain.model.*;
import com.titip.domain.state.*;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class FileStorageUnitRepository implements StorageUnitRepository {
    private final Path storagePath;

    public FileStorageUnitRepository() {
        this(Paths.get("data", "units_snapshot.dat"));
    }

    public FileStorageUnitRepository(Path storagePath) {
        this.storagePath = Objects.requireNonNull(storagePath);
    }

    @Override
    public synchronized List<StorageUnit> loadAll() {
        List<StorageUnit> units = new ArrayList<>();
        if (!Files.exists(storagePath)) {
            return units;
        }

        try (BufferedReader reader = Files.newBufferedReader(storagePath, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                StorageUnit unit = deserializeUnit(line);
                if (unit != null) {
                    units.add(unit);
                }
            }
        } catch (IOException e) {
            System.err.println("Failed to read storage snapshot: " + e.getMessage());
        }

        return units;
    }

    @Override
    public synchronized void saveAll(List<StorageUnit> units) {
        try {
            if (storagePath.getParent() != null) {
                Files.createDirectories(storagePath.getParent());
            }

            Path tmpPath = storagePath.resolveSibling(storagePath.getFileName().toString() + ".tmp");
            try (BufferedWriter writer = Files.newBufferedWriter(tmpPath, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
                for (StorageUnit unit : units) {
                    writer.write(serializeUnit(unit));
                    writer.newLine();
                }
            }

            try {
                Files.move(tmpPath, storagePath, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                Files.move(tmpPath, storagePath, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to persist storage units snapshot: " + e.getMessage(), e);
        }
    }

    @Override
    public synchronized void update(StorageUnit unit) {
        List<StorageUnit> all = loadAll();
        boolean found = false;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getUnitId().equals(unit.getUnitId())) {
                all.set(i, unit);
                found = true;
                break;
            }
        }
        if (!found) {
            all.add(unit);
        }
        saveAll(all);
    }

    private String serializeUnit(StorageUnit unit) {
        String unitType;
        String extra1 = "0";
        String extra2 = "0";
        if (unit instanceof ColdStorageUnit cold) {
            unitType = "COLD";
            extra1 = String.valueOf(cold.getTargetTempCelsius());
            extra2 = String.valueOf(cold.getCurrentTempCelsius());
        } else if (unit instanceof SecureVaultLocker) {
            unitType = "VAULT";
        } else {
            unitType = "STANDARD";
        }

        String stateCode = unit.getCurrentState().getStateCode();
        String stateEnteredAt = unit.getStateEnteredAt() != null
                ? unit.getStateEnteredAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                : LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        double loadKg = unit.getCurrentLoadKg();

        LuggageDeposit deposit = unit.getActiveDeposit();
        String hasDeposit = (deposit != null) ? "1" : "0";

        StringBuilder sb = new StringBuilder();
        sb.append(unitType).append("|")
                .append(unit.getUnitId()).append("|")
                .append(unit.getSize().name()).append("|")
                .append(stateCode).append("|")
                .append(stateEnteredAt).append("|")
                .append(loadKg).append("|")
                .append(extra1).append("|")
                .append(extra2).append("|")
                .append(hasDeposit);

        if (deposit != null) {
            DigitalPass pass = deposit.getDigitalPass();
            LuggageItem item = deposit.getItem();
            sb.append("|").append(pass.getTicketCode())
                    .append("|").append(pass.getSaltHex())
                    .append("|").append(pass.getPinHashHex())
                    .append("|").append(pass.getFailedAttempts())
                    .append("|").append(pass.isLocked() ? "1" : "0")
                    .append("|").append(item.getOwnerPhone())
                    .append("|").append(item.getBagCount())
                    .append("|").append(item.getWeightKg())
                    .append("|").append(item.getCategory().name())
                    .append("|").append(item.getSecuritySealTag())
                    .append("|").append(deposit.getCheckInTime().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        }

        return sb.toString();
    }

    private StorageUnit deserializeUnit(String line) {
        String[] parts = line.split("\\|", -1);
        if (parts.length < 9) {
            return null;
        }

        String unitType = parts[0];
        String unitId = parts[1];
        UnitSize size = UnitSize.valueOf(parts[2]);
        String stateCode = parts[3];
        LocalDateTime stateEnteredAt = LocalDateTime.parse(parts[4], DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        double loadKg = Double.parseDouble(parts[5]);
        double extra1 = Double.parseDouble(parts[6]);
        double extra2 = Double.parseDouble(parts[7]);
        boolean hasDeposit = "1".equals(parts[8]);

        StorageUnit unit;
        if ("COLD".equalsIgnoreCase(unitType)) {
            unit = new ColdStorageUnit(unitId, size, extra1, extra2);
        } else if ("VAULT".equalsIgnoreCase(unitType)) {
            unit = new SecureVaultLocker(unitId, size);
        } else {
            unit = new StandardLocker(unitId, size);
        }

        unit.setStateEnteredAt(stateEnteredAt);
        unit.setCurrentLoadKg(loadKg);
        unit.setCurrentState(reconstituteState(stateCode));

        if (hasDeposit && parts.length >= 20) {
            String ticketCode = parts[9];
            String saltHex = parts[10];
            String pinHashHex = parts[11];
            int failedAttempts = Integer.parseInt(parts[12]);
            boolean locked = "1".equals(parts[13]);
            String ownerPhone = parts[14];
            int bagCount = Integer.parseInt(parts[15]);
            double weightKg = Double.parseDouble(parts[16]);
            ItemCategory category = ItemCategory.valueOf(parts[17]);
            String sealTag = parts[18];
            LocalDateTime checkInTime = LocalDateTime.parse(parts[19], DateTimeFormatter.ISO_LOCAL_DATE_TIME);

            DigitalPass pass = DigitalPass.reconstitute(ticketCode, saltHex, pinHashHex, failedAttempts, locked);
            LuggageItem item = new LuggageItem(ownerPhone, bagCount, weightKg, category, sealTag);
            LuggageDeposit deposit = new LuggageDeposit(pass, item, checkInTime, unitId);
            unit.setActiveDeposit(deposit);
        }

        return unit;
    }

    private LockerState reconstituteState(String stateCode) {
        return switch (stateCode) {
            case "AWAITING_DROP_OFF" -> new AwaitingDropOffState();
            case "OCCUPIED_SECURED" -> new OccupiedSecuredState();
            case "DOOR_AJAR_ALERT" -> new DoorAjarAlertState();
            case "TAMPER_LOCKOUT" -> new TamperLockoutState();
            case "MAINTENANCE" -> new MaintenanceState();
            default -> new AvailableState();
        };
    }
}
