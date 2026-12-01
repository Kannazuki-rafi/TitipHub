package com.titip.ui.controller;

import com.titip.application.service.StorageOrchestratorService;
import com.titip.domain.model.AuditEntry;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.util.List;

public class AuditLedgerController {

    @FXML private Label lblLedgerStatus;
    @FXML private Button btnVerifyChain;
    @FXML private Button btnBackToDashboard;
    @FXML private TextField searchFilterField;
    @FXML private Button btnRefreshTable;

    @FXML private TableView<AuditEntry> auditTableView;
    @FXML private TableColumn<AuditEntry, Long> colSeqId;
    @FXML private TableColumn<AuditEntry, String> colTimestamp;
    @FXML private TableColumn<AuditEntry, String> colEventType;
    @FXML private TableColumn<AuditEntry, String> colUnitId;
    @FXML private TableColumn<AuditEntry, String> colTicketCode;
    @FXML private TableColumn<AuditEntry, String> colDetails;
    @FXML private TableColumn<AuditEntry, String> colPrevHash;
    @FXML private TableColumn<AuditEntry, String> colEntryHash;

    private StorageOrchestratorService orchestrator;
    private MainLayoutController mainController;
    private final ObservableList<AuditEntry> masterData = FXCollections.observableArrayList();
    private FilteredList<AuditEntry> filteredData;

    public void setOrchestrator(StorageOrchestratorService orchestrator) {
        this.orchestrator = orchestrator;
        loadData();
    }

    public void setMainController(MainLayoutController mainController) {
        this.mainController = mainController;
    }

    @FXML
    public void initialize() {
        colSeqId.setCellValueFactory(cell -> new SimpleLongProperty(cell.getValue().getSeqId()).asObject());
        colTimestamp.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getTimestampIso()));
        colEventType.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getEventType()));
        colUnitId.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getUnitId()));
        colTicketCode.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getTicketCode()));
        colDetails.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getDetails()));
        colPrevHash.setCellValueFactory(cell -> new SimpleStringProperty(truncateHash(cell.getValue().getPrevHash())));
        colEntryHash.setCellValueFactory(cell -> new SimpleStringProperty(truncateHash(cell.getValue().getEntryHash())));

        filteredData = new FilteredList<>(masterData, p -> true);
        auditTableView.setItems(filteredData);

        searchFilterField.textProperty().addListener((obs, oldVal, newVal) -> {
            filteredData.setPredicate(entry -> {
                if (newVal == null || newVal.trim().isEmpty()) {
                    return true;
                }
                String lower = newVal.trim().toLowerCase();
                return entry.getTicketCode().toLowerCase().contains(lower) ||
                        entry.getUnitId().toLowerCase().contains(lower) ||
                        entry.getEventType().toLowerCase().contains(lower) ||
                        entry.getDetails().toLowerCase().contains(lower);
            });
        });
    }

    public void loadData() {
        if (orchestrator == null) return;
        List<AuditEntry> entries = orchestrator.getAuditLedgerRepository().loadAllEntries();
        masterData.setAll(entries);
        handleVerifyIntegrity();
    }

    @FXML
    private void handleVerifyIntegrity() {
        if (orchestrator == null) return;
        boolean intact = orchestrator.getAuditLedgerRepository().verifyChainIntegrity();
        if (intact) {
            lblLedgerStatus.setText("STATUS: VERIFIED (SHA-256 Chain Intact)");
            lblLedgerStatus.getStyleClass().removeAll("pill-red");
            if (!lblLedgerStatus.getStyleClass().contains("pill-green")) {
                lblLedgerStatus.getStyleClass().add("pill-green");
            }
        } else {
            lblLedgerStatus.setText("CRITICAL: TAMPER DETECTED (Chain Severed)");
            lblLedgerStatus.getStyleClass().removeAll("pill-green");
            if (!lblLedgerStatus.getStyleClass().contains("pill-red")) {
                lblLedgerStatus.getStyleClass().add("pill-red");
            }
        }
    }

    @FXML
    private void handleRefresh() {
        loadData();
    }

    @FXML
    private void handleBackToDashboard() {
        if (mainController != null) {
            mainController.showStaffDashboard();
        }
    }

    private String truncateHash(String hash) {
        if (hash == null || hash.length() < 12) return hash;
        return hash.substring(0, 8) + "..." + hash.substring(hash.length() - 4);
    }
}
