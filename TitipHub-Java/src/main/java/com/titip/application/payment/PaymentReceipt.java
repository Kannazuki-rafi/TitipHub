package com.titip.application.payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public final class PaymentReceipt {
    private final String transactionRef;
    private final String ticketCode;
    private final BigDecimal amount;
    private final PaymentMethod paymentMethod;
    private final LocalDateTime settlementTime;
    private final String appliedRuleSummary;

    public PaymentReceipt(String transactionRef, String ticketCode, BigDecimal amount, PaymentMethod paymentMethod, LocalDateTime settlementTime, String appliedRuleSummary) {
        this.transactionRef = Objects.requireNonNull(transactionRef, "transactionRef must not be null");
        this.ticketCode = Objects.requireNonNull(ticketCode, "ticketCode must not be null");
        this.amount = Objects.requireNonNull(amount, "amount must not be null");
        this.paymentMethod = Objects.requireNonNull(paymentMethod, "paymentMethod must not be null");
        this.settlementTime = Objects.requireNonNull(settlementTime, "settlementTime must not be null");
        this.appliedRuleSummary = (appliedRuleSummary == null || appliedRuleSummary.isEmpty()) ? "Standard Auto-Rate" : appliedRuleSummary;
    }

    public String getTransactionRef() {
        return transactionRef;
    }

    public String getTicketCode() {
        return ticketCode;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public LocalDateTime getSettlementTime() {
        return settlementTime;
    }

    public String getAppliedRuleSummary() {
        return appliedRuleSummary;
    }

    public String getFormattedSettlementTime() {
        return settlementTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    @Override
    public String toString() {
        return "PaymentReceipt{" +
                "ref='" + transactionRef + '\'' +
                ", ticket='" + ticketCode + '\'' +
                ", amount=" + amount +
                ", method=" + paymentMethod +
                ", time=" + settlementTime +
                '}';
    }
}
