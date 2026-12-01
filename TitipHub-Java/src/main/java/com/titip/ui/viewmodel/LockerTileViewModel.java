package com.titip.ui.viewmodel;

import com.titip.domain.model.ColdStorageUnit;
import com.titip.domain.model.StorageUnit;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class LockerTileViewModel {
    private final StringProperty unitId = new SimpleStringProperty();
    private final StringProperty unitType = new SimpleStringProperty();
    private final StringProperty unitSize = new SimpleStringProperty();
    private final StringProperty stateCode = new SimpleStringProperty();
    private final StringProperty statusBadgeText = new SimpleStringProperty();
    private final StringProperty colorHex = new SimpleStringProperty();
    private final StringProperty ticketCode = new SimpleStringProperty();
    private final StringProperty weightText = new SimpleStringProperty();
    private final StringProperty temperatureText = new SimpleStringProperty();

    public LockerTileViewModel(StorageUnit unit) {
        updateFromUnit(unit);
    }

    public void updateFromUnit(StorageUnit unit) {
        this.unitId.set(unit.getUnitId());
        this.unitType.set(unit.getUnitTypeLabel());
        this.unitSize.set(unit.getSize().name() + " (" + unit.getSize().getMaxWeightKg() + " kg max)");
        this.stateCode.set(unit.getCurrentState().getStateCode());

        String state = unit.getCurrentState().getStateCode();
        switch (state) {
            case "AVAILABLE" -> {
                this.statusBadgeText.set("AVAILABLE");
                this.colorHex.set("#10B981"); // Emerald
                this.ticketCode.set("Vacant");
                this.weightText.set("0.0 kg");
            }
            case "AWAITING_DROP_OFF" -> {
                this.statusBadgeText.set("DROP-OFF PENDING");
                this.colorHex.set("#3B82F6"); // Sky Blue
                this.ticketCode.set(unit.getActiveDeposit() != null ? unit.getActiveDeposit().getDigitalPass().getTicketCode() : "-");
                this.weightText.set(String.format("%.1f kg", unit.getCurrentLoadKg()));
            }
            case "OCCUPIED_SECURED" -> {
                this.statusBadgeText.set("SECURED");
                this.colorHex.set("#4F46E5"); // Slate Indigo
                this.ticketCode.set(unit.getActiveDeposit() != null ? unit.getActiveDeposit().getDigitalPass().getTicketCode() : "-");
                this.weightText.set(String.format("%.1f kg", unit.getCurrentLoadKg()));
            }
            case "DOOR_AJAR_ALERT" -> {
                this.statusBadgeText.set("DOOR AJAR ALERT");
                this.colorHex.set("#F59E0B"); // Amber
                this.ticketCode.set(unit.getActiveDeposit() != null ? unit.getActiveDeposit().getDigitalPass().getTicketCode() : "OPEN");
                this.weightText.set(String.format("%.1f kg", unit.getCurrentLoadKg()));
            }
            case "TAMPER_LOCKOUT" -> {
                this.statusBadgeText.set("TAMPER LOCKOUT");
                this.colorHex.set("#EF4444"); // Crimson
                this.ticketCode.set(unit.getActiveDeposit() != null ? unit.getActiveDeposit().getDigitalPass().getTicketCode() : "LOCKED");
                this.weightText.set(String.format("%.1f kg", unit.getCurrentLoadKg()));
            }
            case "MAINTENANCE" -> {
                this.statusBadgeText.set("MAINTENANCE");
                this.colorHex.set("#6B7280"); // Neutral Gray
                this.ticketCode.set("Offline");
                this.weightText.set("-");
            }
            default -> {
                this.statusBadgeText.set(state);
                this.colorHex.set("#6B7280");
                this.ticketCode.set("-");
                this.weightText.set("-");
            }
        }

        if (unit instanceof ColdStorageUnit cold) {
            this.temperatureText.set(String.format("%.1f°C (Target: %.1f°C)", cold.getCurrentTempCelsius(), cold.getTargetTempCelsius()));
        } else {
            this.temperatureText.set("Ambient Temp");
        }
    }

    public StringProperty unitIdProperty() {
        return unitId;
    }

    public StringProperty unitTypeProperty() {
        return unitType;
    }

    public StringProperty unitSizeProperty() {
        return unitSize;
    }

    public StringProperty stateCodeProperty() {
        return stateCode;
    }

    public StringProperty statusBadgeTextProperty() {
        return statusBadgeText;
    }

    public StringProperty colorHexProperty() {
        return colorHex;
    }

    public StringProperty ticketCodeProperty() {
        return ticketCode;
    }

    public StringProperty weightTextProperty() {
        return weightText;
    }

    public StringProperty temperatureTextProperty() {
        return temperatureText;
    }

    public String getUnitId() {
        return unitId.get();
    }

    public String getUnitType() {
        return unitType.get();
    }

    public String getUnitSize() {
        return unitSize.get();
    }

    public String getStateCode() {
        return stateCode.get();
    }

    public String getStatusBadgeText() {
        return statusBadgeText.get();
    }

    public String getColorHex() {
        return colorHex.get();
    }

    public String getTicketCode() {
        return ticketCode.get();
    }

    public String getWeightText() {
        return weightText.get();
    }

    public String getTemperatureText() {
        return temperatureText.get();
    }
}
