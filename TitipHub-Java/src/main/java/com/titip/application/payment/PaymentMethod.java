package com.titip.application.payment;

public enum PaymentMethod {
    QRIS_INSTANT("QRIS Instant Settlement"),
    E_WALLET("E-Wallet (GoPay / OVO / Dana)"),
    CONTACTLESS_CARD("Contactless NFC / EMV Card");

    private final String label;

    PaymentMethod(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
