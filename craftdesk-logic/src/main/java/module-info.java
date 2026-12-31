module org.avdrobotov.craftdesk.logic {
    requires java.sql;
    requires org.slf4j;
    requires org.avdrobotov.craftdesk.data;

    exports org.avdrobotov.craftdesk.logic.order;
    exports org.avdrobotov.craftdesk.logic.stage;
    exports org.avdrobotov.craftdesk.logic.stock;
    exports org.avdrobotov.craftdesk.logic.material;
    exports org.avdrobotov.craftdesk.logic.report;
    exports org.avdrobotov.craftdesk.logic.export;
    exports org.avdrobotov.craftdesk.logic.client;
}
