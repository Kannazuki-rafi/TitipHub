package com.titip.domain.model;

import java.time.LocalDateTime;
import java.util.Objects;

public final class LuggageDeposit {
    private final DigitalPass digitalPass;
    private final LuggageItem item;
    private final LocalDateTime checkInTime;
    private final String unitId;

    public LuggageDeposit(DigitalPass digitalPass, LuggageItem item, LocalDateTime checkInTime, String unitId) {
        this.digitalPass = Objects.requireNonNull(digitalPass, "digitalPass must not be null");
        this.item = Objects.requireNonNull(item, "item must not be null");
        this.checkInTime = Objects.requireNonNull(checkInTime, "checkInTime must not be null");
        this.unitId = Objects.requireNonNull(unitId, "unitId must not be null");
    }

    public DigitalPass getDigitalPass() {
        return digitalPass;
    }

    public LuggageItem getItem() {
        return item;
    }

    public LocalDateTime getCheckInTime() {
        return checkInTime;
    }

    public String getUnitId() {
        return unitId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        LuggageDeposit that = (LuggageDeposit) o;
        return Objects.equals(digitalPass.getTicketCode(), that.digitalPass.getTicketCode()) &&
                Objects.equals(unitId, that.unitId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(digitalPass.getTicketCode(), unitId);
    }

    @Override
    public String toString() {
        return "LuggageDeposit{" +
                "ticketCode='" + digitalPass.getTicketCode() + '\'' +
                ", unitId='" + unitId + '\'' +
                ", checkInTime=" + checkInTime +
                '}';
    }
}
