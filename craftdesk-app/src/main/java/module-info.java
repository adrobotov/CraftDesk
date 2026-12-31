module org.avdrobotov.craftdesk {
    requires java.desktop;
    requires java.sql;
    requires org.slf4j;
    requires org.avdrobotov.craftdesk.data;
    requires org.avdrobotov.craftdesk.logic;

    exports org.avdrobotov.craftdesk;
    exports org.avdrobotov.craftdesk.ui;
    exports org.avdrobotov.craftdesk.util;
}
