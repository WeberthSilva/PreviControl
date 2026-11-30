module org.example.previcontrol {
    requires javafx.controls;
    requires javafx.fxml;
    requires jakarta.persistence;
    requires org.hibernate.orm.core;
    requires java.sql;
    requires java.naming;

    opens org.example.previcontrol to javafx.fxml;
    opens org.example.previcontrol.model to org.hibernate.orm.core;

    exports org.example.previcontrol;
    exports org.example.previcontrol.model;
    exports org.example.previcontrol.model.enums;
}