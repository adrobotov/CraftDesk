module org.avdrobotov.workshop {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.desktop;
    requires java.sql;
    requires com.zaxxer.hikari;
    requires org.slf4j;
    // Jaybird JDBC driver для Firebird (Automatic-Module-Name из манифеста)
    requires org.firebirdsql.jaybird;

    opens org.avdrobotov.workshop to javafx.fxml;
    opens org.avdrobotov.workshop.model to javafx.base;
    // ui открывается и javafx.base: PropertyValueFactory рефлексивно читает свойства OrderItem/MaterialRow
    opens org.avdrobotov.workshop.ui to javafx.fxml, javafx.base;

    exports org.avdrobotov.workshop;
    exports org.avdrobotov.workshop.config;
    exports org.avdrobotov.workshop.auth;
    exports org.avdrobotov.workshop.model;
    exports org.avdrobotov.workshop.dao;
    exports org.avdrobotov.workshop.service;
    exports org.avdrobotov.workshop.util;
    exports org.avdrobotov.workshop.ui;

    // Swing-клиент CraftDesk (без JavaFX): точка входа CraftDeskApp,
    // ui — экраны на javax.swing, util — форматирование значений
    exports org.avdrobotov.craftdesk;
    exports org.avdrobotov.craftdesk.ui;
    exports org.avdrobotov.craftdesk.util;
}
