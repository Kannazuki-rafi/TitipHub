module com.titip {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.base;

    opens com.titip to javafx.fxml;
    opens com.titip.ui.controller to javafx.fxml;
    opens com.titip.ui.viewmodel to javafx.base;
    opens com.titip.domain.model to javafx.base;
    opens com.titip.application.payment to javafx.base;

    exports com.titip;
    exports com.titip.domain.model;
    exports com.titip.domain.state;
    exports com.titip.domain.exception;
    exports com.titip.application.service;
    exports com.titip.application.pricing;
    exports com.titip.application.payment;
    exports com.titip.infrastructure.persistence;
    exports com.titip.infrastructure.concurrent;
    exports com.titip.ui.controller;
    exports com.titip.ui.viewmodel;
}
