package com.titip.ui.controller;

import com.titip.application.service.ReportExportService;
import com.titip.application.service.StorageEventListener;
import com.titip.application.service.StorageOrchestratorService;
import com.titip.domain.model.AuditEntry;
import com.titip.domain.model.StorageUnit;
import com.titip.ui.viewmodel.LockerTileViewModel;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class StaffDashboardController implements StorageEventListener {

    @FXML private GridPane lockersGridPane;
    @FXML private Label lblSelectedUnitBanner;
    @FXML private ListView<String> alertListView;
    @FXML private Label lblActiveUnitDetails;
    @FXML private Button btnCloseDoor;
    @FXML private Button btnResolveLockout;
    @FXML private Button btnToggleMaintenance;
    @FXML private Button btnSimulateDoorAjar;
    @FXML private Button btnExportCsv;
    @FXML private Button btnOpenLedger;

    private StorageOrchestratorService orchestrator;
    private MainLayoutController mainController;
    private final ObservableList<String> alertItems = FXCollections.observableArrayList();
    private final Map<String, VBox> tileMap = new HashMap<>();
    private String selectedUnitId;

    public void setOrchestrator(StorageOrchestratorService orchestrator) {
        this.orchestrator = orchestrator;
        this.orchestrator.addListener(this);
        refreshAllTiles();
    }

    public void setMainController(MainLayoutController mainController) {
        this.mainController = mainController;
    }

    @FXML
    public void initialize() {
        alertListView.setItems(alertItems);
        alertItems.add("[" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")) + "] System telemetry online. Monitoring 12 smart lockers.");
    }

    public void refreshAllTiles() {
        if (orchestrator == null) return;
        lockersGridPane.getChildren().clear();
        tileMap.clear();

        List<StorageUnit> units = orchestrator.getAllUnits();
        int cols = 4;
        for (int i = 0; i < units.size(); i++) {
            StorageUnit unit = units.get(i);
            VBox tileNode = createLockerTile(unit);
            tileMap.put(unit.getUnitId(), tileNode);
            int row = i / cols;
            int col = i % cols;
            lockersGridPane.add(tileNode, col, row);
        }
    }

    private VBox createLockerTile(StorageUnit unit) {
        LockerTileViewModel vm = new LockerTileViewModel(unit);

        VBox tile = new VBox(6.0);
        tile.getStyleClass().add("locker-tile");
        tile.setStyle("-fx-border-color: " + vm.getColorHex() + "; -fx-border-width: 2px; -fx-background-color: #1e293b;");
        tile.setAlignment(Pos.TOP_LEFT);

        HBox topRow = new HBox(8.0);
        topRow.setAlignment(Pos.CENTER_LEFT);

        Label idLabel = new Label(vm.getUnitId());
        idLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 15px; -fx-text-fill: #f8fafc;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label badge = new Label(vm.getStatusBadgeText());
        badge.setStyle("-fx-background-color: " + vm.getColorHex() + "; -fx-text-fill: #ffffff; -fx-font-size: 9px; -fx-font-weight: bold; -fx-padding: 2px 6px; -fx-background-radius: 4px;");

        topRow.getChildren().addAll(idLabel, spacer, badge);

        Label typeLabel = new Label(vm.getUnitType() + " • " + unit.getSize().name());
        typeLabel.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px;");

        Label ticketLabel = new Label("Ticket: " + vm.getTicketCode());
        ticketLabel.setStyle("-fx-text-fill: #38bdf8; -fx-font-weight: 500; -fx-font-size: 11px;");

        Label weightLabel = new Label("Load: " + vm.getWeightText() + " | " + vm.getTemperatureText());
        weightLabel.setStyle("-fx-text-fill: #cbd5e1; -fx-font-size: 10px;");

        tile.getChildren().addAll(topRow, typeLabel, ticketLabel, weightLabel);

        tile.setOnMouseClicked(e -> selectUnit(unit.getUnitId()));
        return tile;
    }

    private void selectUnit(String unitId) {
        this.selectedUnitId = unitId;
        lblSelectedUnitBanner.setText("Selected Bay: " + unitId);

        StorageUnit unit = orchestrator.findUnitById(unitId);
        if (unit != null) {
            String depInfo = (unit.getActiveDeposit() != null)
                    ? "Active Ticket: " + unit.getActiveDeposit().getDigitalPass().getTicketCode() + " (" + unit.getActiveDeposit().getItem().getCategory().getDisplayName() + ")"
                    : "No active deposit";
            lblActiveUnitDetails.setText(String.format("Bay: %s [%s - %s]\nStatus: %s\nLoad: %.1f kg\n%s",
                    unit.getUnitId(), unit.getUnitTypeLabel(), unit.getSize(),
                    unit.getCurrentState().getStateCode(), unit.getCurrentLoadKg(), depInfo));
        }

        for (Map.Entry<String, VBox> entry : tileMap.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(unitId)) {
                entry.getValue().setStyle(entry.getValue().getStyle() + "; -fx-effect: dropshadow(three-pass-box, #38bdf8, 12, 0, 0, 0);");
            } else {
                StorageUnit u = orchestrator.findUnitById(entry.getKey());
                if (u != null) {
                    LockerTileViewModel vm = new LockerTileViewModel(u);
                    entry.getValue().setStyle("-fx-border-color: " + vm.getColorHex() + "; -fx-border-width: 2px; -fx-background-color: #1e293b;");
                }
            }
        }
    }

    @FXML
    private void handleCloseDoor() {
        if (selectedUnitId == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Error", "Please select a bay from the matrix first.");
            return;
        }

        try {
            orchestrator.confirmPhysicalDoorLatched(selectedUnitId);
            appendLog("Staff physically confirmed door closed & locked for bay " + selectedUnitId);
            selectUnit(selectedUnitId);
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Action Failed", e.getMessage());
        }
    }

    @FXML
    private void handleResolveLockout() {
        if (selectedUnitId == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Error", "Please select a bay from the matrix first.");
            return;
        }

        TextInputDialog dialog = new TextInputDialog("STAFF-01");
        dialog.setTitle("Staff Alert Override");
        dialog.setHeaderText("Authorize Alert Resolution for Bay " + selectedUnitId);
        dialog.setContentText("Enter Staff Badge ID:");

        dialog.showAndWait().ifPresent(badgeId -> {
            if (!badgeId.trim().isEmpty()) {
                try {
                    orchestrator.resolveStaffAlert(selectedUnitId, badgeId.trim());
                    appendLog("Alert resolved for bay " + selectedUnitId + " by " + badgeId);
                    selectUnit(selectedUnitId);
                    showAlert(Alert.AlertType.INFORMATION, "Alert Cleared", "Bay " + selectedUnitId + " alert has been successfully cleared.");
                } catch (Exception e) {
                    showAlert(Alert.AlertType.ERROR, "Resolution Failed", e.getMessage());
                }
            }
        });
    }

    @FXML
    private void handleToggleMaintenance() {
        if (selectedUnitId == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Error", "Please select a bay from the matrix first.");
            return;
        }

        try {
            StorageUnit unit = orchestrator.findUnitById(selectedUnitId);
            if (unit != null) {
                boolean currentlyMaintenance = "MAINTENANCE".equals(unit.getCurrentState().getStateCode());
                orchestrator.setUnitMaintenance(selectedUnitId, !currentlyMaintenance);
                appendLog("Bay " + selectedUnitId + " maintenance mode set to: " + (!currentlyMaintenance));
                selectUnit(selectedUnitId);
            }
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Toggle Failed", e.getMessage());
        }
    }

    @FXML
    private void handleSimulateDoorAjar() {
        if (selectedUnitId == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Error", "Please select a bay from the matrix first.");
            return;
        }

        try {
            orchestrator.simulateDoorLeftOpen(selectedUnitId);
            appendLog("Demo Triggered: Simulated Door Left Open on bay " + selectedUnitId);
            selectUnit(selectedUnitId);
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Simulation Failed", e.getMessage());
        }
    }

    @FXML
    private void handleExportCsv() {
        if (orchestrator == null) return;

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Export Shift Ledger Report");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files (*.csv)", "*.csv"));
        fileChooser.setInitialFileName("titiphub_shift_ledger_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".csv");

        File file = fileChooser.showSaveDialog(lockersGridPane.getScene().getWindow());
        if (file != null) {
            try {
                List<AuditEntry> entries = orchestrator.getAuditLedgerRepository().loadAllEntries();
                ReportExportService exportService = new ReportExportService();
                exportService.exportShiftReportToCsv(Path.of(file.getAbsolutePath()), entries);
                showAlert(Alert.AlertType.INFORMATION, "Export Complete", "Exported " + entries.size() + " ledger records to:\n" + file.getAbsolutePath());
            } catch (Exception e) {
                showAlert(Alert.AlertType.ERROR, "Export Failed", e.getMessage());
            }
        }
    }

    @FXML
    private void handleOpenLedger() {
        if (mainController != null) {
            mainController.showAuditView();
        }
    }

    @Override
    public void onUnitUpdated(StorageUnit unit) {
        Platform.runLater(this::refreshAllTiles);
    }

    @Override
    public void onAlertRaised(String unitId, String alertType, String message) {
        Platform.runLater(() -> appendLog("[" + alertType + "] Bay " + unitId + ": " + message));
    }

    public void appendLog(String log) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        alertItems.add(0, "[" + timestamp + "] " + log);
        if (alertItems.size() > 50) {
            alertItems.remove(50, alertItems.size());
        }
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
