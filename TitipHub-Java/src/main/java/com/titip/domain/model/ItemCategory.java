package com.titip.domain.model;

public enum ItemCategory {
    STANDARD_LUGGAGE("Standard Luggage"),
    PERISHABLE_GOODS("Perishable Goods"),
    HIGH_VALUE_ELECTRONICS_DOCS("High-Value Electronics & Docs");

    private final String displayName;

    ItemCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
