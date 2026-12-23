package com.kampusdolabi;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
public class MelikeApp extends Application {
    @Override public void start(Stage stage){
        MelikeEkran ekran=new MelikeEkran();
        Scene scene=new Scene(ekran.giris(),1200,780);
        stage.setTitle("Kampüs Dolabı | Öğrenci vitrini");stage.setMinWidth(920);stage.setMinHeight(600);stage.setScene(scene);stage.show();
    }
    public static void main(String[] args){launch(args);}
}
