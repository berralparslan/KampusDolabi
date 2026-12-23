module com.kampusdolabi {

    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.media;
    requires javafx.web;

    requires java.net.http;
    requires com.fasterxml.jackson.databind;

    opens com.kampusdolabi to javafx.fxml;

    exports com.kampusdolabi;
}