module org.example.previcontrol {
    requires javafx.controls;
    requires javafx.fxml;
    requires jakarta.persistence;
    requires org.hibernate.orm.core;
    requires java.sql;
    requires java.naming;
    requires org.postgresql.jdbc;

    opens org.example.previcontrol.app to javafx.fxml;
    opens org.example.previcontrol.controller to javafx.fxml;
    opens org.example.previcontrol.model to org.hibernate.orm.core, javafx.base;
    opens org.example.previcontrol.model.enums to org.hibernate.orm.core, javafx.base;

    exports org.example.previcontrol.app;
    exports org.example.previcontrol.controller;
    exports org.example.previcontrol.dao;
    exports org.example.previcontrol.model;
    exports org.example.previcontrol.model.enums;
}