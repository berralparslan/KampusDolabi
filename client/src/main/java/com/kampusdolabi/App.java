package com.kampusdolabi;

import com.fasterxml.jackson.databind.ObjectMapper;
import javafx.application.Application;
import javafx.concurrent.Task;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.stage.Stage;
import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;

/** Shared entry point: one login, one session, role-based navigation. */
public class App extends Application {
    private static Scene scene;
    private BerraEkran berra;
    private MelikeEkran melike;
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5)).build();

    @Override public void start(Stage stage) {
        berra = new BerraEkran();
        melike = new MelikeEkran();
        melike.setTransactionPanel(this::transactions);
        scene = new Scene(berra.giris(this::route), 1440, 900);
        stage.setTitle("Kampüs Dolabı");
        stage.setMinWidth(1100);
        stage.setMaximized(true);
        stage.setMinHeight(700);
        stage.setScene(scene);
        stage.show();
    }

    private void login() {
        scene.setRoot(berra.giris(this::route));
    }

    private void route(String token) {
        VBox loading = new VBox(16, new ProgressIndicator(), new Label("Oturum kontrol ediliyor..."));
        loading.setAlignment(Pos.CENTER);
        loading.setPadding(new Insets(25));
        scene.setRoot(loading);
        Task<Boolean> task = new Task<>() {
            @Override protected Boolean call() throws Exception {
                var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:8080/api/auth/oturum"))
                        .timeout(Duration.ofSeconds(15))
                        .header("Authorization", "Bearer " + token).GET().build();
                var response = http.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() != 200) throw new IOException("HTTP " + response.statusCode());
                var session = json.readTree(response.body());
                String role = session.path("rol").asText();
                if (!java.util.Set.of("STUDENT", "ADMIN", "SUPER_ADMIN").contains(role))
                    throw new IOException("Bilinmeyen hesap rolü.");
                return "STUDENT".equals(role) && session.path("emailDogrulandi").asBoolean()
                        && "AKTIF".equals(session.path("hesapDurumu").asText());
            }
        };
        task.setOnSucceeded(e -> {
            if (task.getValue()) catalog(token);
            else scene.setRoot(berra.panel(token, this::login, true));
        });
        task.setOnFailed(e -> {
            var alert = new Alert(Alert.AlertType.ERROR, "Oturum bilgisi alınamadı. Sunucu bağlantısını kontrol edip yeniden giriş yap.");
            alert.showAndWait();
            login();
        });
        Thread worker = new Thread(task, "shared-session");
        worker.setDaemon(true);
        worker.start();
    }

    private void catalog(String token) {
        scene.setRoot(melike.panel(token, this::login));
    }

    private void transactions(String token) {
        berra.kdCenterNight(scene.getRoot().getStyleClass().contains("kn-night"));
        scene.setRoot(berra.panel(token, () -> catalog(token), false));
    }

    // Keep the original FXML helper for existing legacy controllers.
    static void setRoot(String fxml) throws IOException {
        scene.setRoot(loadFXML(fxml));
    }
    private static Parent loadFXML(String fxml) throws IOException {
        return new FXMLLoader(App.class.getResource(fxml + ".fxml")).load();
    }
    public static void main(String[] args) { launch(args); }
}