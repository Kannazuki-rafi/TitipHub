package com.titip;

import com.titip.application.service.StorageOrchestratorService;
import com.titip.infrastructure.concurrent.StorageWatchdogService;
import com.titip.infrastructure.persistence.FileStorageUnitRepository;
import com.titip.infrastructure.persistence.HashChainedAuditLedgerRepository;
import com.titip.ui.controller.MainLayoutController;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class TitipHubApp extends Application {
    private StorageWatchdogService watchdog;
    private MainLayoutController mainController;

    @Override
    public void start(Stage stage) throws Exception {
        FileStorageUnitRepository unitRepo = new FileStorageUnitRepository();
        HashChainedAuditLedgerRepository auditRepo = new HashChainedAuditLedgerRepository();
        StorageOrchestratorService orchestrator = new StorageOrchestratorService(unitRepo, auditRepo);

        watchdog = new StorageWatchdogService(orchestrator);
        watchdog.start();

        FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/titip/views/main_layout.fxml"));
        Parent root = loader.load();

        mainController = loader.getController();
        mainController.init(orchestrator, watchdog);

        Scene scene = new Scene(root, 1140, 740);
        stage.setTitle("TitipHub 2.0 — Autonomous Luggage Vault");
        stage.setMinWidth(800);
        stage.setMinHeight(640);
        stage.setScene(scene);

        stage.setOnCloseRequest(event -> {
            if (watchdog != null) {
                watchdog.stop();
            }
            if (mainController != null) {
                mainController.shutdown();
            }
        });

        stage.show();
    }

    @Override
    public void stop() {
        if (watchdog != null) {
            watchdog.stop();
        }
        if (mainController != null) {
            mainController.shutdown();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
