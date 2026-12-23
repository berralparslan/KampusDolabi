package com.kampusdolabi;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.*;
import java.util.function.Consumer;

/** Separate, reusable transaction and admin panel. No database access in the client. */
public final class BerraEkran {
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final BorderPane root = new BorderPane();
    private final Label status = new Label("Sunucu: 127.0.0.1:8080");
    private VBox body;
    private String token;
    private JsonNode session;
    private Consumer<String> loginDone;
    private Runnable back;
    private boolean busy;
    private boolean logoutOnBack;
    private static final String BASE = "http://127.0.0.1:8080";

    public BerraEkran() {
        root.getStylesheets().add(BerraEkran.class.getResource("berra.css").toExternalForm());
        status.getStyleClass().add("status"); status.setWrapText(true);
        root.setBottom(status);
    }
        void kdCenterNight(boolean dark) {
        root.getStyleClass().remove("kd-night-center");
        if(dark) root.getStyleClass().add("kd-night-center");
    }
    private String kdTone22(String day, String night) {
        return root.getStyleClass().contains("kd-night-center") ? night : day;
    }
    public Parent giris(Consumer<String> onLogin) {
        kdCenterNight(false);
        token=null; session=null; loginDone=onLogin; root.setLeft(null); root.setTop(null);
        loginView(); return root;
    }
    public Parent panel(String accessToken, Runnable onBack) {
        return panel(accessToken,onBack,false);
    }
    public Parent panel(String accessToken, Runnable onBack, boolean logout) {
        logoutOnBack=logout; token=Objects.requireNonNull(accessToken); back=onBack;
        root.setLeft(null); root.setTop(null); page("Oturum", "Hesap bilgileri yükleniyor.");
        body.getChildren().add(button("Geri dön",()->{token=null;back.run();}));
        call("GET","/api/auth/oturum",null, s->{session=s; dashboard();});
        return root;
    }
    private void loginView() {
        page("Kampüs Dolabı", "Kampüs içinde güvenli alışveriş ve paylaşım");
        TextField user=field("E-posta veya kullanıcı adı"); PasswordField pw=password("Şifre");
        CheckBox remember=new CheckBox("Beni hatırla");
        VBox form=new VBox(12,new Label("Hesabına giriş yap"), user,pw,remember,
            button("Giriş yap",()->{
                String name=user.getText().trim(), secret=pw.getText(); pw.clear();
                call("POST","/api/auth/giris",map("kullaniciBilgisi",name,"sifre",secret,"beniHatirla",remember.isSelected()),r->{
                    if(r.path("otpGerekli").asBoolean()) otp(r.path("dogrulamaToken").asText());
                    else logged(r);
                });
            }),button("Kayıt ol",this::register),button("E-posta doğrula",this::verifyEmail),button("Şifremi unuttum",this::resetPassword));
        // KD_LOGIN_DESIGN_V1 - presentation only, original actions are above.
        Button loginAction = (Button) form.getChildren().get(4);
        Button registerAction = (Button) form.getChildren().get(5);
        Button verifyAction = (Button) form.getChildren().get(6);
        Button resetAction = (Button) form.getChildren().get(7);
        form.getChildren().clear();
        form.getStyleClass().add("kd-login-form");
        form.setSpacing(13);
        form.setAlignment(Pos.CENTER_LEFT);
        form.setMinWidth(385);
        form.setPrefWidth(440);
        form.setMaxWidth(440);
        form.setMinHeight(536);

        Label heading = new Label("Ho\u015f geldin!");
        heading.getStyleClass().add("kd-login-heading");
        Label subtitle = new Label("Kamp\u00fcs Dolab\u0131 hesab\u0131na giri\u015f yap.");
        subtitle.getStyleClass().add("kd-login-muted");
        subtitle.setWrapText(true);

        Label userLabel = new Label("E-posta veya kullan\u0131c\u0131 ad\u0131");
        Label passwordLabel = new Label("\u015eifre");
        userLabel.getStyleClass().add("kd-login-field-label");
        passwordLabel.getStyleClass().add("kd-login-field-label");
        user.setMaxWidth(Double.MAX_VALUE);
        pw.setMaxWidth(Double.MAX_VALUE);
        user.setPromptText("E-posta veya kullan\u0131c\u0131 ad\u0131n");
        pw.setPromptText("\u015eifreni gir");
        loginAction.getStyleClass().add("kd-login-primary");
        registerAction.getStyleClass().add("kd-login-secondary");
        verifyAction.getStyleClass().add("kd-login-link");
        resetAction.getStyleClass().add("kd-login-link");
        loginAction.setMaxWidth(Double.MAX_VALUE);
        registerAction.setMaxWidth(Double.MAX_VALUE);
        loginAction.setDefaultButton(true);

        HBox links = new HBox(8, verifyAction, resetAction);
        links.setAlignment(Pos.CENTER);
        form.getChildren().addAll(
            new VBox(4, heading, subtitle),
            new VBox(6, userLabel, user),
            new VBox(6, passwordLabel, pw),
            remember, loginAction, registerAction, links
        );

        javafx.scene.shape.SVGPath hanger = new javafx.scene.shape.SVGPath();
        hanger.setContent("M 45 18 C 45 5 62 5 62 17 C 62 24 50 28 50 36 L 50 40 M 50 40 L 10 66 Q 6 70 12 70 L 88 70 Q 94 70 90 66 L 50 40");
        hanger.setFill(javafx.scene.paint.Color.TRANSPARENT);
        hanger.setStroke(javafx.scene.paint.Color.web("#D8C6AD"));
        hanger.setStrokeWidth(2.1);
        hanger.setStrokeLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
        hanger.setStrokeLineJoin(javafx.scene.shape.StrokeLineJoin.ROUND);
        Label brand = new Label("KAMP\u00dcS\nDOLABI");
        brand.getStyleClass().add("kd-login-brand");
        brand.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        VBox logo = new VBox(12, hanger, brand);
        logo.setAlignment(Pos.CENTER);

        Region rule = new Region();
        rule.getStyleClass().add("kd-login-rule");
        rule.setMinHeight(1);
        rule.setPrefHeight(1);
        rule.setMaxHeight(1);
        rule.setMaxWidth(46);

        Label intro = new Label("Tarz\u0131n\u0131 payla\u015f,\ndolab\u0131n\u0131 yenile.");
        intro.getStyleClass().add("kd-login-hero-title");
        intro.setWrapText(true);
        intro.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        Label copy = new Label("Kamp\u00fcs\u00fcnde al\u0131\u015fveri\u015f yap, dolab\u0131ndaki par\u00e7alara yeni bir hayat ver.");
        copy.getStyleClass().add("kd-login-hero-copy");
        copy.setWrapText(true);
        copy.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        Label services = new Label("SATI\u015e  \u00b7  K\u0130RALAMA  \u00b7  TAKAS");
        services.getStyleClass().add("kd-login-services");

        VBox hero = new VBox(22, logo, rule, intro, copy, services);
        hero.getStyleClass().add("kd-login-hero");
        hero.setAlignment(Pos.CENTER);
        hero.setMinWidth(300);
        hero.setPrefWidth(340);
        hero.setMaxWidth(340);
        hero.setMinHeight(536);

        HBox layout = new HBox(hero, form);
        layout.getStyleClass().add("kd-login-layout");
        layout.setAlignment(Pos.CENTER);
        layout.setMaxWidth(780);
        layout.setMinHeight(536);
        HBox.setHgrow(form, Priority.ALWAYS);

        body.getChildren().setAll(layout);
        body.getStyleClass().add("kd-login-page");
        body.setAlignment(Pos.CENTER);
        body.setPadding(new Insets(24));
        if (root.getCenter() instanceof ScrollPane) {
            ScrollPane scroll = (ScrollPane) root.getCenter();
            scroll.getStyleClass().add("kd-login-scroll");
            scroll.setFitToHeight(true);
        }
    }

    private void logged(JsonNode r) {
        if(!r.path("basarili").asBoolean() || r.path("token").asText("").isBlank()) { note(r.path("mesaj").asText("Giriş başarısız."),true); return; }
        loginDone.accept(r.path("token").asText());
    }
    private void otp(String challenge) {
        page("Yönetici doğrulaması","E-postana gelen 6 haneli kodu gir.");
        TextField code=field("Doğrulama kodu");
        body.getChildren().addAll(code,button("Doğrula",()->call("POST","/api/auth/admin-otp-dogrula",map("dogrulamaToken",challenge,"kod",code.getText().trim()),this::logged)),button("Girişe dön",this::loginView));
    }
    private record Birim(int id,String ad) { public String toString(){return ad;} }
    private void units(String path,ComboBox<Birim> box) {
        call("GET",path,null,r->{box.getItems().clear();r.forEach(n->box.getItems().add(new Birim(n.path("id").asInt(),n.path("ad").asText())));});
    }
    private VBox kdAccountField(Control input) {
        String text = input instanceof TextInputControl
                ? ((TextInputControl)input).getPromptText()
                : ((ComboBox<?>)input).getPromptText();
        Label label = new Label(text);
        label.setLabelFor(input);
        label.getStyleClass().add("kd-field-name");
        input.setMinWidth(0);
        input.setPrefWidth(220);
        input.setMaxWidth(Double.MAX_VALUE);
        VBox fieldBox = new VBox(4, label, input);
        fieldBox.setMinWidth(0);
        return fieldBox;
    }

    private void kdAccountView(int fields) {
        var nodes = new java.util.ArrayList<>(body.getChildren());
        boolean signup = fields == 9;
        int size = nodes.size();
        if (size != fields + 5 || !(root.getCenter() instanceof ScrollPane)) return;
        if (!(nodes.get(0) instanceof Label) || !(nodes.get(1) instanceof Label)) return;
        for (int i=0;i<fields;i++) {
            var n = nodes.get(i+2);
            if (!(n instanceof TextInputControl || n instanceof ComboBox<?>)) return;
        }
        if (signup ? !(nodes.get(size-3) instanceof CheckBox) : !(nodes.get(size-3) instanceof Button)) return;
        if (!(nodes.get(size-2) instanceof Button) || !(nodes.get(size-1) instanceof Button)) return;
        body.getChildren().clear();
        ScrollPane scroll = (ScrollPane)root.getCenter();
        scroll.setFitToHeight(true);
        scroll.setFitToWidth(true);
        body.getStyleClass().add("kd-account-page");
        body.setMinHeight(Region.USE_PREF_SIZE);
        body.setPadding(new Insets(22));
        body.setAlignment(Pos.CENTER);

        Label brand = new Label("KAMP\u00dcS DOLABI");
        brand.getStyleClass().add("kd-signature");
        VBox header = new VBox(5,brand,nodes.get(0),nodes.get(1));
        header.getStyleClass().add("kd-account-head");
        header.setAlignment(Pos.CENTER);
        VBox content = new VBox(13);
        content.getStyleClass().add("kd-account-content");
        if (signup) {
            GridPane grid = new GridPane();
            grid.setHgap(18);
            grid.setVgap(10);
            for (int i=0;i<2;i++) {
                ColumnConstraints col = new ColumnConstraints();
                col.setPercentWidth(50);
                grid.getColumnConstraints().add(col);
            }
            for (int i=0;i<9;i++) {
                VBox cell = kdAccountField((Control)nodes.get(i+2));
                if (i<6) grid.add(cell,i%2,i/2);
                else if (i==6) grid.add(cell,0,3,2,1);
                else grid.add(cell,i-7,4);
            }
            content.getChildren().addAll(grid,nodes.get(size-3));
        } else {
            Button send = (Button)nodes.get(size-3);
            send.getStyleClass().add("kd-code-send");
            send.setMinWidth(Region.USE_PREF_SIZE);
            VBox emailBox = kdAccountField((Control)nodes.get(2));
            HBox.setHgrow(emailBox,Priority.ALWAYS);
            HBox emailRow = new HBox(10,emailBox,send);
            emailRow.setAlignment(Pos.BOTTOM_LEFT);
            TextField code = (TextField)nodes.get(3);
            code.getStyleClass().add("kd-code");
            code.setAlignment(Pos.CENTER);
            content.getChildren().addAll(emailRow,kdAccountField(code));
            for(int i=2;i<fields;i++) content.getChildren().add(kdAccountField((Control)nodes.get(i+2)));
        }
        Button submit = (Button)nodes.get(size-2);
        Button backLink = (Button)nodes.get(size-1);
        submit.getStyleClass().add("kd-account-go");
        backLink.getStyleClass().add("kd-account-back");
        submit.setMaxWidth(Double.MAX_VALUE);
        backLink.setMaxWidth(Double.MAX_VALUE);
        content.getChildren().add(new VBox(5,submit,backLink));
        VBox card = new VBox(header,content);
        card.setMaxWidth(signup ? 740 : 490);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        card.getStyleClass().add("kd-account-card");
        body.getChildren().add(card);
    }

    private void register() {
        page("Kayıt ol","Üniversite hesabınla kaydol.");
        TextField ad=field("Ad"), soyad=field("Soyad"), username=field("Kullanıcı adı"), email=field("Öğrenci e-postası");
        PasswordField p=password("Şifre"), p2=password("Şifre tekrar");
        ComboBox<Birim> uni=new ComboBox<>(), faculty=new ComboBox<>(), dept=new ComboBox<>();
        uni.setPromptText("Üniversite");faculty.setPromptText("Fakülte");dept.setPromptText("Bölüm");
        uni.setOnAction(e->{faculty.getItems().clear();dept.getItems().clear();if(uni.getValue()!=null)units("/api/universiteler/"+uni.getValue().id()+"/fakulteler",faculty);});
        faculty.setOnAction(e->{dept.getItems().clear();if(faculty.getValue()!=null)units("/api/fakulteler/"+faculty.getValue().id()+"/bolumler",dept);});
        CheckBox terms=new CheckBox("Kullanım koşullarını kabul ediyorum");
        body.getChildren().addAll(ad,soyad,username,email,p,p2,uni,faculty,dept,terms,button("Kayıt oluştur",()->{
            if(faculty.getValue()==null||dept.getValue()==null||!terms.isSelected())throw new IllegalArgumentException("Fakülte, bölüm ve koşullar gerekli.");
            var data=map("ad",ad.getText().trim(),"soyad",soyad.getText().trim(),"kullaniciAdi",username.getText().trim(),"email",email.getText().trim(),"sifre",p.getText(),"sifreTekrar",p2.getText(),"fakulteId",faculty.getValue().id(),"bolumId",dept.getValue().id(),"kosullarKabulEdildi",true);p.clear();p2.clear();
            call("POST","/api/auth/kayit",data,r->{verifyEmail();note(r.path("mesaj").asText("Kayıt oluşturuldu."),false);});
        }),button("Girişe dön",this::loginView)); units("/api/universiteler",uni);
        kdAccountView(9);
    }
    private void verifyEmail() {
        page("E-posta doğrulama","Kod iste ve öğrenci e-postanı doğrula.");TextField e=field("E-posta"),c=field("6 haneli kod");
        body.getChildren().addAll(e,c,button("Kod gönder",()->post("/api/auth/kod-gonder",map("email",e.getText().trim()),null)),button("Doğrula",()->call("POST","/api/auth/email-dogrula",map("email",e.getText().trim(),"kod",c.getText().trim()),r->{note(r.path("mesaj").asText("Doğrulandı"),false);})),button("Girişe dön",this::loginView));
        kdAccountView(2);
    }
    private void resetPassword() {
        page("Şifre yenileme","E-posta koduyla yeni şifre belirle.");TextField e=field("E-posta"),c=field("6 haneli kod");PasswordField p=password("Yeni şifre"),p2=password("Yeni şifre tekrar");
        body.getChildren().addAll(e,c,p,p2,button("Kod gönder",()->post("/api/auth/sifremi-unuttum",map("email",e.getText().trim()),null)),button("Şifreyi değiştir",()->{var d=map("email",e.getText().trim(),"kod",c.getText().trim(),"yeniSifre",p.getText(),"yeniSifreTekrar",p2.getText());p.clear();p2.clear();post("/api/auth/sifre-sifirla",d,null);}),button("Girişe dön",this::loginView));
        kdAccountView(4);
    }
    private boolean admin(){return Set.of("ADMIN","SUPER_ADMIN").contains(session.path("rol").asText());}
    private boolean active(){return session.path("emailDogrulandi").asBoolean()&&"AKTIF".equals(session.path("hesapDurumu").asText());}
    // KD_CENTER_V1: reuse existing, authorized student actions.
    private static final String[] KD_ICONS = {
        "M2 2 H9 V9 H2 Z M15 2 H22 V9 H15 Z M2 15 H9 V22 H2 Z M15 15 H22 V22 H15 Z",
        "M21 9 V6 H5 Q2 6 2 3 V18 Q2 21 5 21 H21 V16 M2 4 Q2 2 5 2 H17 V6 M22 10 H16 Q12 13 16 16 H22 Z M17 13 H18",
        "M4 7 H20 L22 22 H2 Z M8 10 V6 Q8 1 12 1 Q16 1 16 6 V10",
        "M3 5 H21 V22 H3 Z M7 2 V8 M17 2 V8 M3 11 H21 M7 16 H10 M14 16 H17",
        "M5 3 H19 Q22 3 22 6 V15 Q22 18 19 18 H10 L4 22 V18 Q2 18 2 15 V6 Q2 3 5 3 Z M7 9 H17 M7 13 H14",
        "M3 18 H21 Q18 15 18 9 Q18 4 12 4 Q6 4 6 9 Q6 15 3 18 Z M10 21 Q12 24 14 21 M12 2 V4",
        "M12 2 L21 6 V12 Q21 18 12 22 Q3 18 3 12 V6 Z M12 7 V13 M12 16 V16.5",
        "M20 12 H3 L10 5 M3 12 L10 19"
    };
    private StackPane kdCenterIcon(int index, boolean big) {
        var path=new javafx.scene.shape.SVGPath();
        path.setContent(KD_ICONS[index]);
        path.setStrokeLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
        path.setStrokeLineJoin(javafx.scene.shape.StrokeLineJoin.ROUND);
        path.getStyleClass().add("kc-icon");
        path.setScaleX(big?1.06:0.80); path.setScaleY(big?1.06:0.80);
        StackPane box=new StackPane(path);
        int size=big?46:24;
        box.setMinSize(size,size);box.setPrefSize(size,size);box.setMaxSize(size,size);
        if(big)box.getStyleClass().add("kc-tile-icon");
        box.setMouseTransparent(true);
        return box;
    }
    private Label kdCenterLabel(String text,String style) {
        Label l=new Label(text);l.getStyleClass().add(style);l.setWrapText(true);return l;
    }
    private boolean kdCenterOpen(){
        return root.getLeft()!=null && root.getLeft().getStyleClass().contains("kc-side");
    }
    private java.util.List<Button> kdCenterButtons(VBox nav){
        java.util.List<Button> buttons=new ArrayList<>();
        for(var child:nav.getChildren()) if(child instanceof Button) buttons.add((Button)child);
        return buttons;
    }
    private void kdCenterMenu(VBox nav) {
        var links=kdCenterButtons(nav);
        if(links.size()!=8){root.setLeft(nav);return;}
        var mark=new javafx.scene.shape.SVGPath();
        mark.setContent("M33 11 C33 -2 51 0 51 10 C51 18 42 19 42 26 L42 29 L3 52 Q0 55 5 55 H79 Q84 55 81 52 L42 29");
        mark.getStyleClass().add("kc-hanger");
        mark.setStrokeLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
        Label name=kdCenterLabel("KAMP\u00dcS\nDOLABI","kc-brand");
        name.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        Label user=kdCenterLabel("@"+session.path("kullaniciAdi").asText(),"kc-user");
        user.setMaxWidth(Double.MAX_VALUE);
        VBox brandBox=new VBox(10,mark,name,user);
        brandBox.setAlignment(Pos.CENTER);brandBox.setPadding(new Insets(8,0,10,0));
        nav.getChildren().clear();
        nav.getStyleClass().setAll("kc-menu");
        nav.setSpacing(8);
        nav.getChildren().add(brandBox);
        for(int i=0;i<links.size();i++){
            if(i==0 || i==4) nav.getChildren().add(kdCenterLabel(i==0?"\u0130\u015eLEMLER":"\u0130LET\u0130\u015e\u0130M","kc-group"));
            Button link=links.get(i);
            if(i==7){
                Region gap=new Region();VBox.setVgrow(gap,Priority.ALWAYS);
                nav.getChildren().add(gap);
                if(!logoutOnBack)link.setText("Kamp\u00fcs vitrinine d\u00f6n");
            }
            link.setGraphic(kdCenterIcon(i,false));link.setGraphicTextGap(10);
            link.setMaxWidth(Double.MAX_VALUE);
            if(i==0)link.getStyleClass().add("kc-selected");
            link.addEventFilter(javafx.event.ActionEvent.ACTION,e->{
                for(Button b:links)b.getStyleClass().remove("kc-selected");
                link.getStyleClass().add("kc-selected");
            });
            nav.getChildren().add(link);
        }
        nav.setMinWidth(0);nav.setPrefWidth(244);nav.setMinHeight(Region.USE_PREF_SIZE);
        ScrollPane side=new ScrollPane(nav);side.getStyleClass().add("kc-side");
        side.setMinWidth(244);side.setPrefWidth(244);side.setMaxWidth(244);
        side.setFitToWidth(true);side.setFitToHeight(true);
        side.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        root.setLeft(side);
    }
    private void kdCenterOverview(){
        var menu=(VBox)((ScrollPane)root.getLeft()).getContent();
        var links=kdCenterButtons(menu);
        page("\u0130\u015flem merkezi","Hesab\u0131n\u0131 ve al\u0131\u015fveri\u015flerini buradan y\u00f6net.");
        body.getChildren().clear();
        body.setSpacing(22);
        Label title=kdCenterLabel("Merhaba, "+session.path("kullaniciAdi").asText()+"!","kc-welcome");
        FlowPane badges=new FlowPane(10,8);
        badges.getChildren().addAll(kdCenterLabel("Hesap aktif","kc-badge"),kdCenterLabel("E-posta do\u011fruland\u0131","kc-badge"));
        VBox top=new VBox(12,kdCenterLabel("\u0130\u015eLEM MERKEZ\u0130","kc-kicker"),title,badges);
        top.getStyleClass().add("kc-top");
        body.getChildren().addAll(top,kdCenterLabel("H\u0131zl\u0131 eri\u015fim","kc-heading"));
        String[] details={"Bakiyeni ve hesap hareketlerini g\u00f6r.","Sipari\u015flerini ve teslimatlar\u0131n\u0131 takip et.",
            "Talepleri ve iade s\u00fcrecini y\u00f6net.","Sohbetlerini a\u00e7 veya yeni bir mesaj yaz.",
            "Hesab\u0131na gelen bildirimleri incele.","\u015eik\u00e2yet olu\u015ftur veya itirazlar\u0131n\u0131 takip et."};
        GridPane grid=new GridPane();grid.setHgap(18);grid.setVgap(18);grid.setMinWidth(0);
        for(int i=1;i<=6;i++){
            Button target=links.get(i);
            Button tile=new Button();
            tile.setAccessibleText(target.getText());
            tile.setOnAction(e->target.fire());
            tile.getStyleClass().add("kc-tile");
            tile.setMinWidth(0);tile.setMaxSize(Double.MAX_VALUE,Double.MAX_VALUE);
            Region space=new Region();HBox.setHgrow(space,Priority.ALWAYS);
            HBox row=new HBox(kdCenterIcon(i,true),space,kdCenterLabel("\u2197","kc-arrow"));
            row.setAlignment(Pos.CENTER_LEFT);
            VBox info=new VBox(10,row,kdCenterLabel(target.getText(),"kc-title"),kdCenterLabel(details[i-1],"kc-copy"));
            info.setMouseTransparent(true);info.setMinWidth(0);
            info.prefWidthProperty().bind(javafx.beans.binding.Bindings.max(140.0,tile.widthProperty().subtract(50)));
            tile.setGraphic(info);grid.getChildren().add(tile);
        }
        kdCenterColumns(grid,root.getWidth()-304);
        grid.widthProperty().addListener((obs,prev,w)->kdCenterColumns(grid,w.doubleValue()));
        body.getChildren().add(grid);
    }
    private void kdCenterColumns(GridPane grid,double width){
        int count=width>=840?3:width>=490?2:1;
        if(grid.getColumnConstraints().size()==count)return;
        grid.getColumnConstraints().clear();
        for(int i=0;i<count;i++){
            ColumnConstraints col=new ColumnConstraints();col.setPercentWidth(100.0/count);
            grid.getColumnConstraints().add(col);
        }
        for(int i=0;i<grid.getChildren().size();i++)GridPane.setConstraints(grid.getChildren().get(i),i%count,i/count);
    }

    private void dashboard(){
        VBox nav=new VBox(8);nav.getStyleClass().add("sidebar");nav.setPrefWidth(220);nav.setMinWidth(190);
        Label brand=new Label("KAMPÜS DOLABI");brand.getStyleClass().add("brand");
        nav.getChildren().addAll(brand,new Label(session.path("kullaniciAdi").asText()),new Label(session.path("rol").asText()),button("Genel bakış",this::home));
        if(admin()) nav.getChildren().addAll(button("Kullanıcı yönetimi",this::adminUsers),button("İçerik moderasyonu",this::adminContent),button("Şikâyet yönetimi",()->complaints(true)),button("İtiraz yönetimi",this::adminAppeals));
        else if(active()) nav.getChildren().addAll(button("Sanal cüzdan",this::wallet),button("Satış ve siparişler",this::sales),button("Kiralama",this::rentals),button("Mesajlar",this::messages),button("Bildirimler",this::notifications),button("Şikâyetler",()->complaints(false)));
        else if(session.path("emailDogrulandi").asBoolean()&&"KISITLI".equals(session.path("hesapDurumu").asText()))nav.getChildren().add(button("Şikâyetler",()->complaints(false)));
        Region spacer=new Region();VBox.setVgrow(spacer,Priority.ALWAYS);nav.getChildren().addAll(spacer,button(logoutOnBack?"Çıkış yap":"← Kampüs vitrinine dön",()->{if(logoutOnBack)call("POST","/api/auth/cikis",null,r->{token=null;back.run();});else{token=null;back.run();}}));
        if(!admin() && active()) kdCenterMenu(nav); else root.setLeft(nav); home();
    }
    private void home(){if(kdCenterOpen()){kdCenterOverview();return;}page(admin()?"Yönetim paneli":"İşlem merkezi", "Hoş geldin, "+session.path("kullaniciAdi").asText()+". Sol menüden bir işlem seç.");body.getChildren().addAll(new Label("Hesap durumu: "+session.path("hesapDurumu").asText()),new Label("E-posta doğrulandı: "+(session.path("emailDogrulandi").asBoolean()?"Evet":"Hayır")));if(admin())call("GET","/api/admin/yetkilerim",null,r->body.getChildren().add(new Label("Yetkiler: "+r.path("yetkiKodlari").toString())));else if(!active())body.getChildren().add(new Label("İşlemler için aktif, doğrulanmış öğrenci hesabı gerekir."));}
    private void wallet(){
        page("Sanal cüzdan","Temsili para yükleme • güvenli ödeme • hareketler");Label balance=new Label("Bakiye yükleniyor...");balance.getStyleClass().add("balance");
        TextField amount=field("Yüklenecek tutar (TL)");TableView<JsonNode> t=table("id:No","islem_turu:İşlem","tutar:Tutar","sonraki_bakiye:Bakiye","aciklama:Açıklama");
        Runnable refresh=()->call("GET","/api/cuzdan",null,r->{balance.setText("Kullanılabilir: "+r.path("bakiye").asText()+" TL     Bloke: "+r.path("blokeBakiye").asText()+" TL     Borç: "+r.path("borc").asText()+" TL");load(t,"/api/cuzdan/hareketler");});
        body.getChildren().addAll(balance,row(amount,button("Temsili yükle",()->{BigDecimal a=new BigDecimal(amount.getText().trim().replace(',','.'));post("/api/cuzdan/yukle",map("tutar",a,"istekId",UUID.randomUUID().toString()),refresh);}),button("Yenile",refresh)),t);refresh.run();
    }
    private void sales(){page("Satış ve siparişler","İlan numarası ile satın al, teslim bildir veya onayla.");TextField ilan=field("İlan no");TableView<JsonNode> t=table("id:No","urun_basligi:Ürün","alici_id:Alıcı","satici_id:Satıcı","toplam_tutar:Tutar","durum:Durum");Runnable refresh=()->load(t,"/api/satis/siparisler");
        body.getChildren().addAll(row(ilan,button("Satın al",()->{long n=id(ilan);if(confirm("Bu ilanı mevcut fiyatıyla satın almak istiyor musun?"))post("/api/satis/ilanlar/"+n+"/satin-al",null,refresh);}),button("Yenile",refresh)),t,row(button("Teslim ettim",()->post("/api/satis/siparisler/"+selected(t,"id")+"/teslim-et",null,refresh)),button("Teslim aldım",()->{long n=selected(t,"id");if(confirm("Ürünü aldın mı? Ödeme satıcıya aktarılacak."))post("/api/satis/siparisler/"+n+"/onayla",null,refresh);}),button("İptal et",()->post("/api/satis/siparisler/"+selected(t,"id")+"/iptal",null,refresh))));refresh.run();}
    private void rentals(){page("Kiralama","Talep, ödeme, teslimat ve iade işlemleri.");TextField ilan=field("İlan no"),msg=field("Mesaj (isteğe bağlı)");DatePicker a=new DatePicker(LocalDate.now()),b=new DatePicker(LocalDate.now());ComboBox<String> tur=choose("TESLIM","IADE");
        TableView<JsonNode> t=table("talep_id:Talep","islem_id:İşlem","baslik:Ürün","baslangic_tarihi:Başlangıç","bitis_tarihi:Bitiş","kiralama_tutari:Ücret","depozito:Depozito","talep_durumu:Talep durumu","islem_durumu:İşlem durumu");Runnable refresh=()->load(t,"/api/kiralama/talepler");
        body.getChildren().addAll(row(ilan,a,b,msg,button("Talep gönder",()->post("/api/kiralama/ilanlar/"+id(ilan)+"/talep",map("baslangic",Objects.requireNonNull(a.getValue()).toString(),"bitis",Objects.requireNonNull(b.getValue()).toString(),"mesaj",msg.getText()),refresh))),t,row(button("Kabul",()->post("/api/kiralama/talepler/"+selected(t,"talep_id")+"/kabul",null,refresh)),button("Reddet",()->post("/api/kiralama/talepler/"+selected(t,"talep_id")+"/reddet",null,refresh)),button("Öde",()->{long n=selected(t,"islem_id");if(confirm("Kiralama ücreti ve depozito bloke edilsin mi?"))post("/api/kiralama/islemler/"+n+"/ode",null,refresh);}),button("İptal",()->post("/api/kiralama/islemler/"+selected(t,"islem_id")+"/iptal",null,refresh)),button("Yenile",refresh)),new Label("Teslimde kiracı, iadede ürün sahibi kod oluşturur. Diğer taraf kodu doğrular."),row(tur,button("Kod oluştur",()->call("POST","/api/kiralama/islemler/"+selected(t,"islem_id")+"/"+tur.getValue()+"/kod",null,r->{TextInputDialog d=new TextInputDialog(r.path("kod").asText());d.setTitle("Tek kullanımlık kod");d.setHeaderText("Kodu yalnızca diğer işlem tarafıyla paylaş. Geçerlilik: 10 dakika.");d.showAndWait();})),button("Kod doğrula",()->{long n=selected(t,"islem_id");String code=ask("Teslim / iade kodu");if(code!=null)post("/api/kiralama/islemler/"+n+"/"+tur.getValue()+"/onay",map("kod",code),refresh);})));refresh.run();}
    // KD_MEET_22
    private void kdMeeting(TextField input){
        Dialog<Void> pop=new Dialog<>();
        pop.initOwner(root.getScene().getWindow());
        pop.setTitle("Kampüs Dolabı • Buluşma noktası");
        pop.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        ((Button)pop.getDialogPane().lookupButton(ButtonType.CLOSE)).setText("Kapat");
        Pane mapArea=new Pane();
        mapArea.setMinSize(620,320);mapArea.setPrefSize(620,320);mapArea.setMaxSize(620,320);
        mapArea.setClip(new javafx.scene.shape.Rectangle(620,320));
        mapArea.setStyle("-fx-background-color:#ebdfcc;-fx-cursor:crosshair;");
        Label info=new Label("Harita yükleniyor…");
        info.setStyle("-fx-text-fill:"+kdTone22("#654138","#ead4c9")+";-fx-font-size:12px;");
        final int x0=9857415,y0=6307593;
        int[] loaded={0},failed={0};
        for(int x=x0/256;x<=(x0+619)/256;x++)for(int y=y0/256;y<=(y0+319)/256;y++){
            int tx=x,ty=y;
            var view=new javafx.scene.image.ImageView();
            view.setManaged(false);view.setMouseTransparent(true);
            view.setX(tx*256-x0);view.setY(ty*256-y0);
            mapArea.getChildren().add(view);
            javafx.concurrent.Task<javafx.scene.image.Image> fetch=new javafx.concurrent.Task<>(){
                protected javafx.scene.image.Image call() throws Exception{
                    var dir=java.nio.file.Path.of(System.getProperty("user.home"),".kampusdolabi","osm");
                    java.nio.file.Files.createDirectories(dir);
                    var path=dir.resolve("16-"+tx+"-"+ty+".png");
                    javafx.scene.image.Image cached=null;
                    if(java.nio.file.Files.isRegularFile(path)){
                        cached=new javafx.scene.image.Image(path.toUri().toString());
                        if(cached.isError())cached=null;
                        if(cached!=null&&System.currentTimeMillis()-java.nio.file.Files.getLastModifiedTime(path).toMillis()<604800000L)return cached;
                    }
                    try{
                        var request=HttpRequest.newBuilder(URI.create("https://tile.openstreetmap.org/16/"+tx+"/"+ty+".png"))
                            .header("User-Agent","KampusDolabi/1.0 (BAIBU student campus meeting map; JavaFX)")
                            .timeout(Duration.ofSeconds(10)).GET().build();
                        var response=http.send(request,HttpResponse.BodyHandlers.ofByteArray());
                        if(response.statusCode()!=200)throw new java.io.IOException();
                        var image=new javafx.scene.image.Image(new java.io.ByteArrayInputStream(response.body()));
                        if(image.isError())throw new java.io.IOException();
                        try{java.nio.file.Files.write(path,response.body());}catch(java.io.IOException ignored){}
                        return image;
                    }catch(Exception e){if(cached!=null)return cached;throw e;}
                }
            };
            fetch.setOnSucceeded(e->{view.setImage(fetch.getValue());if(++loaded[0]==6)info.setText("Başka bir nokta için haritaya tıkla. İşaretler bina konumunu gösterir.");});
            fetch.setOnFailed(e->{failed[0]++;info.setText("Harita eksik yüklendi. Hazır noktaları seçebilirsin.");});
            Thread worker=new Thread(fetch,"kd-map");worker.setDaemon(true);worker.start();
        }
        String[] names={"Prof. Dr. Fuat Sezgin Kütüphanesi","Çampark AVM","Seçilen nokta"};
        String[] coords={"40.71522,31.52116","40.71553,31.52651",""};
        int[] chosen={0};
        Label selectedPlace=new Label();
        selectedPlace.setStyle("-fx-text-fill:"+kdTone22("#552035","#ffe099")+";-fx-font-size:16px;-fx-font-weight:bold;");
        Button[] pins={new Button("1"),new Button("2"),new Button("3")};
        class Pick {
            void select(int i){
                chosen[0]=i;
                selectedPlace.setText(names[i]+"   ·   "+coords[i]);
                for(int k=0;k<3;k++)pins[k].setStyle("-fx-padding:0;-fx-background-radius:18;-fx-border-radius:18;-fx-border-width:2;-fx-font-weight:bold;-fx-cursor:hand;"+
                    (i==k?"-fx-background-color:#67243b;-fx-text-fill:white;-fx-border-color:#ffd67f;":"-fx-background-color:#fff6e6;-fx-text-fill:#662337;-fx-border-color:#662337;"));
            }
            String link(boolean route){
                return "https://www.google.com/maps/"+(route?"dir/?api=1&travelmode=walking&destination=":"search/?api=1&query=")+coords[chosen[0]].replace(",","%2C");
            }
            void openLink(String url){
                try{new ProcessBuilder("rundll32.exe","url.dll,FileProtocolHandler",url).start();}
                catch(Exception e){info.setText("Tarayıcı açılamadı. Bağlantıyı mesaj taslağından kopyalayabilirsin.");}
            }
        }
        Pick pick=new Pick();
        for(int k=0;k<3;k++){
            int index=k;Button pin=pins[k];
            pin.setManaged(false);pin.resize(34,34);pin.setAccessibleText(names[k]);
            pin.setTooltip(new Tooltip(names[k]));pin.setOnAction(e->pick.select(index));
            mapArea.getChildren().add(pin);
        }
        pins[0].relocate(169,152);pins[1].relocate(418,133);pins[2].setVisible(false);
        mapArea.setOnMouseClicked(e->{
            if(e.getTarget()!=mapArea||loaded[0]!=6||e.getButton()!=javafx.scene.input.MouseButton.PRIMARY)return;
            double px=e.getX(),py=e.getY();
            if(px<18||px>602||py<18||py>302)return;
            double lat=Math.toDegrees(Math.atan(Math.sinh(Math.PI*(1-2*(y0+py)/16777216.0))));
            double lon=(x0+px)*360/16777216.0-180;
            coords[2]=String.format(java.util.Locale.ROOT,"%.6f,%.6f",lat,lon);
            pins[2].relocate(px-17,py-17);pins[2].setVisible(true);pick.select(2);
        });
        pick.select(0);
        Label heading=new Label("BAİBÜ  /  Gölköy Yerleşkesi");
        heading.setStyle("-fx-text-fill:"+kdTone22("#5b2033","#ffe099")+";-fx-font-size:21px;-fx-font-weight:bold;");
        Hyperlink credit=new Hyperlink("© OpenStreetMap contributors");
        credit.setStyle("-fx-text-fill:"+kdTone22("#663347","#ffdf99")+";");
        credit.setOnAction(e->pick.openLink("https://www.openstreetmap.org/copyright"));
        HBox places=new HBox(8,button("1  Kütüphane",()->pick.select(0)),button("2  Çampark AVM",()->pick.select(1)),credit);
        places.setAlignment(Pos.CENTER_LEFT);
        FlowPane actions=new FlowPane(8,8,button("Yürüyüş yol tarifi",()->pick.openLink(pick.link(true))),
            button("Google Maps’te aç",()->pick.openLink(pick.link(false))),
            button("Mesaja ekle",()->{
                String draft=input.getText().stripTrailing();
                input.setText((draft.isBlank()?"":draft+" ")+"Buluşma noktası • "+names[chosen[0]]+" "+pick.link(false));
                input.end();pop.close();
            }));
        VBox content=new VBox(10,heading,mapArea,places,info,selectedPlace,actions);
        content.setPrefWidth(652);content.setPadding(new Insets(16));content.setStyle("-fx-background-color:"+kdTone22("#fff7ec","#281f25")+";");
        pop.getDialogPane().setContent(content);pop.showAndWait();
    }

    private void messages(){
        // KD_CHAT_22
        page("Mesajlar","Bir sohbet seç veya kullanıcı numarasıyla yeni bir sohbet aç.");
        VBox panel=new VBox(12);
        panel.setMaxWidth(980);
        TextField user=field("Kullanıcı no"), text=field("Mesaj yaz…");
        user.setPrefColumnCount(10);
        ComboBox<JsonNode> list=new ComboBox<>();
        list.setPromptText("Sohbet seç");
        list.setMaxWidth(Double.MAX_VALUE);
        list.setMinWidth(150);
        list.setConverter(new javafx.util.StringConverter<JsonNode>(){
            public JsonNode fromString(String v){return null;}
            public String toString(JsonNode c){
                if(c==null)return "";
                int n=c.path("okunmamis_bildirim_sayisi").asInt();
                return "@"+c.path("kullanici_adi").asText()+"   ·   No "+c.path("diger_kullanici_id").asText()+(n>0?"   ·   "+n+" yeni":"");
            }
        });
        VBox threadBox=new VBox(12);
        threadBox.setPadding(new Insets(16));
        threadBox.setMinWidth(0);
        threadBox.setStyle("-fx-background-color:"+kdTone22("#fcf4e8","#271f25")+";");
        ScrollPane scroll=new ScrollPane(threadBox);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setPrefHeight(360);
        scroll.setMinHeight(250);
        scroll.setMinWidth(0);
        scroll.setStyle("-fx-background:"+kdTone22("#fcf4e8","#271f25")+";-fx-background-color:"+kdTone22("#d6b88d","#896375")+";-fx-background-radius:12;-fx-padding:1;");
        Map<Long,String> drafts=new HashMap<>();
        long[] preferred={0};
        class Chat {
            long current(){
                if(list.getValue()==null)throw new IllegalArgumentException("Önce bir sohbet seç.");
                return list.getValue().path("id").asLong();
            }
            String date(String raw){
                try{
                    return java.time.LocalDateTime.parse(raw.replace(' ','T'),java.time.format.DateTimeFormatter.ISO_DATE_TIME)
                      .format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy  HH:mm"));
                }catch(Exception ignored){return raw.replace('T',' ');}
            }
            void empty(String msg){
                Label l=new Label(msg);
                l.setStyle("-fx-text-fill:"+kdTone22("#633342","#f7dfc4")+";");
                l.setWrapText(true);
                threadBox.getChildren().setAll(l);
            }
            void read(){
                JsonNode c=list.getValue();
                if(c==null){empty("Henüz sohbet yok.");return;}
                long key=current();
                empty("Mesajlar yükleniyor…");
                call("GET","/api/sohbetler/"+key+"/mesajlar",null,items->{
                    if(list.getValue()!=c)return;
                    threadBox.getChildren().clear();
                    if(!items.isArray()||items.size()==0){empty("Henüz mesaj yok.");return;}
                    for(int i=items.size()-1;i>=0;i--){
                        JsonNode m=items.get(i);
                        boolean mine=m.path("gonderen_id").asLong()!=c.path("diger_kullanici_id").asLong();
                        String who=mine?"Sen":"@"+c.path("kullanici_adi").asText();
                        Label meta=new Label(who+"    "+date(m.path("gonderilme_tarihi").asText()));
                        meta.setStyle("-fx-font-size:12px;-fx-font-weight:bold;-fx-text-fill:"+(mine?"#ffe2a6":""+kdTone22("#783649","#ffe099")+"")+";");
                        Label content=new Label(m.path("icerik").asText("Mesaj geri alındı."));
                        content.setStyle("-fx-font-size:15px;-fx-text-fill:"+(mine?"#fffaf2":""+kdTone22("#311e26","#fff6ee")+"")+";");
                        for(Label l:new Label[]{meta,content}){
                            l.setWrapText(true);l.setMinWidth(0);l.setMinHeight(Region.USE_PREF_SIZE);
                        }
                        VBox bubble=new VBox(5,meta,content);
                        bubble.setPadding(new Insets(11,16,12,16));
                        bubble.maxWidthProperty().bind(threadBox.widthProperty().multiply(.78));
                        bubble.setMinWidth(0);
                        bubble.setStyle("-fx-background-color:"+(mine?""+kdTone22("#65283b","#81374f")+"":""+kdTone22("#f1dfca","#48343f")+"")+";-fx-background-radius:16;");
                        HBox line=new HBox(bubble);
                        line.setMinWidth(0);
                        line.setAlignment(mine?Pos.CENTER_RIGHT:Pos.CENTER_LEFT);
                        threadBox.getChildren().add(line);
                    }
                    Platform.runLater(()->{scroll.applyCss();scroll.layout();scroll.setVvalue(scroll.getVmax());});
                });
            }
            void refresh(){
                long old=list.getValue()==null?0:current();
                call("GET","/api/sohbetler",null,items->{
                    list.setValue(null);list.getItems().clear();
                    JsonNode pick=null;
                    for(JsonNode c:items){
                        list.getItems().add(c);
                        if(preferred[0]>0?c.path("diger_kullanici_id").asLong()==preferred[0]:c.path("id").asLong()==old)pick=c;
                    }
                    preferred[0]=0;
                    if(list.getItems().isEmpty())empty("Henüz sohbet yok.");
                    else list.setValue(pick==null?list.getItems().get(0):pick);
                });
            }
            void mute(boolean value){
                call("PUT","/api/sohbetler/"+current()+"/sessiz",map("aktif",value),
                    r->note(value?"Sohbet sessize alındı.":"Sohbetin sesi açıldı.",false));
            }
        }
        Chat chat=new Chat();
        list.valueProperty().addListener((obs,prev,next)->{
            if(prev!=null)drafts.put(prev.path("id").asLong(),text.getText());
            text.setText(next==null?"":drafts.getOrDefault(next.path("id").asLong(),""));
            chat.read();
        });
        Button open=button("Sohbet aç",()->{
            if(!user.getText().trim().matches("[0-9]{1,10}")){note("Yeni sohbet için sayısal kullanıcı numarası gir.",true);return;}
            long uid=id(user);
            post("/api/sohbetler",map("kullaniciId",uid),()->{preferred[0]=uid;user.clear();chat.refresh();});
        });
        Button send=button("Gönder",()->{
            long key=chat.current();
            String msg=text.getText().trim();
            if(msg.isEmpty()||msg.length()>2000){note("Mesaj 1–2000 karakter olmalı.",true);return;}
            post("/api/sohbetler/"+key+"/mesajlar",map("icerik",msg),()->{text.clear();chat.read();});
        });
        text.setOnAction(e->send.fire());
        user.setOnAction(e->open.fire());
        HBox.setHgrow(text,Priority.ALWAYS);
        HBox.setHgrow(list,Priority.ALWAYS);
        text.setMaxWidth(Double.MAX_VALUE);text.setMinWidth(50);
        HBox top=new HBox(10,list,button("Yenile",chat::refresh));
        FlowPane options=new FlowPane(8,8,user,open,button("Okundu",()->post("/api/sohbetler/"+chat.current()+"/oku",null,chat::refresh)),button("Sessize al",()->chat.mute(true)),button("Sesi aç",()->chat.mute(false)));
        options.setAlignment(Pos.CENTER_LEFT);
        panel.getChildren().addAll(top,scroll,new HBox(10,text,button("Buluşma haritası",()->kdMeeting(text)),send),options);
        body.getChildren().add(panel);
        chat.refresh();
    }

    private void notifications(){
        // KD_ALERTS_22
        page("Bildirimler","Takas tekliflerini, mesajlarını ve işlem güncellemelerini buradan takip edebilirsin.");
        VBox panel=new VBox(15), cards=new VBox(12);
        panel.setMaxWidth(1100);
        panel.setMinWidth(0);
        cards.setMinWidth(0);
        Label count=new Label("Bildirimler yükleniyor…");
        count.setStyle("-fx-text-fill:#ffdfa0;-fx-font-size:17px;-fx-font-weight:bold;");
        CheckBox unread=new CheckBox("Sadece okunmamışlar");
        unread.setStyle("-fx-text-fill:#fff6e6;-fx-font-size:14px;");
        FlowPane header=new FlowPane(24,12,count,unread);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(20,24,20,24));
        header.setStyle("-fx-background-color:linear-gradient(to right,#501a2b,#793c49);-fx-background-radius:16;");
        class Inbox {
            String stamp(String raw){
                try{
                    return java.time.LocalDateTime.parse(raw.replace(' ','T'),java.time.format.DateTimeFormatter.ISO_DATE_TIME)
                        .format(java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy  ·  HH:mm",java.util.Locale.forLanguageTag("tr-TR")));
                }catch(Exception ignored){return raw.replace('T',' ');}
            }
            Label line(String value,String color,int size,boolean bold){
                Label l=new Label(value);
                l.setStyle("-fx-text-fill:"+color+";-fx-font-size:"+size+"px;-fx-font-weight:"+(bold?"bold":"normal")+";");
                l.setWrapText(true);l.setMinWidth(0);l.setMinHeight(Region.USE_PREF_SIZE);
                l.setMaxWidth(Double.MAX_VALUE);
                return l;
            }
            void render(JsonNode data){
                cards.getChildren().clear();
                if(!data.isArray()){note("Bildirim listesi alınamadı.",true);return;}
                if(data.size()==0){
                    Label empty=line(unread.isSelected()?"Okunmamış bildirimin yok.":"Henüz bildirimin yok.",""+kdTone22("#602a3a","#ffe099")+"",16,true);
                    empty.setPadding(new Insets(24));
                    empty.setStyle(empty.getStyle()+"-fx-background-color:"+kdTone22("#fff6e8","#36262f")+";-fx-background-radius:14;");
                    cards.getChildren().add(empty);
                }
                for(JsonNode item:data){
                    boolean read=item.path("okundu").asBoolean(false)||"1".equals(item.path("okundu").asText());
                    Label badge=new Label(read?"Okundu":"Okunmadı");
                    badge.setStyle("-fx-background-radius:18;-fx-padding:5 12;-fx-font-weight:bold;"+
                        (read?"-fx-background-color:"+kdTone22("#e5ede4","#264137")+";-fx-text-fill:"+kdTone22("#29573b","#bbf0d0")+";":"-fx-background-color:#f5dc9f;-fx-text-fill:#542637;"));
                    Label time=new Label(stamp(item.path("olusturma_tarihi").asText("")));
                    time.setStyle("-fx-text-fill:"+kdTone22("#70555a","#e6ccbe")+";-fx-font-size:13px;");
                    FlowPane info=new FlowPane(14,6,badge,time);
                    info.setAlignment(Pos.CENTER_LEFT);
                    VBox card=new VBox(9,info,line(item.path("baslik").asText("Bildirim"),""+kdTone22("#572031","#ffe099")+"",19,true),
                        line(item.path("icerik").asText(""),""+kdTone22("#422d30","#fff2e8")+"",15,false));
                    card.setMinWidth(0);card.setPadding(new Insets(18,22,18,22));
                    card.setStyle("-fx-background-radius:15;-fx-border-radius:15;-fx-border-width:1;"+
                        (read?"-fx-background-color:"+kdTone22("#faf3eb","#2f252c")+";-fx-border-color:"+kdTone22("#decfc3","#59404c")+";":"-fx-background-color:"+kdTone22("#fff7e8","#392730")+";-fx-border-color:"+kdTone22("#ceaa66","#b48b54")+";"));
                    if(!read)card.getChildren().add(button("Okundu olarak işaretle",()->post("/api/bildirimler/"+item.path("id").asLong()+"/oku",null,this::refresh)));
                    cards.getChildren().add(card);
                }
            }
            void refresh(){
                call("GET","/api/bildirimler/okunmamis",null,r->{
                    count.setText(r.path("sayi").asInt()+" okunmamış bildirim");
                    call("GET","/api/bildirimler?sadeceOkunmamis="+unread.isSelected(),null,this::render);
                });
            }
            void preference(boolean on){
                call("PUT","/api/bildirimler/tercihler/mesaj",map("aktif",on),r->note(on?"Mesaj bildirimleri açıldı.":"Mesaj bildirimleri kapatıldı.",false));
            }
        }
        Inbox inbox=new Inbox();
        unread.setOnAction(e->inbox.refresh());
        FlowPane actions=new FlowPane(10,8,button("Yenile",inbox::refresh),
            button("Tümünü okundu olarak işaretle",()->post("/api/bildirimler/tumunu-oku",null,inbox::refresh)));
        FlowPane prefs=new FlowPane(12,8,new Label("Mesaj bildirimleri"),button("Aç",()->inbox.preference(true)),button("Kapat",()->inbox.preference(false)));
        prefs.setAlignment(Pos.CENTER_LEFT);
        panel.getChildren().addAll(header,actions,cards,new Separator(),prefs);
        body.getChildren().add(panel);
        inbox.refresh();
    }


    private void complaints(boolean admin){page(admin?"Şikâyet yönetimi":"Şikâyetler","Gerekçeli şikâyet ve itiraz işlemleri.");TableView<JsonNode> t=table("id:No","sikayet_eden_id:Başvuran","sikayet_edilen_id:Hedef","sikayet_turu:Tür","aciklama:Açıklama","durum:Durum","karar:Karar","karar_aciklamasi:Gerekçe","itiraz_durumu:İtiraz");String path=admin?"/api/admin/sikayetler":"/api/sikayetler";Runnable refresh=()->load(t,path);body.getChildren().addAll(t,row(button("Yenile",refresh),button("Detay",()->detail(selectedRow(t)))));
        if(admin){ComboBox<String> karar=choose("KABUL_EDILDI","KISMEN_KABUL_EDILDI","REDDEDILDI");body.getChildren().add(row(button("İncelemeye al",()->post(path+"/"+selected(t,"id")+"/incele",null,refresh)),karar,button("Karar ver",()->{long n=selected(t,"id");String reason=ask("Karar gerekçesi");if(reason!=null)post(path+"/"+n+"/karar",map("karar",karar.getValue(),"aciklama",reason),refresh);})));
        }else{TextField user=field("Şikâyet edilen öğrenci no"),ilan=field("İlan no (isteğe bağlı)");ComboBox<String> tur=choose("DIGER","DOLANDIRICILIK","YANILTICI_ILAN","UYGUNSUZ_ICERIK","HAKARET_TACIZ","BULUSMAYA_GELMEME","GIZLI_KUSUR","URUN_HASARI","GEC_IADE","IADE_ETMEME","ODEME_SORUNU");if(active())body.getChildren().add(row(user,ilan,tur,button("Şikâyet oluştur",()->{String reason=ask("Şikâyet açıklaması");if(reason!=null)post(path,map("sikayetEdilenId",id(user),"ilanId",ilan.getText().isBlank()?null:id(ilan),"sikayetTuru",tur.getValue(),"aciklama",reason),refresh);})));body.getChildren().add(button("İtiraz et",()->{long n=selected(t,"id");String reason=ask("İtiraz açıklaması");if(reason!=null)post(path+"/"+n+"/itiraz",map("aciklama",reason),refresh);}));}refresh.run();}
    private void adminAppeals(){page("İtiraz yönetimi","İlk kararı veren yönetici itirazı sonuçlandıramaz.");TableView<JsonNode> t=table("itiraz_id:İtiraz","id:Şikâyet","karar:İlk karar","itiraz_aciklamasi:Açıklama","itiraz_durumu:Durum","itiraz_karari:Sonuç");String p="/api/admin/itirazlar";Runnable refresh=()->load(t,p);ComboBox<String> decision=choose("KARAR_ONANDI","KARAR_DEGISTIRILDI","KARAR_IPTAL_EDILDI"),newDecision=choose("KABUL_EDILDI","KISMEN_KABUL_EDILDI","REDDEDILDI");body.getChildren().addAll(t,row(decision,newDecision,button("Sonuçlandır",()->{long n=selected(t,"itiraz_id");String reason=ask("İtiraz karar gerekçesi");if(reason!=null)post(p+"/"+n+"/karar",map("karar",decision.getValue(),"yeniKarar","KARAR_DEGISTIRILDI".equals(decision.getValue())?newDecision.getValue():null,"aciklama",reason),refresh);}),button("Yenile",refresh),button("Detay",()->detail(selectedRow(t)))));refresh.run();}
    private void adminUsers(){page("Kullanıcı yönetimi","Hesapları incele ve gerekçeli geçici yaptırım uygula.");TableView<JsonNode> t=table("id:No","kullaniciAdi:Kullanıcı","ad:Ad","soyad:Soyad","rol:Rol","hesapDurumu:Durum","guvenPuani:Güven");TextField search=field("Kullanıcı ara");String p="/api/admin/kullanicilar";Runnable refresh=()->load(t,p+"?boyut=100&arama="+java.net.URLEncoder.encode(search.getText(),java.nio.charset.StandardCharsets.UTF_8));ComboBox<String> tur=choose("UYARI","ISLEM_KISITLAMASI","HESAP_ASKIYA_ALMA"),days=choose("1","3","7","15","30");body.getChildren().addAll(row(search,button("Ara / yenile",refresh)),t,row(button("Detay",()->call("GET",p+"/"+selected(t,"id"),null,this::detail)),button("Yaptırımlar",()->call("GET",p+"/"+selected(t,"id")+"/yaptirimlar",null,this::detail)),tur,days,button("Uygula",()->{long n=selected(t,"id");String reason=ask("Yaptırım nedeni");if(reason!=null&&confirm("Yaptırım uygulanacak. Onaylıyor musun?"))post(p+"/"+n+"/yaptirimlar",map("yaptirimTuru",tur.getValue(),"sureGun","UYARI".equals(tur.getValue())?null:Integer.parseInt(days.getValue()),"neden",reason),refresh);}),button("Yaptırım kaldır",()->{long n=selected(t,"id");String no=ask("Yaptırım no");if(no==null)return;long y=Long.parseLong(no);String reason=ask("Kaldırma gerekçesi");if(reason!=null)post(p+"/"+n+"/yaptirimlar/"+y+"/kaldir",map("gerekce",reason),refresh);})));refresh.run();}
    private void adminContent(){page("İçerik moderasyonu","İlan, Reels ve yorumları incele, gizle veya geri yükle.");ComboBox<String> type=choose("ILAN","REELS","ILAN_YORUM","REELS_YORUM");TableView<JsonNode> t=table("id:No","kullaniciAdi:Kullanıcı","baslik:Başlık","aciklama:Açıklama","mevcutDurum:Durum","adminGizlendi:Gizli");String p="/api/admin/icerikler/";Runnable refresh=()->load(t,p+type.getValue()+"?boyut=100");type.setOnAction(e->refresh.run());body.getChildren().addAll(row(type,button("Yenile",refresh),button("Detay",()->call("GET",p+type.getValue()+"/"+selected(t,"id"),null,this::detail))),t,row(button("Gizle",()->moderate(t,p+type.getValue(),true,refresh)),button("Geri yükle",()->moderate(t,p+type.getValue(),false,refresh))));refresh.run();}
    private void moderate(TableView<JsonNode> t,String p,boolean hide,Runnable refresh){long n=selected(t,"id");String reason=ask("Moderasyon gerekçesi");if(reason!=null)post(p+"/"+n+"/moderasyon",map("gizle",hide,"gerekce",reason),refresh);}
    private void page(String title,String subtitle){body=new VBox(14);body.setPadding(new Insets(28,30,28,30));Label h=new Label(title);h.getStyleClass().add("page-title");Label sub=new Label(subtitle);sub.setWrapText(true);sub.getStyleClass().add("subtitle");body.getChildren().addAll(h,sub);ScrollPane sc=new ScrollPane(body);sc.setFitToWidth(true);body.setMinWidth(0);root.setCenter(sc); if(kdCenterOpen()){body.getStyleClass().add("kc-content");sc.getStyleClass().add("kc-scroll");}}
    private Button button(String text,Runnable action){Button b=new Button(text);b.setOnAction(e->{if(busy)return;try{action.run();}catch(Exception ex){note(ex.getMessage()==null?"Geçersiz işlem.":ex.getMessage(),true);}});return b;}
    private FlowPane row(javafx.scene.Node... nodes){FlowPane p=new FlowPane(9,9,nodes);p.setAlignment(Pos.CENTER_LEFT);return p;}
    private TextField field(String prompt){TextField f=new TextField();f.setPromptText(prompt);f.setMaxWidth(420);return f;}
    private PasswordField password(String prompt){PasswordField f=new PasswordField();f.setPromptText(prompt);f.setMaxWidth(420);return f;}
    private ComboBox<String> choose(String... values){ComboBox<String> c=new ComboBox<>(FXCollections.observableArrayList(values));c.getSelectionModel().selectFirst();return c;}
    private TableView<JsonNode> table(String... specs){TableView<JsonNode> t=new TableView<>();t.setPlaceholder(new Label("Kayıt yok"));t.setPrefHeight(310);for(String spec:specs){String[] a=spec.split(":",2);TableColumn<JsonNode,String> c=new TableColumn<>(a[1]);c.setCellValueFactory(v->new ReadOnlyStringWrapper(v.getValue().path(a[0]).asText("")));c.setPrefWidth(Math.max(100,a[1].length()*9));t.getColumns().add(c);}return t;}
    private void load(TableView<JsonNode> t,String path){call("GET",path,null,r->{t.getItems().clear();if(r.isArray())r.forEach(t.getItems()::add);});}
    private JsonNode selectedRow(TableView<JsonNode> t){JsonNode n=t.getSelectionModel().getSelectedItem();if(n==null)throw new IllegalArgumentException("Önce tablodan bir kayıt seç.");return n;}
    private long selected(TableView<JsonNode> t,String field){long n=selectedRow(t).path(field).asLong();if(n<=0)throw new IllegalArgumentException("Seçilen kaydın geçerli işlem numarası yok.");return n;}
    private long id(TextField f){long n=Long.parseLong(f.getText().trim());if(n<=0||n>Integer.MAX_VALUE)throw new IllegalArgumentException("Geçerli bir numara gir.");return n;}
    private String ask(String title){TextInputDialog d=new TextInputDialog();d.setTitle(title);d.setHeaderText(title);return d.showAndWait().map(String::strip).filter(s->!s.isBlank()).orElse(null);}
    private boolean confirm(String msg){Alert a=new Alert(Alert.AlertType.CONFIRMATION,msg,ButtonType.OK,ButtonType.CANCEL);return a.showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK;}
    private void detail(JsonNode n){TextArea a=new TextArea(n.toPrettyString());a.setEditable(false);a.setWrapText(true);a.setPrefSize(650,380);Dialog<Void> d=new Dialog<>();d.setTitle("Kayıt ayrıntısı");d.getDialogPane().setContent(a);d.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);d.showAndWait();}
    private void note(String msg,boolean error){status.setText(msg);status.setStyle(error?"-fx-text-fill: "+kdTone22("#a33232","#ffacaa")+";":"-fx-text-fill: "+kdTone22("#41634b","#b9e4cc")+";");}
    private static Map<String,Object> map(Object... values){Map<String,Object> m=new LinkedHashMap<>();for(int i=0;i<values.length;i+=2)m.put((String)values[i],values[i+1]);return m;}
    private void post(String path,Object data,Runnable refresh){call("POST",path,data,r->{note(r.path("mesaj").asText("İşlem başarılı."),false);if(refresh!=null)refresh.run();});}
    private void call(String method,String path,Object data,Consumer<JsonNode> done){
        if(busy)return;busy=true;root.setDisable(true);note("Sunucuya bağlanılıyor...",false);String access=token;
        Task<JsonNode> task=new Task<>(){protected JsonNode call() throws Exception {
            var req=HttpRequest.newBuilder(URI.create(BASE+path)).timeout(Duration.ofSeconds(15)).header("Accept","application/json");
            if(access!=null)req.header("Authorization","Bearer "+access);
            if(data==null)req.method(method,HttpRequest.BodyPublishers.noBody());else req.header("Content-Type","application/json").method(method,HttpRequest.BodyPublishers.ofString(json.writeValueAsString(data)));
            var resp=http.send(req.build(),HttpResponse.BodyHandlers.ofString(java.nio.charset.StandardCharsets.UTF_8));JsonNode r=json.createObjectNode();if(!resp.body().isBlank())try{r=json.readTree(resp.body());}catch(Exception ignored){}
            if(resp.statusCode()<200||resp.statusCode()>=300)throw new IllegalStateException("HTTP "+resp.statusCode()+" — "+r.path("mesaj").asText(r.path("message").asText(r.path("detail").asText("İşlem reddedildi."))));return r;
        }};
        task.setOnSucceeded(e->{busy=false;root.setDisable(false);note("Hazır",false);try{done.accept(task.getValue());}catch(Exception ex){note("Yanıt işlenemedi: "+ex.getMessage(),true);}});
        task.setOnFailed(e->{busy=false;root.setDisable(false);Throwable ex=task.getException();note(ex instanceof IllegalStateException?ex.getMessage():"Sunucuya ulaşılamadı. Sunucuyu ve bağlantıyı kontrol et.",true);});
        Thread thread=new Thread(task,"berra-api");thread.setDaemon(true);thread.start();
    }
}
