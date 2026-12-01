package com.titip.infrastructure.concurrent;

import com.titip.application.service.StorageOrchestratorService;
import com.titip.domain.model.ColdStorageUnit;
import com.titip.domain.model.LuggageDeposit;
import com.titip.domain.model.StorageUnit;
import com.titip.domain.state.AwaitingDropOffState;
import javafx.application.Platform;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public class StorageWatchdogService {
    private final StorageOrchestratorService orchestrator;
    private ScheduledExecutorService scheduler;
    private volatile Consumer<String> alertConsumer;
    private final Set<String> activeAlertKeys = ConcurrentHashMap.newKeySet();

    public StorageWatchdogService(StorageOrchestratorService orchestrator) {
        this.orchestrator = Objects.requireNonNull(orchestrator);
    }

    public void setAlertConsumer(Consumer<String> consumer) {
        this.alertConsumer = consumer;
    }

    public synchronized void start() {
        if (scheduler != null && !scheduler.isShutdown()) {
            return;
        }

        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "titiphub-watchdog");
            t.setDaemon(true);
            return t;
        });

        scheduler.scheduleWithFixedDelay(this::runSafetySweepSafely, 5, 15, TimeUnit.SECONDS);
    }

    public synchronized void stop() {
        if (scheduler != null) {
            scheduler.shutdownNow();
            scheduler = null;
        }
    }

    private void runSafetySweepSafely() {
        try {
            runSafetySweep();
        } catch (Exception e) {
            System.err.println("Error in watchdog safety sweep: " + e.getMessage());
        }
    }

    public void runSafetySweep() {
        LocalDateTime now = LocalDateTime.now();
        List<StorageUnit> units = orchestrator.getAllUnits();

        for (StorageUnit unit : units) {
            // 1. Door Ajar Detection (> 90 seconds in AwaitingDropOffState)
            if (unit.getCurrentState() instanceof AwaitingDropOffState) {
                if (unit.getStateEnteredAt() != null) {
                    long secondsInState = Duration.between(unit.getStateEnteredAt(), now).getSeconds();
                    if (secondsInState > 90) {
                        orchestrator.triggerDoorAjarTimeout(unit.getUnitId());
                        dispatchAlert("DOOR AJAR ALERT: Unit " + unit.getUnitId() + " door left open past 90s!");
                    }
                }
            }

            // 2. Overdue Stay Warning (> 24 hours active deposit)
            LuggageDeposit deposit = unit.getActiveDeposit();
            String overdueKey = "OVERDUE:" + unit.getUnitId();
            if (deposit != null) {
                long hoursStored = Duration.between(deposit.getCheckInTime(), now).toHours();
                if (hoursStored >= 24) {
                    dispatchAlertOnce(overdueKey, "OVERDUE STAY WARNING: Bay " + unit.getUnitId()
                            + " active deposit > 24h (" + hoursStored + " hrs).");
                }
            } else {
                activeAlertKeys.remove(overdueKey);
            }

            // 3. Cold Unit Temperature Guard. Alert once per unsafe period.
            if (unit instanceof ColdStorageUnit cold) {
                String temperatureKey = "COLD_TEMP:" + unit.getUnitId();
                if (!cold.isTemperatureSafe()) {
                    dispatchAlertOnce(temperatureKey, String.format(
                            "COLD TEMP ALERT: Bay %s temperature breached (%.1f C > %.1f C safe limit)!",
                            cold.getUnitId(), cold.getCurrentTempCelsius(), cold.getTargetTempCelsius() + 3.0));
                } else {
                    activeAlertKeys.remove(temperatureKey);
                }
            }
        }
    }

    private void dispatchAlertOnce(String key, String message) {
        if (activeAlertKeys.add(key)) {
            dispatchAlert(message);
        }
    }

    private void dispatchAlert(String message) {
        Consumer<String> consumer = alertConsumer;
        if (consumer == null) {
            return;
        }

        try {
            // UI callbacks must run on the JavaFX Application Thread.
            Platform.runLater(() -> consumer.accept(message));
        } catch (IllegalStateException e) {
            // Toolkit is not initialized (for example, in headless tests).
            consumer.accept(message);
        }
    }
}
