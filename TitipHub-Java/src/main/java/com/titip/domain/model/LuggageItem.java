package com.titip.domain.model;

import java.util.Objects;
import java.util.Random;

public final class LuggageItem {
    private final String ownerPhone;
    private final int bagCount;
    private final double weightKg;
    private final ItemCategory category;
    private final String securitySealTag;

    public LuggageItem(String ownerPhone, int bagCount, double weightKg, ItemCategory category, String securitySealTag) {
        if (ownerPhone == null || ownerPhone.trim().isEmpty()) {
            throw new IllegalArgumentException("Owner phone number must not be blank.");
        }
        if (bagCount < 1) {
            throw new IllegalArgumentException("Bag count must be at least 1.");
        }
        if (weightKg <= 0) {
            throw new IllegalArgumentException("Weight must be greater than zero.");
        }
        if (category == null) {
            throw new IllegalArgumentException("Category must not be null.");
        }

        this.ownerPhone = ownerPhone.trim();
        this.bagCount = bagCount;
        this.weightKg = weightKg;
        this.category = category;

        if (securitySealTag == null || securitySealTag.trim().isEmpty()) {
            this.securitySealTag = "SEAL-" + (10000 + new Random().nextInt(90000));
        } else {
            this.securitySealTag = securitySealTag.trim();
        }
    }

    public String getOwnerPhone() {
        return ownerPhone;
    }

    public int getBagCount() {
        return bagCount;
    }

    public double getWeightKg() {
        return weightKg;
    }

    public ItemCategory getCategory() {
        return category;
    }

    public String getSecuritySealTag() {
        return securitySealTag;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        LuggageItem that = (LuggageItem) o;
        return bagCount == that.bagCount &&
                Double.compare(that.weightKg, weightKg) == 0 &&
                Objects.equals(ownerPhone, that.ownerPhone) &&
                category == that.category &&
                Objects.equals(securitySealTag, that.securitySealTag);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ownerPhone, bagCount, weightKg, category, securitySealTag);
    }

    @Override
    public String toString() {
        return "LuggageItem{" +
                "ownerPhone='" + ownerPhone + '\'' +
                ", bagCount=" + bagCount +
                ", weightKg=" + weightKg +
                ", category=" + category +
                ", securitySealTag='" + securitySealTag + '\'' +
                '}';
    }
}
