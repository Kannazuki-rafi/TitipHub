package com.titip.application.service;

import com.titip.application.payment.AutomatedPaymentGateway;
import com.titip.application.payment.PaymentMethod;
import com.titip.application.payment.PaymentReceipt;
import com.titip.application.pricing.AutoBestRateStrategy;
import com.titip.application.pricing.HighSecurityVaultStrategy;
import com.titip.application.pricing.TariffStrategy;
import com.titip.domain.exception.LockerFullException;
import com.titip.domain.exception.SecurityLockoutException;
import com.titip.domain.exception.StorageDomainException;
import com.titip.domain.model.*;
import com.titip.domain.state.AwaitingDropOffState;
import com.titip.infrastructure.persistence.AuditLedgerRepository;
import com.titip.infrastructure.persistence.StorageUnitRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

public class StorageOrchestratorService {
    private final StorageUnitRepository unitRepository;
    private final AuditLedgerRepository auditLedgerRepository;
    private final TariffStrategy standardStrategy;
    private final TariffStrategy vaultStrategy;
    private final AutomatedPaymentGateway paymentGateway;
    private final List<StorageEventListener> listeners = new CopyOnWriteArrayList<>();
    private final List<StorageUnit> units = new ArrayList<>();

    public StorageOrchestratorService(StorageUnitRepository unitRepository, AuditLedgerRepository auditLedgerRepository) {
        this.unitRepository = Objects.requireNonNull(unitRepository);
        this.auditLedgerRepository = Objects.requireNonNull(auditLedgerRepository);
        this.standardStrategy = new AutoBestRateStrategy();
        this.vaultStrategy = new HighSecurityVaultStrategy();
        this.paymentGateway = new AutomatedPaymentGateway();

        initializeUnits();
    }

    private synchronized void initializeUnits() {
        units.clear();
        List<StorageUnit> loaded = unitRepository.loadAll();
        if (loaded != null && !loaded.isEmpty()) {
            units.addAll(loaded);
        } else {
            // Seed the 12 default units
            // S-01 to S-04 (Small)
            units.add(new StandardLocker("S-01", UnitSize.SMALL));
            units.add(new StandardLocker("S-02", UnitSize.SMALL));
            units.add(new StandardLocker("S-03", UnitSize.SMALL));
            units.add(new StandardLocker("S-04", UnitSize.SMALL));

            // M-01 to M-04 (Medium)
            units.add(new StandardLocker("M-01", UnitSize.MEDIUM));
            units.add(new StandardLocker("M-02", UnitSize.MEDIUM));
            units.add(new StandardLocker("M-03", UnitSize.MEDIUM));
            units.add(new StandardLocker("M-04", UnitSize.MEDIUM));

            // L-01 to L-02 (Large)
            units.add(new StandardLocker("L-01", UnitSize.LARGE));
            units.add(new StandardLocker("L-02", UnitSize.LARGE));

            // C-01 (Cold Storage, Medium)
            units.add(new ColdStorageUnit("C-01", UnitSize.MEDIUM));

            // V-01 (Vault, Vault Size)
            units.add(new SecureVaultLocker("V-01", UnitSize.VAULT));

            unitRepository.saveAll(units);
            auditLedgerRepository.appendEntry("SYSTEM_INITIALIZED", "SYSTEM", "-", "Default 12 smart lockers initialized.");
        }
    }

    public synchronized LuggageDeposit processSelfServiceCheckIn(LuggageItem item, UnitSize preferredSize, String raw6DigitPin) {
        StorageUnit target = null;
        for (StorageUnit u : units) {
            if (u.isAvailable() && u.getSize() == preferredSize && u.supportsCategory(item.getCategory())) {
                target = u;
                break;
            }
        }

        if (target == null) {
            for (StorageUnit u : units) {
                if (u.isAvailable() && u.getSize().getMaxWeightKg() >= item.getWeightKg() && u.supportsCategory(item.getCategory())) {
                    target = u;
                    break;
                }
            }
        }

        if (target == null) {
            throw new LockerFullException("No available bay matching requested size " + preferredSize + " and category " + item.getCategory().getDisplayName());
        }

        DigitalPass pass = DigitalPass.issueNew(raw6DigitPin);
        LuggageDeposit deposit = new LuggageDeposit(pass, item, LocalDateTime.now(), target.getUnitId());

        target.assignDeposit(deposit);
        unitRepository.saveAll(units);

        auditLedgerRepository.appendEntry("DEPOSIT_CREATED", target.getUnitId(), pass.getTicketCode(),
                String.format("Luggage check-in: %s, %.1f kg, Seal: %s", item.getCategory().name(), item.getWeightKg(), item.getSecuritySealTag()));

        notifyUnitUpdated(target);
        return deposit;
    }

    public synchronized void confirmPhysicalDoorLatched(String unitId) {
        StorageUnit unit = findUnitById(unitId);
        if (unit == null) {
            throw new StorageDomainException("Unit not found: " + unitId);
        }

        unit.confirmDoorClosed();
        unitRepository.saveAll(units);

        String ticket = (unit.getActiveDeposit() != null) ? unit.getActiveDeposit().getDigitalPass().getTicketCode() : "-";
        auditLedgerRepository.appendEntry("DOOR_LATCHED", unit.getUnitId(), ticket, "Door securely latched and locked.");

        notifyUnitUpdated(unit);
    }

    public synchronized BigDecimal quoteCheckoutFee(String ticketCode) {
        StorageUnit unit = findUnitByTicketCode(ticketCode);
        if (unit == null || unit.getActiveDeposit() == null) {
            throw new StorageDomainException("No active deposit found for ticket code: " + ticketCode);
        }

        LuggageDeposit dep = unit.getActiveDeposit();
        TariffStrategy strategy = getStrategyForUnit(unit);
        return strategy.calculateFee(unit, dep.getCheckInTime(), LocalDateTime.now());
    }

    public synchronized String quoteAppliedRuleSummary(String ticketCode) {
        StorageUnit unit = findUnitByTicketCode(ticketCode);
        if (unit == null || unit.getActiveDeposit() == null) {
            throw new StorageDomainException("No active deposit found for ticket code: " + ticketCode);
        }

        LuggageDeposit dep = unit.getActiveDeposit();
        TariffStrategy strategy = getStrategyForUnit(unit);
        return strategy.getAppliedRuleSummary(dep.getCheckInTime(), LocalDateTime.now(), unit);
    }

    public synchronized PaymentReceipt processSelfServiceCheckOut(String ticketCode, String raw6DigitPin, PaymentMethod method) {
        StorageUnit unit = findUnitByTicketCode(ticketCode);
        if (unit == null || unit.getActiveDeposit() == null) {
            throw new StorageDomainException("No active deposit found for ticket: " + ticketCode);
        }

        LuggageDeposit dep = unit.getActiveDeposit();
        TariffStrategy strategy = getStrategyForUnit(unit);
        LocalDateTime now = LocalDateTime.now();
        BigDecimal amount = strategy.calculateFee(unit, dep.getCheckInTime(), now);
        String ruleSummary = strategy.getAppliedRuleSummary(dep.getCheckInTime(), now, unit);

        try {
            unit.releaseDeposit(raw6DigitPin);
        } catch (SecurityLockoutException e) {
            unitRepository.saveAll(units);
            auditLedgerRepository.appendEntry("TAMPER_LOCKOUT", unit.getUnitId(), ticketCode,
                    "Bay locked out due to 3 consecutive invalid PIN attempts.");
            notifyAlertRaised(unit.getUnitId(), "TAMPER_LOCKOUT", "Unit " + unit.getUnitId() + " entered tamper lockout.");
            notifyUnitUpdated(unit);
            throw e;
        }

        PaymentReceipt receipt = paymentGateway.settle(ticketCode, amount, method, ruleSummary);
        unitRepository.saveAll(units);

        auditLedgerRepository.appendEntry("PAYMENT_SETTLED", unit.getUnitId(), ticketCode,
                String.format("Payment %s settled: IDR %,d via %s", receipt.getTransactionRef(), amount.longValue(), method.getLabel()));
        auditLedgerRepository.appendEntry("ITEM_RETRIEVED", unit.getUnitId(), ticketCode, "Bay unlocked and goods retrieved by traveler.");

        notifyUnitUpdated(unit);
        return receipt;
    }

    public synchronized void resolveStaffAlert(String unitId, String staffId) {
        StorageUnit unit = findUnitById(unitId);
        if (unit == null) {
            throw new StorageDomainException("Unit not found: " + unitId);
        }

        unit.resolveAlert(staffId);
        unitRepository.saveAll(units);

        String ticket = (unit.getActiveDeposit() != null) ? unit.getActiveDeposit().getDigitalPass().getTicketCode() : "-";
        auditLedgerRepository.appendEntry("STAFF_ALERT_RESOLVED", unit.getUnitId(), ticket, "Alert resolved by staff ID: " + staffId);

        notifyUnitUpdated(unit);
    }

    public synchronized void setUnitMaintenance(String unitId, boolean enabled) {
        StorageUnit unit = findUnitById(unitId);
        if (unit == null) {
            throw new StorageDomainException("Unit not found: " + unitId);
        }

        unit.setMaintenance(enabled);
        unitRepository.saveAll(units);

        auditLedgerRepository.appendEntry("MAINTENANCE_TOGGLED", unit.getUnitId(), "-", "Maintenance mode set to: " + enabled);
        notifyUnitUpdated(unit);
    }

    public synchronized void triggerDoorAjarTimeout(String unitId) {
        StorageUnit unit = findUnitById(unitId);
        if (unit != null && unit.getCurrentState() instanceof AwaitingDropOffState) {
            unit.triggerSecurityLock("Door ajar timeout (>90s)");
            unitRepository.saveAll(units);
            String ticket = (unit.getActiveDeposit() != null) ? unit.getActiveDeposit().getDigitalPass().getTicketCode() : "-";
            auditLedgerRepository.appendEntry("DOOR_AJAR_TIMEOUT", unit.getUnitId(), ticket, "Door remained open past 90-second safety window.");
            notifyAlertRaised(unit.getUnitId(), "DOOR_AJAR_ALERT", "Unit " + unitId + " door left open past 90s.");
            notifyUnitUpdated(unit);
        }
    }

    public synchronized void simulateDoorLeftOpen(String unitId) {
        triggerDoorAjarTimeout(unitId);
    }

    public synchronized StorageUnit findUnitById(String unitId) {
        for (StorageUnit u : units) {
            if (u.getUnitId().equalsIgnoreCase(unitId)) {
                return u;
            }
        }
        return null;
    }

    public synchronized StorageUnit findUnitByTicketCode(String ticketCode) {
        if (ticketCode == null) return null;
        String normalized = ticketCode.trim();
        for (StorageUnit u : units) {
            if (u.getActiveDeposit() != null &&
                    u.getActiveDeposit().getDigitalPass().getTicketCode().equalsIgnoreCase(normalized)) {
                return u;
            }
        }
        return null;
    }

    public synchronized List<StorageUnit> getAllUnits() {
        return new ArrayList<>(units);
    }

    public TariffStrategy getStrategyForUnit(StorageUnit unit) {
        if (unit instanceof SecureVaultLocker) {
            return vaultStrategy;
        }
        return standardStrategy;
    }

    public void addListener(StorageEventListener listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    public void removeListener(StorageEventListener listener) {
        listeners.remove(listener);
    }

    private void notifyUnitUpdated(StorageUnit unit) {
        for (StorageEventListener listener : listeners) {
            try {
                listener.onUnitUpdated(unit);
            } catch (Exception e) {
                System.err.println("Listener notification error: " + e.getMessage());
            }
        }
    }

    private void notifyAlertRaised(String unitId, String alertType, String message) {
        for (StorageEventListener listener : listeners) {
            try {
                listener.onAlertRaised(unitId, alertType, message);
            } catch (Exception e) {
                System.err.println("Listener alert error: " + e.getMessage());
            }
        }
    }

    public AuditLedgerRepository getAuditLedgerRepository() {
        return auditLedgerRepository;
    }

    public StorageUnitRepository getStorageUnitRepository() {
        return unitRepository;
    }
}
