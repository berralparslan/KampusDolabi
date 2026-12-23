package com.kampusdolabi;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import com.kampusdolabi.service.ApiService;

public class PrimaryController {

    @FXML
    private void switchToSecondary() {

        ApiService apiService = new ApiService();
        String sonuc = apiService.testConnection();

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Kampüs Dolabı");
        alert.setHeaderText("Sunucu Bağlantı Testi");
        alert.setContentText(sonuc);
        alert.showAndWait();
    }
}