package com.titip;

import com.titip.application.pricing.AutoBestRateStrategy;
import com.titip.application.pricing.HighSecurityVaultStrategy;
import com.titip.domain.model.SecureVaultLocker;
import com.titip.domain.model.StandardLocker;
import com.titip.domain.model.UnitSize;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AutoBestRateStrategyTest {
    private AutoBestRateStrategy standardStrategy;
    private HighSecurityVaultStrategy vaultStrategy;
    private StandardLocker mediumLocker;
    private SecureVaultLocker vaultLocker;

    @BeforeEach
    void setUp() {
        standardStrategy = new AutoBestRateStrategy();
        vaultStrategy = new HighSecurityVaultStrategy();
        mediumLocker = new StandardLocker("M-01", UnitSize.MEDIUM); // Hourly: 18,000
        vaultLocker = new SecureVaultLocker("V-01", UnitSize.VAULT); // Hourly: 35,000 * 1.5 = 52,500
    }

    @Test
    @DisplayName("Grace period under or equal to 10 minutes is completely free (0 IDR)")
    void testGracePeriod() {
        LocalDateTime checkIn = LocalDateTime.now();
        LocalDateTime checkOut5Min = checkIn.plusMinutes(5);
        LocalDateTime checkOut10Min = checkIn.plusMinutes(10);

        assertEquals(BigDecimal.ZERO, standardStrategy.calculateFee(mediumLocker, checkIn, checkOut5Min));
        assertEquals(BigDecimal.ZERO, standardStrategy.calculateFee(mediumLocker, checkIn, checkOut10Min));
        assertEquals(BigDecimal.ZERO, vaultStrategy.calculateFee(vaultLocker, checkIn, checkOut10Min));
    }

    @Test
    @DisplayName("Hourly billing rounds up elapsed minutes to the nearest full hour")
    void testHourlyBilling() {
        LocalDateTime checkIn = LocalDateTime.now();

        // 15 minutes (> 10 min grace period) -> 1 billable hour = 18,000 IDR
        LocalDateTime checkOut15Min = checkIn.plusMinutes(15);
        assertEquals(new BigDecimal("18000"), standardStrategy.calculateFee(mediumLocker, checkIn, checkOut15Min));

        // 65 minutes -> 2 billable hours = 36,000 IDR
        LocalDateTime checkOut65Min = checkIn.plusMinutes(65);
        assertEquals(new BigDecimal("36000"), standardStrategy.calculateFee(mediumLocker, checkIn, checkOut65Min));

        // 3 hours exactly -> 54,000 IDR
        LocalDateTime checkOut3Hours = checkIn.plusHours(3);
        assertEquals(new BigDecimal("54000"), standardStrategy.calculateFee(mediumLocker, checkIn, checkOut3Hours));
    }

    @Test
    @DisplayName("24-hour flat-rate cap caps fees at 8 hours of hourly rate per 24h block")
    void testDailyCap() {
        LocalDateTime checkIn = LocalDateTime.now();
        // Medium hourly = 18,000. Daily cap = 18,000 * 8 = 144,000 IDR.

        // 10 hours: without cap = 180,000. With cap = 144,000 IDR.
        LocalDateTime checkOut10Hours = checkIn.plusHours(10);
        assertEquals(new BigDecimal("144000"), standardStrategy.calculateFee(mediumLocker, checkIn, checkOut10Hours));

        // 24 hours: capped at 144,000 IDR
        LocalDateTime checkOut24Hours = checkIn.plusHours(24);
        assertEquals(new BigDecimal("144000"), standardStrategy.calculateFee(mediumLocker, checkIn, checkOut24Hours));

        // 26 hours (1 day + 2 hours): (1 * 144,000) + (2 * 18,000) = 180,000 IDR
        LocalDateTime checkOut26Hours = checkIn.plusHours(26);
        assertEquals(new BigDecimal("180000"), standardStrategy.calculateFee(mediumLocker, checkIn, checkOut26Hours));

        // 34 hours (1 day + 10 hours): (1 * 144,000) + min(10 * 18,000, 144,000) = 288,000 IDR
        LocalDateTime checkOut34Hours = checkIn.plusHours(34);
        assertEquals(new BigDecimal("288000"), standardStrategy.calculateFee(mediumLocker, checkIn, checkOut34Hours));
    }

    @Test
    @DisplayName("HighSecurityVaultStrategy adds 15,000 IDR flat tamper insurance")
    void testVaultTamperInsurance() {
        LocalDateTime checkIn = LocalDateTime.now();
        LocalDateTime checkOut2Hours = checkIn.plusHours(2);

        // Vault hourly rate = 35,000 * 1.50 = 52,500 IDR
        // 2 hours base = 105,000 IDR + 15,000 insurance = 120,000 IDR
        BigDecimal expected = new BigDecimal("120000");
        assertEquals(expected, vaultStrategy.calculateFee(vaultLocker, checkIn, checkOut2Hours));
    }
}
