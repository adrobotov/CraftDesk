module org.avdrobotov.craftdesk.fxapp {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires org.slf4j;
    requires org.avdrobotov.craftdesk.data;
    requires org.avdrobotov.craftdesk.logic;

    opens org.avdrobotov.craftdesk.fxapp to javafx.fxml;
    opens org.avdrobotov.craftdesk.fxapp.ui to javafx.fxml, javafx.base;

    exports org.avdrobotov.craftdesk.fxapp;
    exports org.avdrobotov.craftdesk.fxapp.ui;
    exports org.avdrobotov.craftdesk.fxapp.util;
}
