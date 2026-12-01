package com.titip.ui.controller;

import com.titip.application.payment.PaymentMethod;
import com.titip.application.payment.PaymentReceipt;
import com.titip.application.service.StorageOrchestratorService;
import com.titip.domain.model.ItemCategory;
import com.titip.domain.model.LuggageDeposit;
import com.titip.domain.model.LuggageItem;
import com.titip.domain.model.UnitSize;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.LocalDateTime;

public class KioskController {

    @FXML private FlowPane kioskCardsContainer;
    @FXML private VBox dropOffCard;
    @FXML private VBox pickupCard;


    @FXML private ComboBox<UnitSize> dropOffSizeCombo;
    @FXML private ComboBox<ItemCategory> dropOffCategoryCombo;
    @FXML private Spinner<Double> dropOffWeightSpinner;
    @FXML private Spinner<Integer> dropOffBagCountSpinner;
    @FXML private TextField dropOffPhoneField;
    @FXML private PasswordField dropOffPinField;
    @FXML private Button btnAssignBay;

    @FXML private VBox dropOffConfirmationBox;
    @FXML private Label lblAssignedUnit;
    @FXML private Label lblAssignedTicket;
    @FXML private Label lblSecuritySeal;
    @FXML private Canvas qrCodeCanvas;
    @FXML private Button btnSimulateDoorLatched;

    @FXML private TextField pickupTicketField;
    @FXML private PasswordField pickupPinField;
    @FXML private ComboBox<PaymentMethod> pickupPaymentMethodCombo;
    @FXML private Button btnQuoteFee;

    @FXML private VBox pickupSummaryBox;
    @FXML private Label lblPickupDuration;
    @FXML private Label lblPickupAppliedRule;
    @FXML private Label lblPickupTotalFee;
    @FXML private Button btnPayAndUnlock;

    @FXML private VBox pickupReceiptBox;
    @FXML private Label lblReceiptRef;
    @FXML private Label lblReceiptTime;
    @FXML private Label lblReceiptAmount;

    private StorageOrchestratorService orchestrator;
    private String lastAssignedUnitId;

    public void setOrchestrator(StorageOrchestratorService orchestrator) {
        this.orchestrator = orchestrator;
    }

    @FXML
    public void initialize() {
        // Make the FlowPane use the full content width of the ScrollPane's VBox.
        // The VBox has 24 px left/right padding, so subtract that from its width.
        if (kioskCardsContainer.getParent() instanceof javafx.scene.layout.Region parent) {
            kioskCardsContainer.setMaxWidth(Double.MAX_VALUE);
            kioskCardsContainer.prefWidthProperty().bind(parent.widthProperty().subtract(48.0));
        }

        // Recalculate card widths whenever the actual available viewport changes.
        kioskCardsContainer.widthProperty().addListener((obs, oldWidth, newWidth) ->
                updateResponsiveCardWidths(newWidth.doubleValue()));
        kioskCardsContainer.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                javafx.application.Platform.runLater(() ->
                        updateResponsiveCardWidths(kioskCardsContainer.getWidth()));
            }
        });
        javafx.application.Platform.runLater(() ->
                updateResponsiveCardWidths(kioskCardsContainer.getWidth()));

        dropOffSizeCombo.setItems(FXCollections.observableArrayList(UnitSize.values()));
        dropOffSizeCombo.setValue(UnitSize.MEDIUM);

        dropOffCategoryCombo.setItems(FXCollections.observableArrayList(ItemCategory.values()));
        dropOffCategoryCombo.setValue(ItemCategory.STANDARD_LUGGAGE);

        dropOffWeightSpinner.setValueFactory(new SpinnerValueFactory.DoubleSpinnerValueFactory(0.5, 45.0, 5.0, 0.5));
        dropOffBagCountSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 5, 1, 1));

        pickupPaymentMethodCombo.setItems(FXCollections.observableArrayList(PaymentMethod.values()));
        pickupPaymentMethodCombo.setValue(PaymentMethod.QRIS_INSTANT);
    }

    private void updateResponsiveCardWidths(double containerWidth) {
        if (containerWidth <= 0 || dropOffCard == null || pickupCard == null) return;

        final double gap = 24.0;
        final double breakpoint = 860.0;
        if (containerWidth >= breakpoint) {
            // Leave a little safety margin so both cards fit without FlowPane wrapping.
            double cardWidth = (containerWidth - gap - 8.0) / 2.0;
            dropOffCard.setPrefWidth(cardWidth);
            pickupCard.setPrefWidth(cardWidth);
        } else {
            // FlowPane wraps the second card beneath the first at this width.
            dropOffCard.setPrefWidth(containerWidth);
            pickupCard.setPrefWidth(containerWidth);
        }
    }

    @FXML
    private void handleAssignBay() {
        if (orchestrator == null) return;

        UnitSize size = dropOffSizeCombo.getValue();
        ItemCategory category = dropOffCategoryCombo.getValue();
        Double weight = dropOffWeightSpinner.getValue();
        Integer bagCount = dropOffBagCountSpinner.getValue();
        String phone = dropOffPhoneField.getText();
        String pin = dropOffPinField.getText();

        if (phone == null || phone.trim().isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Input Error", "Please provide customer phone number.");
            return;
        }

        if (pin == null || !pin.matches("^\\d{6}$")) {
            showAlert(Alert.AlertType.WARNING, "Security Error", "PIN must be exactly 6 digits.");
            return;
        }

        try {
            LuggageItem item = new LuggageItem(phone, bagCount != null ? bagCount : 1, weight != null ? weight : 1.0, category, null);
            LuggageDeposit deposit = orchestrator.processSelfServiceCheckIn(item, size, pin);

            lastAssignedUnitId = deposit.getUnitId();
            lblAssignedUnit.setText("Assigned Bay: " + deposit.getUnitId());
            lblAssignedTicket.setText("Ticket: " + deposit.getDigitalPass().getTicketCode());
            lblSecuritySeal.setText("Security Seal: " + item.getSecuritySealTag());

            drawVisualQrBadge(qrCodeCanvas, deposit.getDigitalPass().getTicketCode());

            dropOffConfirmationBox.setManaged(true);
            dropOffConfirmationBox.setVisible(true);

            // Pre-fill ticket in pickup field for tester convenience
            pickupTicketField.setText(deposit.getDigitalPass().getTicketCode());

            showAlert(Alert.AlertType.INFORMATION, "Bay Unlocked",
                    "Bay " + deposit.getUnitId() + " is now unlocked. Place your luggage and close the door.");

        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Deposit Failed", e.getMessage());
        }
    }

    @FXML
    private void handleSimulateDoorLatched() {
        if (orchestrator == null || lastAssignedUnitId == null) {
            showAlert(Alert.AlertType.WARNING, "Simulation Error", "No active unit awaiting door closure.");
            return;
        }

        try {
            orchestrator.confirmPhysicalDoorLatched(lastAssignedUnitId);
            showAlert(Alert.AlertType.INFORMATION, "Door Latched",
                    "Sensor confirmed: Bay " + lastAssignedUnitId + " door closed and electronically locked.");
            dropOffConfirmationBox.setManaged(false);
            dropOffConfirmationBox.setVisible(false);
            dropOffPhoneField.clear();
            dropOffPinField.clear();
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Locker Error", e.getMessage());
        }
    }

    @FXML
    private void handleQuoteFee() {
        if (orchestrator == null) return;

        String ticket = pickupTicketField.getText();
        if (ticket == null || ticket.trim().isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Input Error", "Please enter your ticket code.");
            return;
        }

        try {
            var unit = orchestrator.findUnitByTicketCode(ticket.trim());
            if (unit == null || unit.getActiveDeposit() == null) {
                showAlert(Alert.AlertType.ERROR, "Lookup Failed", "No active luggage deposit found for ticket: " + ticket);
                return;
            }

            BigDecimal fee = orchestrator.quoteCheckoutFee(ticket.trim());
            String rule = orchestrator.quoteAppliedRuleSummary(ticket.trim());
            Duration duration = Duration.between(unit.getActiveDeposit().getCheckInTime(), LocalDateTime.now());

            long mins = duration.toMinutes();
            lblPickupDuration.setText(String.format("Storage Duration: %d hr %d min (Elapsed: %d mins)", mins / 60, mins % 60, mins));
            lblPickupAppliedRule.setText("Applied Tariff: " + rule);
            lblPickupTotalFee.setText(String.format("Total Payable: IDR %,d", fee.longValue()));

            pickupSummaryBox.setManaged(true);
            pickupSummaryBox.setVisible(true);
            pickupReceiptBox.setManaged(false);
            pickupReceiptBox.setVisible(false);

        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Calculation Error", e.getMessage());
        }
    }

    @FXML
    private void handlePayAndUnlock() {
        if (orchestrator == null) return;

        String ticket = pickupTicketField.getText();
        String pin = pickupPinField.getText();
        PaymentMethod method = pickupPaymentMethodCombo.getValue();

        if (ticket == null || ticket.trim().isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Input Error", "Please enter ticket code.");
            return;
        }

        if (pin == null || pin.trim().isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Security Error", "Please enter your 6-digit PIN.");
            return;
        }

        try {
            PaymentReceipt receipt = orchestrator.processSelfServiceCheckOut(ticket.trim(), pin.trim(), method);

            lblReceiptRef.setText("Transaction Reference: " + receipt.getTransactionRef());
            lblReceiptTime.setText("Settlement Time: " + receipt.getFormattedSettlementTime());
            lblReceiptAmount.setText(String.format("Amount Paid: IDR %,d via %s", receipt.getAmount().longValue(), receipt.getPaymentMethod().getLabel()));

            pickupSummaryBox.setManaged(false);
            pickupSummaryBox.setVisible(false);
            pickupReceiptBox.setManaged(true);
            pickupReceiptBox.setVisible(true);

            pickupTicketField.clear();
            pickupPinField.clear();

            showAlert(Alert.AlertType.INFORMATION, "Bay Released",
                    "Payment successfully verified! Locker door unlocked. Please collect your items.");

        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Pickup Blocked", e.getMessage());
        }
    }

    private void drawVisualQrBadge(Canvas canvas, String ticketCode) {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        double w = canvas.getWidth();
        double h = canvas.getHeight();

        gc.setFill(Color.web("#0f172a"));
        gc.fillRect(0, 0, w, h);

        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] hash = md.digest(ticketCode.getBytes(StandardCharsets.UTF_8));

            int gridSize = 8;
            double cellSize = (w - 16) / gridSize;

            gc.setFill(Color.web("#38bdf8"));
            for (int r = 0; r < gridSize; r++) {
                for (int c = 0; c < gridSize; c++) {
                    int bitIndex = (r * gridSize + c) % (hash.length * 8);
                    int byteIndex = bitIndex / 8;
                    int bit = (hash[byteIndex] >> (bitIndex % 8)) & 1;

                    // Position finder marks at corners
                    boolean isCorner = (r < 2 && c < 2) || (r < 2 && c >= gridSize - 2) || (r >= gridSize - 2 && c < 2);
                    if (bit == 1 || isCorner) {
                        gc.fillRect(8 + c * cellSize, 8 + r * cellSize, cellSize - 1, cellSize - 1);
                    }
                }
            }
        } catch (Exception e) {
            gc.setFill(Color.web("#38bdf8"));
            gc.strokeRect(8, 8, w - 16, h - 16);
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
