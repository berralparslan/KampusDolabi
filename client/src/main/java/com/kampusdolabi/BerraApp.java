package com.kampusdolabi;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
public class BerraApp extends Application {
    private Scene scene;
    private BerraEkran ekran;
    @Override public void start(Stage stage) {
        ekran=new BerraEkran();
        scene=new Scene(ekran.giris(this::panel),1200,780);
        stage.setTitle("Kampüs Dolabı | İşlem ve Yönetim");
        stage.setMinWidth(900);stage.setMinHeight(600);stage.setScene(scene);stage.show();
    }
    private void panel(String token){scene.setRoot(ekran.panel(token,()->scene.setRoot(ekran.giris(this::panel)),true));}
    public static void main(String[] args){launch(args);}
}
