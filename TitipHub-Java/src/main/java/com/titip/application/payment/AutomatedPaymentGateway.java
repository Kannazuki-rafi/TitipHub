package com.titip.application.payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;

public class AutomatedPaymentGateway {
    private final Random random = new Random();

    public PaymentReceipt settle(String ticketCode, BigDecimal amount, PaymentMethod method, String appliedRuleSummary) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        int randDigits = 1000 + random.nextInt(9000);
        String transactionRef = "PAY-" + timestamp + "-" + randDigits;
        return new PaymentReceipt(transactionRef, ticketCode, amount, method, LocalDateTime.now(), appliedRuleSummary);
    }
}
