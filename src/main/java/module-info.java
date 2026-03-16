module com.ainpm.paperbananafx {
    requires java.net.http;
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.web;
    requires javafx.swing;
    requires com.fasterxml.jackson.databind;
    requires com.fasterxml.jackson.datatype.jsr310;

    requires org.controlsfx.controls;
    requires com.dlsc.formsfx;
    requires net.synedra.validatorfx;
    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.bootstrapfx.core;
    requires eu.hansolo.tilesfx;
    requires com.almasb.fxgl.all;

    opens com.ainpm.paperbananafx to javafx.fxml;
    opens com.ainpm.paperbananafx.ui to javafx.fxml;
    opens com.ainpm.paperbananafx.agents to com.fasterxml.jackson.databind;
    opens com.ainpm.paperbananafx.events to com.fasterxml.jackson.databind;
    opens com.ainpm.paperbananafx.orchestration to com.fasterxml.jackson.databind;
    opens com.ainpm.paperbananafx.storage to com.fasterxml.jackson.databind;
    opens com.ainpm.paperbananafx.telemetry to com.fasterxml.jackson.databind;
    exports com.ainpm.paperbananafx;
}