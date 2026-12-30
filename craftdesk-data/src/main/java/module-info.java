module org.avdrobotov.craftdesk.data {
    requires java.sql;
    requires com.zaxxer.hikari;
    requires org.slf4j;
    requires org.firebirdsql.jaybird;

    opens org.avdrobotov.craftdesk.data.model to javafx.base;

    exports org.avdrobotov.craftdesk.data.config;
    exports org.avdrobotov.craftdesk.data.auth;
    exports org.avdrobotov.craftdesk.data.model;
    exports org.avdrobotov.craftdesk.data.dao;
    exports org.avdrobotov.craftdesk.data.service;
    exports org.avdrobotov.craftdesk.data.util;
}
