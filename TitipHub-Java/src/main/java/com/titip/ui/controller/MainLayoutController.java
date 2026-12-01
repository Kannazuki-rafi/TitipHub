package com.titip.ui.controller;

import com.titip.application.service.StorageEventListener;
import com.titip.application.service.StorageOrchestratorService;
import com.titip.domain.model.StorageUnit;
import com.titip.infrastructure.concurrent.StorageWatchdogService;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class MainLayoutController implements StorageEventListener {
    private static final String DEFAULT_STAFF_PASSKEY = "ADMIN123";

    @FXML private Label lblTelemetryAvailable;
    @FXML private Label lblTelemetrySecured;
    @FXML private Label lblTelemetryAlerts;
    @FXML private Label lblClock;

    @FXML private ToggleButton btnKioskMode;
    @FXML private ToggleButton btnStaffMode;
    @FXML private ToggleGroup modeToggleGroup;

    @FXML private StackPane contentArea;

    private StorageOrchestratorService orchestrator;
    private StorageWatchdogService watchdog;

    private Parent kioskView;
    private KioskController kioskController;

    private Parent staffView;
    private StaffDashboardController staffController;

    private Parent auditView;
    private AuditLedgerController auditController;

    private Timeline clockTimeline;

    public void init(StorageOrchestratorService orchestrator, StorageWatchdogService watchdog) {
        this.orchestrator = orchestrator;
        this.watchdog = watchdog;
        this.orchestrator.addListener(this);

        if (this.watchdog != null) {
            this.watchdog.setAlertConsumer(msg -> {
                if (staffController != null) {
                    staffController.appendLog("[WATCHDOG] " + msg);
                }
            });
        }

        startClock();
        loadViews();
        updateTelemetry();
        showKioskView();
    }

    private void startClock() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm:ss");
        clockTimeline = new Timeline(new KeyFrame(Duration.seconds(1), event -> {
            lblClock.setText(LocalDateTime.now().format(formatter));
        }));
        clockTimeline.setCycleCount(Animation.INDEFINITE);
        clockTimeline.play();
    }

    private void loadViews() {
        try {
            // 1. Kiosk View
            FXMLLoader kioskLoader = new FXMLLoader(getClass().getResource("/com/titip/views/kiosk_view.fxml"));
            kioskView = kioskLoader.load();
            kioskController = kioskLoader.getController();
            kioskController.setOrchestrator(orchestrator);

            // 2. Staff View
            FXMLLoader staffLoader = new FXMLLoader(getClass().getResource("/com/titip/views/staff_dashboard.fxml"));
            staffView = staffLoader.load();
            staffController = staffLoader.getController();
            staffController.setMainController(this);
            staffController.setOrchestrator(orchestrator);

            // 3. Audit View
            FXMLLoader auditLoader = new FXMLLoader(getClass().getResource("/com/titip/views/audit_view.fxml"));
            auditView = auditLoader.load();
            auditController = auditLoader.getController();
            auditController.setMainController(this);
            auditController.setOrchestrator(orchestrator);

        } catch (IOException e) {
            throw new RuntimeException("Failed to load FXML layout views: " + e.getMessage(), e);
        }
    }

    public void updateTelemetry() {
        if (orchestrator == null) return;
        List<StorageUnit> units = orchestrator.getAllUnits();

        long availableCount = units.stream().filter(u -> "AVAILABLE".equals(u.getCurrentState().getStateCode())).count();
        long securedCount = units.stream().filter(u -> "OCCUPIED_SECURED".equals(u.getCurrentState().getStateCode())).count();
        long alertCount = units.stream().filter(u -> {
            String code = u.getCurrentState().getStateCode();
            return "DOOR_AJAR_ALERT".equals(code) || "TAMPER_LOCKOUT".equals(code);
        }).count();

        lblTelemetryAvailable.setText("Available: " + availableCount);
        lblTelemetrySecured.setText("Secured: " + securedCount);
        lblTelemetryAlerts.setText("Alerts: " + alertCount);

        if (alertCount > 0) {
            lblTelemetryAlerts.getStyleClass().removeAll("pill-amber");
            if (!lblTelemetryAlerts.getStyleClass().contains("pill-red")) {
                lblTelemetryAlerts.getStyleClass().add("pill-red");
            }
        } else {
            lblTelemetryAlerts.getStyleClass().removeAll("pill-red");
            if (!lblTelemetryAlerts.getStyleClass().contains("pill-amber")) {
                lblTelemetryAlerts.getStyleClass().add("pill-amber");
            }
        }
    }

    @FXML
    public void handleSwitchToKiosk() {
        showKioskView();
    }

    @FXML
    public void handleSwitchToStaff() {
        // Prompt for Staff Passkey
        TextInputDialog passkeyDialog = new TextInputDialog();
        passkeyDialog.setTitle("Staff Authentication");
        passkeyDialog.setHeaderText("Staff Console Access Control");
        passkeyDialog.setContentText("Enter Passkey (Default: " + DEFAULT_STAFF_PASSKEY + "):");

        passkeyDialog.showAndWait().ifPresentOrElse(passkey -> {
            if (DEFAULT_STAFF_PASSKEY.equals(passkey.trim())) {
                showStaffDashboard();
            } else {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Access Denied");
                alert.setHeaderText("Invalid Staff Passkey");
                alert.setContentText("Authentication failed. Access is restricted to authorized personnel.");
                alert.showAndWait();
                btnKioskMode.setSelected(true);
            }
        }, () -> {
            btnKioskMode.setSelected(true);
        });
    }

    public void showKioskView() {
        btnKioskMode.setSelected(true);
        contentArea.getChildren().setAll(kioskView);
    }

    public void showStaffDashboard() {
        btnStaffMode.setSelected(true);
        if (staffController != null) {
            staffController.refreshAllTiles();
        }
        contentArea.getChildren().setAll(staffView);
    }

    public void showAuditView() {
        btnStaffMode.setSelected(true);
        if (auditController != null) {
            auditController.loadData();
        }
        contentArea.getChildren().setAll(auditView);
    }

    @Override
    public void onUnitUpdated(StorageUnit unit) {
        Platform.runLater(this::updateTelemetry);
    }

    @Override
    public void onAlertRaised(String unitId, String alertType, String message) {
        Platform.runLater(this::updateTelemetry);
    }

    public void shutdown() {
        if (clockTimeline != null) {
            clockTimeline.stop();
        }
    }
}
