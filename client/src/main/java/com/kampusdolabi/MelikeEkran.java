package com.kampusdolabi;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.*;
import java.util.function.Consumer;

/** Student catalog. The session token stays in memory; server enforces permissions. */
public final class MelikeEkran {
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ExecutorService workers = Executors.newFixedThreadPool(4, r -> {Thread t=new Thread(r,"student-api"); t.setDaemon(true); return t;});
    private final BorderPane root=new BorderPane();
    private final VBox body=new VBox(16);
    private final Label status=new Label();
    private final TextField search=new TextField();
    private final ComboBox<Choice> category=new ComboBox<>();
    private final ComboBox<Choice> type=new ComboBox<>();
    private String token;
    private int userId, page, version, sessionVersion;
    private Runnable back;
    private Consumer<String> transactionPanel;
    private String username="";
    private record Choice(String id,String label){public String toString(){return label;}}
    public MelikeEkran(){
        root.getStyleClass().add("melike-root");
        var css=MelikeEkran.class.getResource("melike.css"); if(css!=null)root.getStylesheets().add(css.toExternalForm());
        body.setPadding(new Insets(28,30,28,30));
        ScrollPane scroll=new ScrollPane(body);scroll.setFitToWidth(true);scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);root.setCenter(scroll);body.setMinWidth(0);
        status.getStyleClass().add("m-status");status.setMaxWidth(Double.MAX_VALUE);status.setWrapText(true);root.setBottom(status);
        search.setPromptText("Ne arıyorsun?"); search.setPrefColumnCount(22);
        category.getItems().add(new Choice("","Tüm kategoriler"));category.getSelectionModel().selectFirst();
        type.getItems().addAll(new Choice("","Tüm işlemler"),new Choice("SATIS","Satış"),new Choice("KIRALAMA","Kiralama"),new Choice("TAKAS","Takas"));type.getSelectionModel().selectFirst();
    }
    public void setTransactionPanel(Consumer<String> panel){transactionPanel=panel;}
    public Parent giris(){
        token=null;sessionVersion++;root.setLeft(null);root.setTop(null);reset("Kampüs Dolabı","Öğrenci vitrini • bağımsız test ekranı");
        TextField user=new TextField();user.setPromptText("E-posta veya kullanıcı adı");PasswordField pw=new PasswordField();pw.setPromptText("Şifre");
        VBox form=new VBox(12,title("Dolabına hoş geldin","m-section"),user,pw,btn("Giriş yap",()->{
            String name=user.getText().trim(), password=pw.getText();pw.clear();
            if(name.isEmpty()||password.isEmpty()){note("E-posta ve şifre gerekli.");return;}
            call("POST","/api/auth/giris",Map.of("kullaniciBilgisi",name,"sifre",password,"beniHatirla",false),r->{
                if(r.path("otpGerekli").asBoolean()||!r.path("rol").asText().equals("STUDENT")||!r.path("emailDogrulandi").asBoolean()||!r.path("basarili").asBoolean()||r.path("token").asText("").isBlank()) {note("Doğrulanmış öğrenci hesabı gerekli. Kayıt ve doğrulama için Berra ekranını kullan.");return;}
                panel(r.path("token").asText(),this::giris);
            });
        }));form.setMaxWidth(420);form.getStyleClass().add("m-card");body.setAlignment(Pos.TOP_CENTER);body.getChildren().add(form);return root;
    }
    /** Used later by the common application after Berra's authentication flow. */
    public Parent panel(String accessToken,Runnable onBack){
        token=accessToken;sessionVersion++;back=onBack;search.clear();category.getSelectionModel().selectFirst();type.getSelectionModel().selectFirst();root.setLeft(null);root.setTop(null);reset("Oturum","Hesap bilgileri yükleniyor.");body.getChildren().add(btn("Geri",onBack));
        call("GET","/api/auth/oturum",null,s->{
            if(!s.path("rol").asText().equals("STUDENT")||!s.path("emailDogrulandi").asBoolean()){note("Doğrulanmış öğrenci hesabı gerekli.");body.getChildren().add(btn("Geri",onBack));return;}
            userId=s.path("kullaniciId").asInt();username=s.path("kullaniciAdi").asText();nav();home(true);
            loadCategories();
        });return root;
    }

private VBox brandLogo() {

    javafx.scene.shape.SVGPath hanger =
            new javafx.scene.shape.SVGPath();

hanger.setContent(
    "M50 22 " +
    "C50 16 59 14 59 8 " +
    "C59 4 56 2 53 2 " +
    "C49 2 47 5 48 8 " +
    "M50 22 L8 52 L92 52 Z"
);

    hanger.setFill(javafx.scene.paint.Color.TRANSPARENT);
    hanger.setStroke(javafx.scene.paint.Color.web("#D8C6AD"));
    hanger.setStrokeWidth(2.3);
    hanger.setStrokeLineCap(
        javafx.scene.shape.StrokeLineCap.ROUND
    );
    hanger.setStrokeLineJoin(
        javafx.scene.shape.StrokeLineJoin.ROUND
    );

    StackPane hangerArea = new StackPane(hanger);
    hangerArea.setPrefSize(110, 68);
    hangerArea.setMinSize(110, 68);
    hangerArea.setMaxSize(110, 68);

    Label campus = new Label("KAMPÜS");
    campus.getStyleClass().add("m-brand-line");

    Label dolabi = new Label("DOLABI");
    dolabi.getStyleClass().add("m-brand-line");

    VBox brandName = new VBox(0, campus, dolabi);
    brandName.setAlignment(Pos.CENTER);

    Label slogan = new Label(
        "Tarzını paylaş,\ndolabını yenile."
    );
    slogan.getStyleClass().add("m-brand-tagline");
    slogan.setTextAlignment(
        javafx.scene.text.TextAlignment.CENTER
    );
    slogan.setAlignment(Pos.CENTER);
    slogan.setWrapText(true);

    VBox logo = new VBox(5, hangerArea, brandName, slogan);
    logo.setAlignment(Pos.CENTER);
    logo.setMaxWidth(Double.MAX_VALUE);
    logo.setPadding(new Insets(16, 0, 24, 0));

    return logo;
} 



    private void kdVitrinButton(Button item) {
        String label=item.getText().toLowerCase(java.util.Locale.forLanguageTag("tr"));
        if (label.equals("incele")) {
            item.getStyleClass().add("kd-review");
            item.setMaxWidth(Double.MAX_VALUE);
        } else if(label.endsWith("temizle")) item.getStyleClass().add("kd-clean");
        else if(label.contains("reels") && label.contains("ke\u015ffet")) item.getStyleClass().add("kd-watch");
    }

    private final java.util.List<Button> kdLinks = new java.util.ArrayList<>();
    private void kdPick(int index) {
        for(int i=0;i<kdLinks.size();i++) {
            Button b=kdLinks.get(i);
            b.getStyleClass().remove("kd-current");
            if(i==index) b.getStyleClass().add("kd-current");
        }
    }

    private void kdGoldLogo(javafx.scene.Node node){
        if(node instanceof javafx.scene.shape.SVGPath line){
            line.setStroke(javafx.scene.paint.LinearGradient.valueOf(
                "linear-gradient(to bottom right, #D4AF37 0%, #FFF4B1 28%, #E2AD42 52%, #FFF2A3 76%, #D4AF37 100%)"));
            line.setStrokeWidth(2.6);
            line.setEffect(new javafx.scene.effect.DropShadow(8,javafx.scene.paint.Color.web("#F8BC43",0.75)));
        } else if(node instanceof javafx.scene.Parent group){
            for(var child:group.getChildrenUnmodifiable()) kdGoldLogo(child);
        }
    }
    private void kdGoldHeader(){
        var list=body.getChildren();
        if(list.size()<3 || !(list.get(0) instanceof Label h) || !"Dolab\u0131m".equals(h.getText())
                || !(list.get(1) instanceof Label sub))return;
        var tools=list.get(2);
        if(!(tools instanceof Button) && !(tools instanceof FlowPane) && !(tools instanceof HBox))return;
        list.remove(0,3);
        VBox words=new VBox(5,h,sub);
        words.setMinWidth(0);
        HBox.setHgrow(words,Priority.ALWAYS);
        if(tools instanceof FlowPane flow){
            flow.setPrefWrapLength(170);flow.setAlignment(Pos.CENTER_RIGHT);
        }
        HBox head=new HBox(16,words,tools);
        head.setAlignment(Pos.CENTER_LEFT);
        head.getStyleClass().add("kg-header");
        list.add(0,head);
    }
    private void kdGoldCrop(ImageView iv,double w,double h){
        var img=iv.getImage();
        if(img==null || img.getWidth()<=0 || img.getHeight()<=0)return;
        double scale=Math.min(img.getWidth()/w,img.getHeight()/h);
        double cw=w*scale,ch=h*scale;
        iv.setViewport(new javafx.geometry.Rectangle2D((img.getWidth()-cw)/2,(img.getHeight()-ch)/2,cw,ch));
        iv.setPreserveRatio(false);iv.setFitWidth(w);iv.setFitHeight(h);iv.setSmooth(true);
    }
    private void kdGoldCard(VBox box,JsonNode product){
        var children=box.getChildren();
        if(children.size()<6 || !(children.get(0) instanceof StackPane frame)
            || !(children.get(1) instanceof Label name) || !(children.get(3) instanceof Label amount)
            || !(children.get(4) instanceof Label) || !(children.get(5) instanceof Button review))return;
        box.getStyleClass().add("kg-product");
        box.setMinWidth(250);box.setPrefWidth(250);box.setMaxWidth(250);box.setSpacing(7);
        box.setPadding(new Insets(8,8,10,8));
        final int w=232,h=200;
        frame.setMinSize(w,h);frame.setPrefSize(w,h);frame.setMaxSize(w,h);
        var clip=new javafx.scene.shape.Rectangle(w,h);clip.setArcWidth(24);clip.setArcHeight(24);
        frame.setClip(clip);
        for(var child:frame.getChildren())if(child instanceof ImageView iv)kdGoldCrop(iv,w,h);
        frame.getChildren().addListener((javafx.collections.ListChangeListener<javafx.scene.Node>) change->{
            while(change.next())for(var added:change.getAddedSubList())if(added instanceof ImageView iv)kdGoldCrop(iv,w,h);
        });
        name.setText(product.path("baslik").asText(name.getText()));
        name.getStyleClass().add("kg-title");name.setWrapText(true);
        name.setMinWidth(0);name.setPrefWidth(232);name.setMaxWidth(232);
        name.setMinHeight(44);name.setPrefHeight(44);name.setMaxHeight(44);name.setAlignment(Pos.TOP_LEFT);
        name.setTooltip(new Tooltip(name.getText()));
        amount.setText(amount.getText().replaceAll("(?<=\\d)[.,]0+(?=\\s*\u20ba)",""));
        amount.setWrapText(true);
        Label seller=new Label("@"+product.path("kullaniciAdi").asText());
        seller.setMinWidth(0);seller.setMaxWidth(Double.MAX_VALUE);HBox.setHgrow(seller,Priority.ALWAYS);
        String state=product.path("ilanDurumu").asText();
        Label badge=new Label(displayState(state));badge.setMinWidth(Region.USE_PREF_SIZE);
        badge.getStyleClass().add("AKTIF".equals(state)?"kg-live":"kg-other");
        HBox meta=new HBox(5,seller,badge);meta.setAlignment(Pos.CENTER_LEFT);
        children.set(4,meta);
        review.setMaxWidth(Double.MAX_VALUE);review.getStyleClass().add("kg-open");
    }

    private void kdVitrinMenu(VBox nav) { if(!nav.getChildren().isEmpty())kdGoldLogo(nav.getChildren().get(0));
        String[] paths={
            "M2 10 L10 3 L18 10 M4 9 V18 H8 V12 H12 V18 H16 V9",
            "M4 2 L18 10 L4 18 Z",
            "M6 6 A4 4 0 1 1 14 6 A4 4 0 1 1 6 6 M2 18 Q2 12 10 12 Q18 12 18 18",
            "M10 18 L3 11 C-3 4 6 0 10 6 C14 0 23 4 17 11 Z",
            "M2 2 H18 V17 H2 Z M10 2 V17 M7 9 V11 M13 9 V11 M4 17 V19 M16 17 V19",
            "M2 6 H18 L14 2 M18 14 H2 L6 18",
            "M10 2 L19 7 L10 12 L1 7 Z M1 11 L10 16 L19 11 M1 15 L10 20 L19 15",
            "M9 2 H2 V18 H9 M8 10 H19 M15 6 L19 10 L15 14"
        };
        kdLinks.clear();
        nav.setMinWidth(224); nav.setPrefWidth(244); nav.setMaxWidth(244);
        nav.setSpacing(7);
        for(int i=0;i<nav.getChildren().size();i++) {
            var child=nav.getChildren().get(i);
            if(child instanceof Label && child.getStyleClass().contains("m-nav-heading")) {
                Region rule=new Region();
                rule.getStyleClass().add("kd-rule");
                rule.setMinHeight(1); rule.setMaxHeight(1);
                HBox.setHgrow(rule,Priority.ALWAYS);
                HBox section=new HBox(12);
                section.setAlignment(Pos.CENTER_LEFT);
                section.getStyleClass().add("kd-group");
                nav.getChildren().set(i,section);
                section.getChildren().addAll(child,rule);
            } else if(child instanceof Label && child.getStyleClass().contains("m-user")) {
                kpSidebar(nav,i);
            } else if(child instanceof Button) {
                Button b=(Button)child;
                boolean exit=i==nav.getChildren().size()-1;
                int idx=exit ? 7 : kdLinks.size();
                var icon=new javafx.scene.shape.SVGPath();
                icon.setContent(paths[Math.min(idx,7)]);
                icon.setStrokeLineJoin(javafx.scene.shape.StrokeLineJoin.ROUND);
                icon.setStrokeLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
                icon.getStyleClass().add("kd-icon");
                StackPane holder=new StackPane(icon);
                holder.setMinSize(22,22); holder.setPrefSize(22,22);
                b.setGraphic(holder); b.setGraphicTextGap(13);
                b.setMaxWidth(Double.MAX_VALUE);
                b.getStyleClass().remove("kd-watch");
                if(!exit) {
                    kdLinks.add(b);
                    b.addEventFilter(javafx.event.ActionEvent.ACTION,e->kdPick(idx));
                }
            }
        }
        kdPick(0);
        if(!body.getProperties().containsKey("kd-watch-pages")) {
            body.getProperties().put("kd-watch-pages",true);
            body.getChildren().addListener((javafx.collections.ListChangeListener<javafx.scene.Node>) change -> {
                while(change.next()) for(var child:change.getAddedSubList()) {
                    if(child.getStyleClass().contains("m-hero")) kdPick(0);
                    if(child instanceof Label && child.getStyleClass().contains("m-heading")) {
                        String text=((Label)child).getText().toLowerCase(java.util.Locale.forLanguageTag("tr"));
                        if(text.startsWith("kamp\u00fcs vitrini")) kdPick(0);
                        else if(text.contains("reels") || text.startsWith("ke\u015ffet") || text.startsWith("favori video")) kdPick(1);
                        else if(text.startsWith("profilim")) kdPick(2);
                        else if(text.startsWith("favoriler")) kdPick(3);
                        else if(text.startsWith("dolab\u0131m")) kdPick(4);
                        else if(text.startsWith("takas tekliflerim")) kdPick(5);
                    }
                }
            });
        }
        ScrollPane side=new ScrollPane(nav);
        side.getStyleClass().add("kd-side");
        side.setFitToWidth(true); side.setFitToHeight(true);
        side.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        side.setMinWidth(244); side.setPrefWidth(244); side.setMaxWidth(244);
        nav.setMinHeight(Region.USE_PREF_SIZE);
        root.setLeft(side);
    }

    private void nav(){
        VBox nav=new VBox(7,brandLogo(),
        title("@"+username,"m-user"),title("KEŞFET","m-nav-heading"),btn("Ana sayfa",()->home(true)),btn("Keşfet / Reels",()->reels(false,0)),title("KİŞİSEL ALAN","m-nav-heading"),btn("Profilim",this::profile),btn("Favoriler",()->collection("Favorilerim","/api/favorilerim/ilanlar")),btn("Dolabım",()->collection("Dolabım","/api/ilanlarim")),title("İŞLEMLER","m-nav-heading"),btn("Takas tekliflerim",this::swaps));
        nav.getStyleClass().add("m-nav");nav.setPrefWidth(220);nav.setMinWidth(190);nav.setFillWidth(true);
        if(transactionPanel!=null)nav.getChildren().add(btn("İşlem merkezi",()->openTransactions()));
        Region space=new Region();VBox.setVgrow(space,Priority.ALWAYS);nav.getChildren().addAll(space,btn("Çıkış yap",()->call("POST","/api/auth/cikis",null,r->{token=null;sessionVersion++;back.run();})));kdVitrinMenu(nav);
    }
    private void loadCategories(){
        String access=token;int session=sessionVersion;
        workers.execute(()->{try{JsonNode data=request("GET","/api/kategoriler",null,access);Platform.runLater(()->{if(session!=sessionVersion)return;category.getItems().setAll(new Choice("","Tüm kategoriler"));for(JsonNode n:data)category.getItems().add(new Choice(n.path("id").asText(),n.path("kategori").asText()+" / "+n.path("ad").asText()));category.getSelectionModel().selectFirst();});}catch(Exception e){Platform.runLater(()->{if(session==sessionVersion)note("Kategoriler yüklenemedi: "+e.getMessage());});}});
    }
    private javafx.scene.shape.SVGPath kdDayIcon(String path) {
        var icon=new javafx.scene.shape.SVGPath();
        icon.setContent(path);
        icon.setStrokeLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
        icon.setStrokeLineJoin(javafx.scene.shape.StrokeLineJoin.ROUND);
        icon.getStyleClass().add("kn-line");
        return icon;
    }
    private void kdThemeLabel(Button button){
        boolean dark=root.getStyleClass().contains("kn-night");
        button.setText(dark?"G\u00fcnd\u00fcz modu":"Gece modu");
        button.setGraphic(kdDayIcon(dark?
            "M6 11 A5 5 0 1 0 16 11 A5 5 0 1 0 6 11 M11 1 V3 M11 19 V21 M1 11 H3 M19 11 H21 M4 4 L5 5 M17 17 L18 18 M4 18 L5 17 M17 5 L18 4":
            "M10 2 A9 9 0 1 0 20 15 A9 9 0 0 1 10 2 Z"));
    }
    private void kdPlaceFilters(GridPane bar,boolean wide){
        if(Boolean.valueOf(wide).equals(bar.getUserData()))return;
        bar.setUserData(wide);
        var nodes=bar.getChildren();
        bar.getColumnConstraints().clear();
        double[] sizes=wide?new double[]{-1,210,160,86,122}:new double[]{-1,148,122};
        for(double size:sizes){
            ColumnConstraints col=new ColumnConstraints();
            if(size<0){col.setMinWidth(0);col.setPrefWidth(180);col.setHgrow(Priority.ALWAYS);}
            else {col.setMinWidth(size);col.setPrefWidth(size);col.setMaxWidth(size);}
            bar.getColumnConstraints().add(col);
        }
        if(wide){
            for(int i=0;i<5;i++)GridPane.setConstraints(nodes.get(i),i,0,1,1);
        } else {
            GridPane.setConstraints(nodes.get(0),0,0,2,1);
            GridPane.setConstraints(nodes.get(3),2,0,1,1);
            GridPane.setConstraints(nodes.get(1),0,1,1,1);
            GridPane.setConstraints(nodes.get(2),1,1,1,1);
            GridPane.setConstraints(nodes.get(4),2,1,1,1);
        }
    }
    private void kdSearchBar(){
        if(body.getChildren().isEmpty() || !(body.getChildren().get(0) instanceof Label titleLabel))return;
        Button theme=new Button();theme.getStyleClass().add("kn-toggle");
        theme.setGraphicTextGap(10);theme.setMinWidth(Region.USE_PREF_SIZE);
        kdThemeLabel(theme);
        theme.setOnAction(event->{
            if(!root.getStyleClass().remove("kn-night"))root.getStyleClass().add("kn-night");
            kdThemeLabel(theme);
        });
        HBox header=new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);
        Region gap=new Region();HBox.setHgrow(gap,Priority.ALWAYS);
        body.getChildren().set(0,header);
        header.getChildren().addAll(titleLabel,gap,theme);
        if(!(search.getParent() instanceof Pane row) || !(category.getParent() instanceof Pane options)
           || row==options || type.getParent()!=options || !(row.getParent() instanceof VBox panel)
           || options.getParent()!=panel || !body.getChildren().contains(panel))return;
        Button go=null,clear=null;
        for(var node:row.getChildren())if(node instanceof Button b)go=b;
        for(var node:options.getChildren())if(node instanceof Button b)clear=b;
        if(go==null || clear==null || row.getChildren().size()!=2 || options.getChildren().size()!=3 || panel.getChildren().size()!=3)return;
        row.getChildren().clear();options.getChildren().clear();
        var lens=kdDayIcon("M2 9 A7 7 0 1 1 16 9 A7 7 0 1 1 2 9 M14 14 L21 21");
        HBox input=new HBox(12,lens,search);input.setMinWidth(0);
        input.setAlignment(Pos.CENTER_LEFT);HBox.setHgrow(search,Priority.ALWAYS);
        search.setMinWidth(0);search.setMaxWidth(Double.MAX_VALUE);
        search.setPromptText("Ne ar\u0131yorsun?");
        clear.setText("Temizle");clear.getStyleClass().add("kn-reset");
        clear.setGraphic(kdDayIcon("M2 8 A8 8 0 1 1 3 16 M2 2 V8 H8"));
        clear.setGraphicTextGap(7);
        go.getStyleClass().add("kn-go");
        for(Region item:new Region[]{search,category,type,go,clear}){
            item.setMinWidth(0);item.setMaxWidth(Double.MAX_VALUE);
            item.setMinHeight(42);item.setPrefHeight(42);item.setMaxHeight(42);
        }
        GridPane bar=new GridPane();bar.getStyleClass().add("kn-bar");
        bar.setMinWidth(0);bar.setHgap(12);bar.setVgap(10);
        bar.getChildren().addAll(input,category,type,go,clear);
        kdPlaceFilters(bar,root.getWidth()>1200);
        bar.widthProperty().addListener((obs,oldWidth,width)->kdPlaceFilters(bar,width.doubleValue()>=880));
        body.getChildren().set(body.getChildren().indexOf(panel),bar);
    }

    private void home(boolean first){
        if(first)page=0;reset("Kampüs vitrini","İhtiyacın olanı bul, fazlanı paylaş.");
        VBox hero=new VBox(13);
        hero.getStyleClass().add("m-hero");
        hero.getChildren().addAll(
            title("KAMPÜS DOLABI  /  ÖĞRENCİ PAZARYERİ","m-eyebrow"),
            title("Tarzını paylaş, dolabını yenile.","m-hero-title"),
            title("Kampüsündeki öğrencilerle kıyafetlerini keşfet; sat, takas et veya kirala.","m-hero-copy")
        );
        HBox heroActions=new HBox(10,
            btn("＋ Yeni ilan oluştur",()->editListing(json.createObjectNode())),
            btn("▶ Reels keşfet",()->reels(false,0))
        );
        heroActions.getStyleClass().add("m-hero-actions");
        FlowPane chips=new FlowPane(8,8);
        for(String label:new String[]{"SATIŞ","TAKAS","KİRALAMA","ÖĞRENCİ TOPLULUĞU"}){
            Label chip=title(label,"m-chip");chips.getChildren().add(chip);
        }
        hero.getChildren().addAll(heroActions,chips);
        body.getChildren().add(hero);
        search.setMinWidth(0);search.setMaxWidth(Double.MAX_VALUE);
        Button find=btn("Ara",()->home(true));find.setMinWidth(78);
        HBox searchRow=new HBox(10,search,find);searchRow.setAlignment(Pos.CENTER_LEFT);HBox.setHgrow(search,Priority.ALWAYS);
        category.setPrefWidth(260);category.setMaxWidth(260);type.setPrefWidth(155);
        FlowPane filters=new FlowPane(10,10,category,type,btn("Filtreleri temizle",()->{search.clear();category.getSelectionModel().selectFirst();type.getSelectionModel().selectFirst();home(true);}));filters.setAlignment(Pos.CENTER_LEFT);
        VBox filterCard=new VBox(12,title("Sana uygun ilanları bul","m-section"),searchRow,filters);filterCard.getStyleClass().add("m-card");body.getChildren().add(filterCard);search.setOnAction(e->home(true)); kdSearchBar();
        String path="/api/ilanlar?sayfa="+page+"&arama="+URLEncoder.encode(search.getText().trim(),StandardCharsets.UTF_8);
        if(category.getValue()!=null&&!category.getValue().id().isEmpty())path+="&altKategoriId="+category.getValue().id();if(type.getValue()!=null&&!type.getValue().id().isEmpty())path+="&tur="+type.getValue().id();
        call("GET",path,null,r->{cards(r,()->home(false));Button previous=btn("← Önceki",()->{page--;home(false);}),next=btn("Sonraki →",()->{page++;home(false);});previous.setDisable(page==0);next.setDisable(r.size()<30);HBox pager=new HBox(12,previous,new Label("Sayfa "+(page+1)),next);pager.setAlignment(Pos.CENTER);body.getChildren().add(pager);});
    }
    private void collection(String heading,String path){if("/api/favorilerim/ilanlar".equals(path)){kfAll();return;}reset(heading,heading.equals("Dolabım")?"Kendi ürünlerin ve ilan durumları":"Kaydettiğin ürünler");if(heading.equals("Dolabım"))body.getChildren().add(btn("+ Yeni ilan",()->editListing(json.createObjectNode())));else body.getChildren().add(btn("Favorilerim",()->reels(true,0)));call("GET",path,null,r->cards(r,()->collection(heading,path)));}
    private void cards(JsonNode rows,Runnable returnTo){ kdGoldHeader();
        if(!rows.isArray()||rows.isEmpty()){VBox empty=new VBox(10,title("Henüz gösterilecek ilan yok","m-section"),title("Filtreleri değiştir veya dolabına yeni bir ürün ekle.","m-muted"),btn("Dolabıma git",()->collection("Dolabım","/api/ilanlarim")));empty.getStyleClass().add("m-empty");empty.setAlignment(Pos.CENTER);empty.setMinHeight(175);body.getChildren().add(empty);return;}
        FlowPane grid=new FlowPane(16,16);grid.setPrefWrapLength(850);body.getChildren().add(grid);
        for(JsonNode n:rows){int id=n.path("id").asInt();VBox card=new VBox(8);card.getStyleClass().add("m-card");card.setPrefWidth(248);card.setMaxWidth(248);
            StackPane photo=photo(n,"kapakId",218,185);Label heading=title(n.path("baslik").asText(),"m-section");heading.setWrapText(true);
            card.getChildren().addAll(photo,heading,new Label(n.path("kategori").asText()+" • "+n.path("beden").asText()),title(price(n),"m-price"),new Label("@"+n.path("kullaniciAdi").asText()+" · "+displayState(n.path("ilanDurumu").asText())),btn("İncele",()->detail(id,returnTo)));kdGoldCard(card,n); grid.getChildren().add(card);
        }
    }
    private String displayState(String s){return switch(s){case "AKTIF"->"Yayında";case "PASIF"->"Yayında değil";case "TASLAK"->"Taslak";case "COK_IYI"->"Çok iyi";case "IYI"->"İyi";case "YENI"->"Yeni";case "SATILDI"->"Satıldı";case "REZERVE"->"Rezerve";default->s;};}
    private String price(JsonNode n){StringBuilder b=new StringBuilder();if(n.hasNonNull("satisFiyati"))b.append(n.path("satisFiyati").asText()).append(" ₺ satış  ");if(n.hasNonNull("gunlukUcret"))b.append(n.path("gunlukUcret").asText()).append(" ₺/gün  ");if(n.hasNonNull("takasDegeri"))b.append("Takas");return b.toString().strip();}
    private StackPane photo(JsonNode n,String key,int width,int height){
        StackPane box=new StackPane(new Label("Fotoğraf yok"));box.getStyleClass().add("m-photo");box.setMinSize(width,height);box.setMaxSize(width,height);box.setPrefSize(width,height);
        if(n.hasNonNull(key)){String path="/api/ilanlar/"+n.path("id").asInt()+"/fotograflar/"+n.path(key).asInt();image(box,path,width,height);}return box;
    }
    private void image(StackPane box,String path,int width,int height){
        String access=token;int view=version;box.getChildren().setAll(new Label("Yükleniyor…"));workers.execute(()->{try{byte[] data=send("GET",path,null,access).body();Image img=new Image(new ByteArrayInputStream(data),width,height,true,true);Platform.runLater(()->{if(view!=version)return;if(img.isError()){box.getChildren().setAll(new Label("Fotoğraf açılamadı"));return;}ImageView iv=new ImageView(img);iv.setFitWidth(width);iv.setFitHeight(height);iv.setPreserveRatio(true);box.getChildren().setAll(iv);});}catch(Exception e){Platform.runLater(()->{if(view==version)box.getChildren().setAll(new Label("Fotoğraf açılamadı"));});}});
    }
    private void detail(int id,Runnable returnTo){ixDetail(id,returnTo);}
    private void ixPreviousDetail(int id,Runnable returnTo){
        reset("İlan detayı","Ürün bilgileri");body.getChildren().add(btn("← Geri",returnTo));String base="/api/ilanlar/"+id;
        call("GET",base,null,n->{
            FlowPane gallery=new FlowPane(10,10);for(JsonNode f:n.path("fotograflar")){StackPane p=new StackPane();p.getStyleClass().add("m-photo");p.setPrefSize(240,210);image(p,base+"/fotograflar/"+f.path("id").asInt(),240,210);gallery.getChildren().add(p);}if(gallery.getChildren().isEmpty())gallery.getChildren().add(photo(n,"kapakId",240,210));
            Label desc=new Label(n.path("aciklama").asText());desc.setWrapText(true);Label defects=new Label("Kusur açıklaması: "+n.path("kusurAciklamasi").asText("Belirtilmemiş"));defects.setWrapText(true);
            gallery.setPrefWrapLength(245);gallery.setPrefWidth(245);gallery.setMaxWidth(245);
            VBox info=new VBox(12,title(n.path("baslik").asText(),"m-heading"),title(price(n),"m-price"),title("İlan #"+id+"  ·  @"+n.path("kullaniciAdi").asText(),"m-muted"),title(n.path("kategori").asText()+"  ·  Beden: "+n.path("beden").asText(),"m-section"),title(displayState(n.path("urunDurumu").asText())+"  ·  "+displayState(n.path("ilanDurumu").asText()),"m-muted"),desc,defects);info.setPrefWidth(380);info.setMaxWidth(380);
            FlowPane product=new FlowPane(22,18,gallery,info);product.getStyleClass().add("m-card");product.setAlignment(Pos.TOP_LEFT);body.getChildren().add(product);
            if(n.path("kullaniciId").asInt()==userId)ownListing(n,base,returnTo);
            if(n.path("ilanDurumu").asText().equals("AKTIF")&&!truth(n.path("adminGizlendi"))){
                HBox actions=new HBox(8,btn("Favoriye ekle",()->call("POST",base+"/favori",null,x->note("Favoriye eklendi."))),btn("Favoriden çıkar",()->call("DELETE",base+"/favori",null,x->note("Favoriden çıkarıldı."))));body.getChildren().add(actions);
                if(n.path("kullaniciId").asInt()!=userId&&transactionPanel!=null)actions.getChildren().add(btn("İşlem merkezi",()->openTransactions()));
                if(n.path("kullaniciId").asInt()!=userId&&n.hasNonNull("takasDegeri"))actions.getChildren().add(btn("Takas teklif et",()->swapOffer(id,()->detail(id,returnTo))));
                VBox comments=new VBox(10);body.getChildren().addAll(title("Yorumlar","m-section"),comments);loadComments(base,comments);
                if(truth(n.path("yorumlarAcik"))){TextField text=new TextField();text.setPromptText("Yorumunu yaz (en fazla 500 karakter)");Button send=btn("Gönder",()->{String value=text.getText().trim();if(value.isEmpty()||value.length()>500){note("1–500 karakterlik yorum gir.");return;}call("POST",base+"/yorumlar",Map.of("yorum",value),x->{text.clear();loadComments(base,comments);});});HBox line=new HBox(8,text,send);HBox.setHgrow(text,Priority.ALWAYS);body.getChildren().add(line);}
            }
        });
    }
    private void loadComments(String base,VBox comments){call("GET",base+"/yorumlar",null,r->{comments.getChildren().clear();if(r.isEmpty())comments.getChildren().add(new Label("Henüz yorum yok."));for(JsonNode c:r){Label l=new Label("@"+c.path("kullaniciAdi").asText()+": "+c.path("yorum").asText());l.setWrapText(true);VBox item=new VBox(6,l);item.getStyleClass().add("m-card");if(c.path("kullaniciId").asInt()==userId)item.getChildren().add(btn("Yorumumu sil",()->call("DELETE",base+"/yorumlar/"+c.path("id").asInt(),null,x->loadComments(base,comments))));comments.getChildren().add(item);}});}
    private void openTransactions(){clearVideo();version++;if(transactionPanel!=null)transactionPanel.accept(token);}
    private TextField field(JsonNode n,String key,String hint){TextField f=new TextField(n.path(key).asText(""));f.setPromptText(hint);return f;}
    private TextArea area(JsonNode n,String key,String hint){TextArea f=new TextArea(n.path(key).asText(""));f.setPromptText(hint);f.setPrefRowCount(3);f.setWrapText(true);return f;}
    private ComboBox<String> options(String selected,String... vals){ComboBox<String> b=new ComboBox<>();b.getItems().addAll(vals);b.setValue(b.getItems().contains(selected)?selected:vals[0]);return b;}
    private void rowField(GridPane g,int row,String label,javafx.scene.Node field){g.add(new Label(label),0,row);g.add(field,1,row);GridPane.setHgrow(field,Priority.ALWAYS);if(field instanceof Region r)r.setMaxWidth(Double.MAX_VALUE);}
    private GridPane form(){GridPane g=new GridPane();g.setHgap(16);g.setVgap(10);g.setMaxWidth(750);ColumnConstraints c=new ColumnConstraints();c.setHgrow(Priority.ALWAYS);g.getColumnConstraints().addAll(new ColumnConstraints(175),c);return g;}
    private java.math.BigDecimal decimal(TextField f){String v=f.getText().trim().replace(',','.');return v.isEmpty()?null:new java.math.BigDecimal(v);}
    private Integer integer(TextField f){String v=f.getText().trim();return v.isEmpty()?null:Integer.valueOf(v);}
    private boolean truth(JsonNode n){return n.asBoolean(false)||n.asInt(0)!=0;}
    private void editListing(JsonNode n){
        boolean edit=n.hasNonNull("id");int id=n.path("id").asInt();reset(edit?"İlanı düzenle":"Yeni ilan","Ürün bilgilerini ve en az bir işlem seçeneğini gir.");
        body.getChildren().add(btn("← Dolabım",()->collection("Dolabım","/api/ilanlarim")));
        GridPane g=form();ComboBox<Choice> cat=new ComboBox<>(),brand=new ComboBox<>();
        for(Choice c:category.getItems())if(!c.id().isEmpty())cat.getItems().add(c);
        for(Choice c:cat.getItems())if(c.id().equals(n.path("altKategoriId").asText()))cat.setValue(c);
        if(cat.getValue()==null&&!cat.getItems().isEmpty())cat.getSelectionModel().selectFirst();
        brand.getItems().add(new Choice("","Marka belirtilmedi"));brand.getSelectionModel().selectFirst();
        TextField name=field(n,"baslik","Örn. Kot ceket"),size=field(n,"beden","M, 38, L…"),sale=field(n,"satisFiyati","350"),swap=field(n,"takasDegeri","350"),daily=field(n,"gunlukUcret","50"),value=field(n,"kiralamaDegeri","500"),deposit=field(n,"depozito","200"),min=field(n,"minimumGun","1"),max=field(n,"maksimumGun","30");
        TextArea description=area(n,"aciklama","Ürün açıklaması"),defects=area(n,"kusurAciklamasi","Varsa kusurları belirt");
        ComboBox<String> gender=options(n.path("cinsiyet").asText("UNISEX"),"UNISEX","KADIN","ERKEK"),condition=options(n.path("urunDurumu").asText("COK_IYI"),"COK_IYI","IYI","KULLANILMIS","ETIKETLI_YENI","ETIKETSIZ_YENI");
        rowField(g,0,"Başlık",name);rowField(g,1,"Kategori",cat);rowField(g,2,"Marka (isteğe bağlı)",brand);rowField(g,3,"Açıklama",description);rowField(g,4,"Cinsiyet",gender);rowField(g,5,"Beden",size);rowField(g,6,"Ürün durumu",condition);rowField(g,7,"Kusur açıklaması",defects);rowField(g,8,"Satış fiyatı (TL)",sale);rowField(g,9,"Takas değeri (TL)",swap);rowField(g,10,"Günlük kira (TL)",daily);rowField(g,11,"Kiralama ürün değeri",value);rowField(g,12,"Depozito (TL)",deposit);rowField(g,13,"En az gün",min);rowField(g,14,"En çok gün",max);
        body.getChildren().addAll(new Label("Kullanmayacağın işlem türlerinin fiyat alanlarını boş bırak."),g);
        Button save=new Button(edit?"Değişiklikleri kaydet":"İlanı yayınla");body.getChildren().add(save);save.setOnAction(e->{try{
            if(cat.getValue()==null||name.getText().isBlank()||description.getText().isBlank()||size.getText().isBlank())throw new IllegalArgumentException("Başlık, kategori, açıklama ve beden gerekli.");
            Map<String,Object> data=new java.util.LinkedHashMap<>();data.put("altKategoriId",Integer.valueOf(cat.getValue().id()));data.put("markaId",brand.getValue()==null||brand.getValue().id().isEmpty()?null:Integer.valueOf(brand.getValue().id()));data.put("baslik",name.getText().trim());data.put("aciklama",description.getText().trim());data.put("cinsiyet",gender.getValue());data.put("beden",size.getText().trim());data.put("urunDurumu",condition.getValue());data.put("kusurAciklamasi",defects.getText().trim());data.put("satisFiyati",decimal(sale));data.put("takasDegeri",decimal(swap));data.put("gunlukUcret",decimal(daily));data.put("kiralamaDegeri",decimal(value));data.put("depozito",decimal(deposit));data.put("minimumGun",integer(min));data.put("maksimumGun",integer(max));
            if(data.get("satisFiyati")==null&&data.get("takasDegeri")==null&&data.get("gunlukUcret")==null)throw new IllegalArgumentException("En az bir işlem fiyatı gir.");
            call(edit?"PUT":"POST",edit?"/api/ilanlar/"+id:"/api/ilanlar",data,r->detail(r.path("id").asInt(id),()->collection("Dolabım","/api/ilanlarim")));
        }catch(IllegalArgumentException ex){note("Alanları kontrol et: "+ex.getMessage());}});
        call("GET","/api/kategoriler",null,r->{cat.getItems().clear();for(JsonNode x:r){Choice c=new Choice(x.path("id").asText(),x.path("kategori").asText()+" / "+x.path("ad").asText());cat.getItems().add(c);if(c.id().equals(n.path("altKategoriId").asText()))cat.setValue(c);}if(cat.getValue()==null)cat.getSelectionModel().selectFirst();});
        call("GET","/api/markalar",null,r->{for(JsonNode x:r){Choice c=new Choice(x.path("id").asText(),x.path("ad").asText());brand.getItems().add(c);if(c.id().equals(n.path("markaId").asText()))brand.setValue(c);}});
    }
    private void ownListing(JsonNode n,String base,Runnable returnTo){
        String state=n.path("ilanDurumu").asText();if(truth(n.path("adminGizlendi"))||!java.util.Set.of("AKTIF","PASIF","TASLAK").contains(state))return;
        FlowPane actions=new FlowPane(8,8);actions.getChildren().addAll(btn("Düzenle",()->editListing(n)),btn(state.equals("AKTIF")?"Yayından kaldır":"Yayınla",()->{if(!state.equals("AKTIF")&&!n.hasNonNull("satisFiyati")&&!n.hasNonNull("takasDegeri")&&!n.hasNonNull("gunlukUcret")){editListing(n);return;}call("PATCH",base+"/durum",Map.of("aktif",!state.equals("AKTIF")),r->detail(n.path("id").asInt(),returnTo));}),btn("Fotoğraf ekle",()->upload(base+"/fotograflar",false,Map.of(),()->detail(n.path("id").asInt(),returnTo))));
        body.getChildren().add(actions);for(JsonNode f:n.path("fotograflar")){long fid=f.path("id").asLong();body.getChildren().add(btn("Fotoğraf #"+fid+" sil",()->call("DELETE",base+"/fotograflar/"+fid,null,r->detail(n.path("id").asInt(),returnTo))));}
    }
    private HBox kpMini;
    private void kpClickable(HBox item,String name,Runnable action){
        item.setFocusTraversable(true);
        item.setAccessibleRole(javafx.scene.AccessibleRole.BUTTON);
        item.setAccessibleText(name);
        item.setCursor(javafx.scene.Cursor.HAND);
        item.setOnMouseClicked(e->{if(e.getButton()==javafx.scene.input.MouseButton.PRIMARY)action.run();});
        item.setOnKeyPressed(e->{if(e.getCode()==javafx.scene.input.KeyCode.ENTER||e.getCode()==javafx.scene.input.KeyCode.SPACE){e.consume();action.run();}});
    }
    private int kpGeneration;
    private StackPane kpFace(String initials,int size){
        StackPane box=new StackPane(title(initials,"kp-initial"));
        box.setMinSize(size,size);box.setPrefSize(size,size);box.setMaxSize(size,size);
        box.getStyleClass().add("kp-face");
        return box;
    }
    private void kpPhoto(StackPane box,Image photo){
        double w=photo.getWidth(),h=photo.getHeight(),crop=Math.min(w,h),d=box.getPrefWidth()-6;
        if(crop<=0)return;
        ImageView view=new ImageView(photo);
        view.setViewport(new javafx.geometry.Rectangle2D((w-crop)/2,(h-crop)/2,crop,crop));
        view.setFitWidth(d);view.setFitHeight(d);
        view.setClip(new javafx.scene.shape.Circle(d/2,d/2,d/2));
        box.getChildren().setAll(view);
    }
    private String kpFirst(String value){
        return value.isBlank()?"":value.substring(0,1).toUpperCase(java.util.Locale.forLanguageTag("tr"));
    }
    private void kpIdentity(JsonNode n,StackPane large){
        int ticket=++kpGeneration,session=sessionVersion;
        String name=n.path("ad").asText("").trim();
        if(name.isBlank())name=username;
        var small=kpFace(kpFirst(name)+kpFirst(n.path("soyad").asText("").trim()),42);
        var p=n.path("profil");
        Label who=title(name,"kp-who");who.setWrapText(false);who.setMinWidth(0);
        Label score=title("☆ "+p.path("guvenPuani").asText("—")+" güven puanı","kp-score");
        VBox words=new VBox(3,who,score);words.setMinWidth(0);HBox.setHgrow(words,Priority.ALWAYS);
        kpMini.getChildren().setAll(small,words,title("›","kp-arrow"));
        kpMini.setAccessibleText(name+" profilini aç");
        if(p.path("profilFotografi").asText("").isBlank())return;
        String access=token,path="/api/profiller/"+userId+"/fotograf";
        workers.execute(()->{
            try{
                Image img=new Image(new ByteArrayInputStream(send("GET",path,null,access).body()),420,420,true,true);
                if(!img.isError())Platform.runLater(()->{
                    if(session!=sessionVersion||ticket!=kpGeneration)return;
                    kpPhoto(small,img);if(large!=null)kpPhoto(large,img);
                });
            }catch(Exception ignored){ /* Initials remain visible. */ }
        });
    }
    private void kpSidebar(VBox nav,int index){
        Label pending=new Label(username);pending.setMnemonicParsing(false);kpMini=new HBox(8,pending);kpMini.getStyleClass().add("kp-mini");
        kpMini.setAlignment(Pos.CENTER_LEFT);kpMini.setMaxWidth(Double.MAX_VALUE);kpMini.setMinWidth(0);
        kpClickable(kpMini,"Profilim",this::profile);nav.getChildren().set(index,kpMini);
        int session=sessionVersion,ticket=++kpGeneration;String access=token;
        workers.execute(()->{try{
            JsonNode n=request("GET","/api/profilim",null,access);
            Platform.runLater(()->{if(session==sessionVersion&&ticket==kpGeneration)kpIdentity(n,null);});
        }catch(Exception ignored){ /* Username remains available. */ }});
    }
    private HBox kpCount(String name,String path,String drawing,Runnable action){
        var icon=kdDayIcon(drawing);
        Label count=title("…","kp-count");
        HBox row=new HBox(12,icon,title(name,"kp-caption"),count);
        row.setAlignment(Pos.CENTER);
        row.getStyleClass().add("kp-tile");row.setMinWidth(0);row.setPrefWidth(1);
        row.setMinHeight(64);HBox.setHgrow(row,Priority.ALWAYS);kpClickable(row,name,action);
        String access=token;int view=version,session=sessionVersion;
        workers.execute(()->{
            String result="—";
            try {JsonNode rows=request("GET",path,null,access);if(rows.isArray()){int countTotal=rows.size();if(path.equals("/api/favorilerim/ilanlar"))countTotal+=request("GET","/api/favorilerim/reels",null,access).size();result=Integer.toString(countTotal);}}
            catch(Exception ignored){}
            String value=result;
            Platform.runLater(()->{if(session==sessionVersion&&view==version){count.setText(value);row.setAccessibleText(name+" "+value);}});
        });
        return row;
    }
    private VBox kpGauge(JsonNode p){
        javafx.scene.canvas.Canvas chart=new javafx.scene.canvas.Canvas(100,100);
        var pen=chart.getGraphicsContext2D();
        pen.setLineWidth(8);pen.setStroke(javafx.scene.paint.Color.web("#80535D"));
        pen.strokeOval(8,8,84,84);pen.setStroke(javafx.scene.paint.Color.web("#FAD077"));
        pen.setLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
        pen.strokeArc(8,8,84,84,90,-3.6*Math.min(100,Math.max(0,p.path("guvenPuani").asInt())),javafx.scene.shape.ArcType.OPEN);
        VBox gauge=new VBox(7,new StackPane(chart,title(p.path("guvenPuani").asText("—"),"kp-value")),title("Güven puanı","kp-detail"));
        gauge.setAlignment(Pos.CENTER);gauge.setMinWidth(108);return gauge;
    }
    private void profile(){
        reset("Profilim","Kişisel bilgilerini ve görünürlüğünü düzenle.");
        var heading=body.getChildren().remove(0);
        Button mode=new Button();mode.getStyleClass().add("kn-toggle");kdThemeLabel(mode);
        mode.setOnAction(e->{if(!root.getStyleClass().remove("kn-night"))root.getStyleClass().add("kn-night");kdThemeLabel(mode);});
        Region spacer=new Region();HBox.setHgrow(spacer,Priority.ALWAYS);
        HBox top=new HBox(12,heading,spacer,mode);top.setAlignment(Pos.CENTER_LEFT);
        body.getChildren().add(0,top);
        call("GET","/api/profilim",null,n->{
            JsonNode p=n.path("profil");
            String first=n.path("ad").asText(""),last=n.path("soyad").asText("");
            StackPane face=kpFace(kpFirst(first)+kpFirst(last),120);
            kpIdentity(n,face);
            boolean hasPhoto=!p.path("profilFotografi").asText("").isBlank();
            Button change=btn(hasPhoto?"Fotoğrafı değiştir":"Fotoğraf yükle",()->upload("/api/profilim/fotograf",false,Map.of(),this::profile));
            Button remove=btn("Kaldır",()->call("DELETE","/api/profilim/fotograf",null,r->profile()));
            remove.setDisable(!hasPhoto);
            VBox info=new VBox(6,title((first+" "+last).trim(),"kp-name"),title("@"+username,"kp-detail"),
                title(n.path("fakulte").asText("")+" • "+n.path("bolum").asText(""),"kp-detail"),new HBox(8,change,remove));
            HBox.setHgrow(info,Priority.ALWAYS);info.setMinWidth(0);
            HBox hero=new HBox(24,face,info,kpGauge(p));hero.setMinHeight(190);hero.setAlignment(Pos.CENTER_LEFT);hero.getStyleClass().add("kp-hero");
            HBox counts=new HBox(14,
                kpCount("İlanlarım","/api/ilanlarim","M10 5 C10 -2 20 1 14 7 L12 9 L12 11 L1 19 L23 19 L12 11",()->collection("Dolabım","/api/ilanlarim")),
                kpCount("Favorilerim","/api/favorilerim/ilanlar","M12 21 L3 12 C-4 3 7 -1 12 6 C17 -1 28 3 21 12 Z",()->collection("Favorilerim","/api/favorilerim/ilanlar")),
                kpCount("Takaslarım","/api/takas/teklifler","M1 6 H22 L17 1 M22 16 H1 L6 21",this::swaps));
            TextArea bio=area(p,"biyografi","Kendinden bahset");bio.setPrefRowCount(2);bio.setMaxWidth(Double.MAX_VALUE);
            Label limit=title(bio.getLength()+"/200","kp-limit");
            bio.textProperty().addListener((o,before,after)->limit.setText(after.length()+"/200"));
            limit.setMaxWidth(Double.MAX_VALUE);limit.setAlignment(Pos.CENTER_RIGHT);
            TextField height=field(n,"boyCm","165"),weight=field(n,"kiloKg","55");
            VBox left=new VBox(6,title("Boy (cm)","kp-caption"),height),right=new VBox(6,title("Kilo (kg)","kp-caption"),weight);
            for(VBox col:new VBox[]{left,right}){col.setPrefWidth(1);col.setMinWidth(0);HBox.setHgrow(col,Priority.ALWAYS);}
            ToggleButton hidden=new ToggleButton("Favorilerimi gizle");hidden.setSelected(truth(n.path("favorilerGizli")));
            hidden.getStyleClass().add("kp-toggle");hidden.setGraphicTextGap(10);
            Region knob=new Region();knob.setMinSize(14,14);knob.setMaxSize(14,14);knob.getStyleClass().add("kp-knob");
            StackPane rail=new StackPane(knob);rail.getStyleClass().add("kp-rail");rail.setMinSize(38,20);rail.setMaxSize(38,20);
            rail.setAlignment(hidden.isSelected()?Pos.CENTER_RIGHT:Pos.CENTER_LEFT);
            hidden.selectedProperty().addListener((o,was,on)->rail.setAlignment(on?Pos.CENTER_RIGHT:Pos.CENTER_LEFT));
            hidden.setGraphic(rail);
            Button save=btn("Profili kaydet",()->{
                try{
                    if(bio.getLength()>200){note("Biyografi en fazla 200 karakter olabilir.");return;}
                    Map<String,Object> data=new java.util.LinkedHashMap<>();
                    data.put("biyografi",bio.getText());data.put("boyCm",integer(height));data.put("kiloKg",decimal(weight));data.put("favorilerGizli",hidden.isSelected());
                    call("PUT","/api/profilim",data,r->note("Profil kaydedildi."));
                }catch(IllegalArgumentException ex){note("Boy ve kilo sayısal olmalı.");}
            });
            save.getStyleClass().add("kp-save");
            Region gap=new Region();HBox.setHgrow(gap,Priority.ALWAYS);
            HBox bottom=new HBox(10,hidden,gap,save);bottom.setAlignment(Pos.CENTER_LEFT);
            VBox formBox=new VBox(10,title("Profil bilgileri","kp-section"),title("Biyografi","kp-caption"),bio,limit,new HBox(16,left,right),bottom);
            formBox.getStyleClass().add("kp-form");
            VBox pageBox=new VBox(16,hero,counts,formBox);
            pageBox.setMinHeight(Region.USE_PREF_SIZE);
            body.getChildren().add(pageBox);
            body.requestLayout();root.requestLayout();
        });
    }

    private void swapOffer(int desired,Runnable returnTo){reset("Takas teklif et","Kendi aktif takas ilanlarından birini seç.");body.getChildren().add(btn("← Geri",returnTo));call("GET","/api/ilanlarim",null,r->{ComboBox<Choice> own=new ComboBox<>();for(JsonNode n:r)if(n.hasNonNull("takasDegeri")&&n.path("ilanDurumu").asText().equals("AKTIF")&&!truth(n.path("adminGizlendi")))own.getItems().add(new Choice(n.path("id").asText(),n.path("baslik").asText()));own.getSelectionModel().selectFirst();TextArea msg=new TextArea();msg.setPromptText("Mesaj (isteğe bağlı)");msg.setPrefRowCount(2);body.getChildren().addAll(own,msg,btn("Teklif gönder",()->{if(own.getValue()==null){note("Önce takasa açık bir ilan oluştur.");return;}call("POST","/api/takas/teklifler",Map.of("verenIlanId",Integer.valueOf(own.getValue().id()),"isteyenIlanId",desired,"mesaj",msg.getText()),x->swaps());}));});}
    private Label kdSwapText(String text,String style) {
        Label label=new Label(text);
        label.getStyleClass().add(style);
        label.setWrapText(true);
        return label;
    }
    private StackPane kdSwapIcon() {
        var shape=new javafx.scene.shape.SVGPath();
        shape.setContent("M3 13 H44 L34 3 M44 33 H3 L13 43");
        shape.setStrokeLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
        shape.setStrokeLineJoin(javafx.scene.shape.StrokeLineJoin.ROUND);
        shape.getStyleClass().add("ks-arrows");
        StackPane box=new StackPane(shape);
        box.setMinSize(78,78);box.setMaxSize(78,78);
        box.getStyleClass().add("ks-round");
        return box;
    }
    private void kdSwapBrowse() {
        for(var option:type.getItems()) {
            if("TAKAS".equals(option.id())) {
                search.clear(); category.getSelectionModel().selectFirst();
                type.getSelectionModel().select(option);
                home(true);return;
            }
        }
        note("Takas filtresi bulunamad\u0131.");
    }
    private void swaps(){kdSwapLoad(0);}
    private void kdSwapLoad(int tab) {
        reset("Takas tekliflerim","Teklifler y\u00fckleniyor...");
        call("GET","/api/takas/teklifler",null,r->kdSwapList(r,tab));
    }
    private VBox kdSwapProduct(String caption,String name,int listing,int tab) {
        VBox box=new VBox(7,kdSwapText(caption,"ks-caption"),kdSwapText(name,"ks-product"));
        box.getStyleClass().add("ks-item");box.setMinWidth(0);box.setPrefWidth(320);
        HBox.setHgrow(box,Priority.ALWAYS);
        if(listing>0) {
            Button open=btn("\u0130lan\u0131 incele",()->detail(listing,()->kdSwapLoad(tab)));
            open.getStyleClass().add("ks-link");box.getChildren().add(open);
        }
        return box;
    }
    private void kdSwapList(JsonNode r,int tab) {
        if(!r.isArray()){
            body.getChildren().setAll(kdSwapText("Teklifler al\u0131namad\u0131.","m-heading"),btn("Tekrar dene",()->kdSwapLoad(tab)));
            return;
        }
        int received=0,pending=0,accepted=0,rejected=0;
        for(JsonNode row:r) {
            if(row.path("teklifAlanId").asInt()==userId)received++;
            switch(row.path("durum").asText()){
                case "BEKLIYOR" -> pending++;
                case "KABUL_EDILDI" -> accepted++;
                case "REDDEDILDI" -> rejected++;
            }
        }
        Label heading=kdSwapText("Takas tekliflerim","ks-heading");
        Region gap=new Region();HBox.setHgrow(gap,Priority.ALWAYS);
        Button refresh=btn("Yenile",()->kdSwapLoad(tab));refresh.getStyleClass().add("ks-refresh");
        HBox top=new HBox(12,heading,gap,refresh);top.setAlignment(Pos.CENTER_LEFT);
        FlowPane counts=new FlowPane(10,8);
        counts.getChildren().addAll(kdSwapText("Bekleyen   "+pending,"ks-wait"),
            kdSwapText("Kabul edilen   "+accepted,"ks-yes"),kdSwapText("Reddedilen   "+rejected,"ks-no"));
        VBox hero=new VBox(15,top,counts);hero.getStyleClass().add("ks-hero");
        if(r.size()>=100)hero.getChildren().add(kdSwapText("Son 100 teklif g\u00f6steriliyor.","ks-limit"));
        FlowPane tabs=new FlowPane(10,8);
        String[] names={"T\u00fcm\u00fc ("+r.size()+")","Gelen ("+received+")","G\u00f6nderilen ("+(r.size()-received)+")"};
        for(int k=0;k<3;k++){
            int chosen=k;
            Button b=btn(names[k],()->kdSwapList(r,chosen));
            b.getStyleClass().add(k==tab?"ks-picked":"ks-tab");
            tabs.getChildren().add(b);
        }
        body.getChildren().setAll(hero,tabs);
        if(root.getCenter() instanceof ScrollPane sc)sc.setVvalue(0);
        int shown=0;
        for(JsonNode n:r) {
            long id=n.path("id").asLong();
            String state=n.path("durum").asText();
            boolean incoming=n.path("teklifAlanId").asInt()==userId;
            if((tab==1&&!incoming)||(tab==2&&incoming))continue;
            shown++;
            String display=switch(state){
                case "BEKLIYOR" -> "Bekliyor";
                case "KABUL_EDILDI" -> "Kabul edildi";
                case "REDDEDILDI" -> "Reddedildi";
                case "IPTAL_EDILDI" -> "\u0130ptal edildi";
                case "SURESI_DOLDU" -> "S\u00fcresi doldu";
                default -> state.replace('_',' ');
            };
            VBox mine=kdSwapProduct("Senin ilan\u0131n",
                n.path(incoming?"isteyenBaslik":"verenBaslik").asText(),
                n.path(incoming?"isteyenIlanId":"verenIlanId").asInt(),tab);
            VBox theirs=kdSwapProduct("Kar\u015f\u0131 taraf\u0131n ilan\u0131",
                n.path(incoming?"verenBaslik":"isteyenBaslik").asText(),
                n.path(incoming?"verenIlanId":"isteyenIlanId").asInt(),tab);
            HBox pair=new HBox(14,mine,kdSwapText("\u2194","ks-pair"),theirs);pair.setAlignment(Pos.CENTER);
            VBox card=new VBox(13,kdSwapText((incoming?"Gelen teklif":"G\u00f6nderilen teklif")+"  #"+id+"   \u00b7   "+display,"ks-title"),pair);
            card.getStyleClass().addAll("m-card","ks-offer");
            String msg=n.path("mesaj").asText("").trim();
            if(!msg.isBlank())card.getChildren().add(kdSwapText(msg,"ks-message"));
            FlowPane actions=new FlowPane(8,8);String base="/api/takas/teklifler/"+id;if(state.equals("BEKLIYOR")){if(incoming)actions.getChildren().addAll(btn("Kabul et",()->call("POST",base+"/kabul",null,x->kdSwapLoad(tab))),btn("Reddet",()->call("POST",base+"/reddet",null,x->kdSwapLoad(tab))));else actions.getChildren().add(btn("İptal et",()->call("POST",base+"/iptal",null,x->kdSwapLoad(tab))));}if(n.hasNonNull("islemId")){card.getChildren().add(new Label("İşlem: "+n.path("islemDurumu").asText()));if(n.path("islemDurumu").asText().equals("TESLIMAT_BEKLIYOR")&&!truth(n.path("benimOnayim")))actions.getChildren().add(btn("Ürünü teslim aldım",()->{Alert confirm=new Alert(Alert.AlertType.CONFIRMATION,"Ürünü gerçekten teslim aldın mı?",ButtonType.YES,ButtonType.NO);if(confirm.showAndWait().orElse(ButtonType.NO)==ButtonType.YES)call("POST","/api/takas/islemler/"+n.path("islemId").asLong()+"/onay",null,x->kdSwapLoad(tab));}));}
            if(!actions.getChildren().isEmpty())card.getChildren().add(actions);
            body.getChildren().add(card);
        }
        if(shown==0){
            String empty=r.isEmpty()?"Hen\u00fcz takas teklifin yok":tab==1?"Hen\u00fcz gelen teklif yok":"Hen\u00fcz teklif g\u00f6ndermedin";
            Label hint=kdSwapText("Takasa a\u00e7\u0131k bir ilan se\u00e7 ve kendi dolab\u0131ndan bir par\u00e7a \u00f6ner.","ks-message");
            hint.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
            VBox panel=new VBox(16,kdSwapIcon(),kdSwapText(empty,"ks-empty-title"),hint,
                btn("Takasa a\u00e7\u0131k ilanlar\u0131 ke\u015ffet",this::kdSwapBrowse));
            panel.setAlignment(Pos.CENTER);panel.getStyleClass().add("ks-empty");
            panel.setMinHeight(320);
            body.getChildren().add(panel);
        }
    }
    private javafx.scene.media.MediaPlayer player;
    private java.nio.file.Path playingFile;
    private void reels(boolean favorites,int pageNo){if(favorites){kfAll();return;}
        reset(favorites?"Favorilerim":"Keşfet / Reels","Kampüsten kısa kombin videoları");
        HBox toolbar=new HBox(10,
            btn("＋ Video paylaş",this::newReel),
            btn(favorites?"Tüm Reels videoları":"Favori videolarım",()->reels(!favorites,0))
        );toolbar.getStyleClass().add("m-reel-toolbar");body.getChildren().add(toolbar);
        call("GET",favorites?"/api/favorilerim/reels":"/api/kesfet?sayfa="+pageNo,null,r->{
            if(!r.isArray()||r.isEmpty()){
                VBox empty=new VBox(10,title("Henüz video yok","m-section"),title("İlk kombin videosunu paylaş ve kampüsünle buluş.","m-muted"),btn("İlk videonu yükle",this::newReel));
                empty.getStyleClass().add("m-empty");empty.setAlignment(Pos.CENTER);empty.setMinHeight(220);body.getChildren().add(empty);return;
            }
            FlowPane grid=new FlowPane(18,18);grid.setPrefWrapLength(880);body.getChildren().add(grid);
            for(JsonNode n:r){
                VBox card=new VBox(11);card.getStyleClass().add("m-reel-card");card.setPrefWidth(260);card.setMaxWidth(260);
                StackPane cover=new StackPane();cover.getStyleClass().add("m-reel-cover");cover.setPrefSize(232,260);cover.setMinSize(232,260);cover.setMaxSize(232,260);
                Label brand=title("KAMPÜS\nREELS","m-reel-mark");Label play=title("▶","m-reel-play");Label duration=title(n.path("sureSaniye").asText("—")+" sn","m-reel-duration");
                cover.getChildren().addAll(brand,play,duration);StackPane.setAlignment(brand,Pos.TOP_LEFT);StackPane.setAlignment(play,Pos.CENTER);StackPane.setAlignment(duration,Pos.BOTTOM_RIGHT);
                Label author=title("@"+n.path("kullaniciAdi").asText("öğrenci"),"m-section");
                Label caption=title(n.path("aciklama").asText("Kampüsten yeni kombin"),"m-muted");caption.setMaxHeight(48);
                Label meta=title(n.path("goruntulenme").asText("0")+" görüntülenme  ·  Kampüs stili","m-reel-meta");
                card.getChildren().addAll(cover,author,caption,meta,btn("Videoyu izle  →",()->reelDetail(n,()->reels(favorites,pageNo))));grid.getChildren().add(card);
            }
            if(!favorites){Button prev=btn("← Önceki",()->reels(false,pageNo-1)),next=btn("Sonraki →",()->reels(false,pageNo+1));prev.setDisable(pageNo==0);next.setDisable(r.size()<20);HBox pager=new HBox(12,prev,new Label("Sayfa "+(pageNo+1)),next);pager.setAlignment(Pos.CENTER);body.getChildren().add(pager);}
        });
    }
    private void newReel(){
        reset("Reels paylaş","5–60 saniyelik, en fazla 100 MB MP4.");body.getChildren().add(btn("← Keşfet",()->reels(false,0)));
        call("GET","/api/ilanlarim",null,r->{ComboBox<Choice> listing=new ComboBox<>();listing.getItems().add(new Choice("","Bağımsız video paylaş"));for(JsonNode n:r)if(n.path("ilanDurumu").asText().equals("AKTIF")&&!truth(n.path("adminGizlendi")))listing.getItems().add(new Choice(n.path("id").asText(),n.path("baslik").asText()));listing.getSelectionModel().selectFirst();TextArea desc=new TextArea();desc.setPromptText("Kombinini anlat… (en fazla 500 karakter)");desc.setPrefRowCount(3);desc.setWrapText(true);VBox form=new VBox(12,title("Yeni Reels videosu","m-section"),listing,desc,btn("MP4 seç ve yükle",()->{Map<String,String> fields=new java.util.LinkedHashMap<>();fields.put("aciklama",desc.getText());if(listing.getValue()!=null&&!listing.getValue().id().isEmpty())fields.put("ilanId",listing.getValue().id());kdReelsSend(fields,()->reels(false,0));}));form.getStyleClass().add("m-card");form.setMaxWidth(680);body.getChildren().add(form);});
    }
    private void reelDetail(JsonNode n,Runnable returnTo){
        reset("Kampüs Reels","Kombinleri keşfet, ilhamını paylaş.");int id=n.path("id").asInt();String base="/api/reels/"+id;
        Button backButton=btn("← Keşfet'e dön",returnTo);backButton.getStyleClass().add("m-secondary-button");
        StackPane video=new StackPane(new Label("Video yükleniyor…"));video.setPrefSize(360,640);video.setMinSize(320,568);video.setMaxSize(420,640);video.getStyleClass().add("m-reel-video");
        VBox playerColumn=new VBox(10,video);playerColumn.setAlignment(Pos.TOP_CENTER);playerColumn.setMinWidth(330);playerColumn.setPrefWidth(390);
        VBox info=new VBox(14);info.getStyleClass().add("m-reel-info");info.setPrefWidth(500);info.setMaxWidth(560);
        info.getChildren().addAll(title("KAMPÜS REELS","m-eyebrow"),title("@"+n.path("kullaniciAdi").asText("öğrenci"),"m-section"));
        Label caption=title(n.path("aciklama").asText("Kampüsten yeni kombin"),"m-reel-caption");caption.setWrapText(true);
        Label meta=title(n.path("sureSaniye").asText("—")+" saniye  ·  "+n.path("goruntulenme").asText("0")+" görüntülenme","m-reel-meta");
        FlowPane actions=new FlowPane(8,8);actions.getStyleClass().add("m-reel-actions");
        actions.getChildren().addAll(btn("▶ Oynat",()->{if(player!=null)player.play();}),btn("Ⅱ Duraklat",()->{if(player!=null)player.pause();}));
        Button favorite=btn("Favoriler kontrol ediliyor…",()->{});favorite.setDisable(true);actions.getChildren().add(favorite);
        if(n.path("kullaniciId").asInt()==userId)actions.getChildren().add(btn("Videoyu yayından kaldır",()->call("DELETE",base,null,r->returnTo.run())));
        VBox productInfo=new VBox(8);productInfo.getStyleClass().add("m-reel-product");
        if(n.hasNonNull("ilanId")){
            int listingId=n.path("ilanId").asInt();
            productInfo.getChildren().addAll(title("VİDEODAKİ ÜRÜN","m-eyebrow"),title("Ürün bilgileri yükleniyor…","m-muted"));
            call("GET","/api/ilanlar/"+listingId,null,product->{productInfo.getChildren().setAll(title("VİDEODAKİ ÜRÜN","m-eyebrow"),title(product.path("baslik").asText("Ürün"),"m-section"),title(price(product),"m-price"),title(product.path("kategori").asText("")+" · Beden: "+product.path("beden").asText("—"),"m-muted"),btn("Ürün ilanını aç →",()->detail(listingId,()->reelDetail(n,returnTo))));});
        } else productInfo.getChildren().add(title("Bağımsız kombin videosu","m-muted"));
        VBox comments=new VBox(8);comments.getStyleClass().add("m-comments");
        info.getChildren().addAll(caption,meta,actions,productInfo,title("Yorumlar","m-section"),comments);
        loadComments(base,comments);
        if(truth(n.path("yorumlarAcik"))){TextField msg=new TextField();msg.setPromptText("Yorumunu yaz…");Button send=btn("Gönder",()->{if(msg.getText().isBlank()||msg.getText().length()>500){note("1–500 karakterlik yorum gir.");return;}call("POST",base+"/yorumlar",Map.of("yorum",msg.getText()),r->{msg.clear();loadComments(base,comments);});});HBox composer=new HBox(8,msg,send);HBox.setHgrow(msg,Priority.ALWAYS);info.getChildren().add(composer);}
        HBox layout=new HBox(24,playerColumn,info);layout.getStyleClass().add("m-reel-layout");layout.setAlignment(Pos.TOP_CENTER);HBox.setHgrow(info,Priority.ALWAYS);
        body.getChildren().addAll(backButton,layout);
        final boolean[] saved={false};
        call("GET","/api/favorilerim/reels",null,rows->{if(rows.isArray())for(JsonNode item:rows)if(item.path("id").asInt()==id){saved[0]=true;break;}favorite.setText(saved[0]?"♥ Favoriden çıkar":"♡ Favoriye ekle");favorite.setDisable(false);favorite.setOnAction(e->call(saved[0]?"DELETE":"POST",base+"/favori",null,x->{saved[0]=!saved[0];favorite.setText(saved[0]?"♥ Favoriden çıkar":"♡ Favoriye ekle");note(saved[0]?"Video favorilere eklendi.":"Video favorilerden çıkarıldı.");}));});
        loadVideo(base,video);
    }
    private void clearVideo(){rvDispose();krCancel();if(player!=null){player.dispose();player=null;}if(playingFile!=null){try{java.nio.file.Files.deleteIfExists(playingFile);}catch(java.io.IOException ignored){playingFile.toFile().deleteOnExit();}playingFile=null;}}
    private void loadVideo(String base,StackPane view){String access=token;int v=version,s=sessionVersion;workers.execute(()->{java.nio.file.Path file=null;try{byte[] bytes=send("GET",base+"/video",null,access).body();file=java.nio.file.Files.createTempFile("kampus-reel-",".mp4");file.toFile().deleteOnExit();java.nio.file.Files.write(file,bytes);final java.nio.file.Path local=file;Platform.runLater(()->{if(v!=version||s!=sessionVersion){try{java.nio.file.Files.deleteIfExists(local);}catch(java.io.IOException ignored){}return;}try{playingFile=local;player=new javafx.scene.media.MediaPlayer(new javafx.scene.media.Media(local.toUri().toString()));javafx.scene.media.MediaView mv=new javafx.scene.media.MediaView(player);mv.setFitWidth(360);mv.setFitHeight(640);mv.setPreserveRatio(true);view.getChildren().setAll(mv);player.setCycleCount(javafx.scene.media.MediaPlayer.INDEFINITE);player.setOnError(()->{if(v==version&&s==sessionVersion&&player!=null&&player.getError()!=null)note("Video oynatılamadı: "+player.getError().getMessage());});player.setOnReady(()->{if(v==version&&s==sessionVersion){player.play();call("POST",base+"/goruntule",null,r->{});}});}catch(Exception ex){clearVideo();view.getChildren().setAll(new Label("Video oynatılamadı: "+ex.getMessage()));}});}catch(Exception ex){if(file!=null)try{java.nio.file.Files.deleteIfExists(file);}catch(java.io.IOException ignored){}Platform.runLater(()->{if(v==version&&s==sessionVersion)view.getChildren().setAll(new Label("Video yüklenemedi: "+ex.getMessage()));});}});}
    private void upload(String path,boolean video,Map<String,String> fields,Runnable done){javafx.stage.FileChooser chooser=new javafx.stage.FileChooser();chooser.setTitle(video?"MP4 video seç":"Fotoğraf seç");chooser.getExtensionFilters().add(video?new javafx.stage.FileChooser.ExtensionFilter("MP4 video","*.mp4"):new javafx.stage.FileChooser.ExtensionFilter("JPEG / PNG","*.jpg","*.jpeg","*.png"));java.io.File file=chooser.showOpenDialog(root.getScene().getWindow());if(file==null)return;long limit=video?100_000_000L:5_000_000L;if(file.length()==0||file.length()>limit){note("Dosya boş veya boyut sınırını aşıyor.");return;}String access=token;int v=version,s=sessionVersion;note("Dosya yükleniyor…");workers.execute(()->{try{String boundary="Kampus"+java.util.UUID.randomUUID();java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();for(var entry:fields.entrySet())out.write(("--"+boundary+"\r\nContent-Disposition: form-data; name=\""+entry.getKey()+"\"\r\n\r\n"+entry.getValue()+"\r\n").getBytes(StandardCharsets.UTF_8));String lower=file.getName().toLowerCase(java.util.Locale.ROOT),mime=video?"video/mp4":lower.endsWith(".png")?"image/png":"image/jpeg",filename=video?"video.mp4":lower.endsWith(".png")?"photo.png":"photo.jpg";out.write(("--"+boundary+"\r\nContent-Disposition: form-data; name=\"dosya\"; filename=\""+filename+"\"\r\nContent-Type: "+mime+"\r\n\r\n").getBytes(StandardCharsets.UTF_8));java.nio.file.Files.copy(file.toPath(),out);out.write(("\r\n--"+boundary+"--\r\n").getBytes(StandardCharsets.UTF_8));var req=HttpRequest.newBuilder(URI.create("http://127.0.0.1:8080"+path)).timeout(Duration.ofSeconds(90)).header("Authorization","Bearer "+access).header("Content-Type","multipart/form-data; boundary="+boundary).POST(HttpRequest.BodyPublishers.ofByteArray(out.toByteArray())).build();var res=http.send(req,HttpResponse.BodyHandlers.ofString());if(res.statusCode()<200||res.statusCode()>=300)throw new IllegalStateException("HTTP "+res.statusCode()+" — Dosya yüklenemedi. Boyut ve biçimi kontrol et.");Platform.runLater(()->{if(v==version&&s==sessionVersion){done.run();note("Dosya yüklendi.");}});}catch(Exception ex){Platform.runLater(()->{if(v==version&&s==sessionVersion)note(ex.getMessage());});}});}

    private void reset(String heading,String sub){clearVideo();version++;body.getChildren().setAll(title(heading,"m-heading"),title(sub,"m-muted"));body.setAlignment(Pos.TOP_LEFT);if(root.getCenter() instanceof ScrollPane sc)sc.setVvalue(0);note("");}
    private Label title(String value,String css){Label l=new Label(value);l.getStyleClass().add(css);l.setWrapText(true);return l;}
    private Button btn(String name,Runnable action){Button b=new Button(name);b.setMinWidth(Region.USE_PREF_SIZE);b.setOnAction(e->action.run());kdVitrinButton(b); return b;}
    private void note(String text){status.setText(text);}
    private void call(String method,String path,Object data,Consumer<JsonNode> done){
        final int view=version,session=sessionVersion;final String access=token;note("Sunucuya bağlanılıyor…");
        workers.execute(()->{try{JsonNode result=request(method,path,data,access);Platform.runLater(()->{if(view==version&&session==sessionVersion){note("");done.accept(result);krConnect(path,result);}});}catch(Exception e){Platform.runLater(()->{if(view==version&&session==sessionVersion)note(e.getMessage());});}});
    }
    private JsonNode request(String method,String path,Object body,String access)throws Exception{byte[] bytes=send(method,path,body,access).body();return bytes.length==0?json.createObjectNode():json.readTree(bytes);}
    private HttpResponse<byte[]> send(String method,String path,Object data,String access)throws Exception{
        var b=HttpRequest.newBuilder(URI.create("http://127.0.0.1:8080"+path)).timeout(Duration.ofSeconds(15));if(access!=null)b.header("Authorization","Bearer "+access);if(data!=null)b.header("Content-Type","application/json");b.method(method,data==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(json.writeValueAsString(data)));var r=http.send(b.build(),HttpResponse.BodyHandlers.ofByteArray());if(r.statusCode()<200||r.statusCode()>=300){String message="";try{JsonNode error=json.readTree(r.body());message=error.path("mesaj").asText(error.path("message").asText(""));}catch(Exception ignored){}throw new IllegalStateException("HTTP "+r.statusCode()+(message.isBlank()?"":" — "+message));}return r;
    }
    private void kdReelsSend(Map<String,String> fields,Runnable done){
        var owner=root.getScene().getWindow();
        var chooser=new javafx.stage.FileChooser();
        chooser.setTitle("Reels için MP4 seç");
        chooser.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("MP4 video","*.mp4","*.MP4"));
        var file=chooser.showOpenDialog(owner);
        if(file==null)return;
        var box=new Alert(Alert.AlertType.INFORMATION);
        box.initOwner(owner);
        box.setTitle("Kampüs Dolabı · Reels");
        box.setHeaderText("Video yükleniyor…");
        String info=file.getName()+" · "+String.format(java.util.Locale.ROOT,"%.2f MB",file.length()/1000000.0);
        box.setContentText(info);
        box.getDialogPane().setPrefWidth(480);
        box.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        var ok=box.getDialogPane().lookupButton(ButtonType.OK);
        if(!file.isFile()||!file.canRead()||file.length()==0||file.length()>100_000_000L||fields.getOrDefault("aciklama","").length()>500){
            box.setHeaderText("Video gönderilmedi");
            box.setContentText(info+"\n"+(fields.getOrDefault("aciklama","").length()>500?"Açıklamayı 500 karaktere kısalt.":file.length()>100_000_000L?"Video 100.000.000 baytı aşıyor. Videoyu kısalt veya sıkıştır.":"Dosya boş veya okunamıyor. Yerel bir MP4 seç."));
            box.show();return;
        }
        int session=sessionVersion,view=version;
        String access=token;
        ok.setDisable(true);box.setOnCloseRequest(e->{if(ok.isDisabled())e.consume();});
        box.show();
        workers.execute(()->{
            boolean success=false;
            String msg;
            try{
                var response=kdReelsPost(file,fields,access);
                int code=response.statusCode();
                JsonNode result=null;
                try{result=json.readTree(response.body());}catch(Exception ignored){}
                long id=result==null?0:result.path("id").asLong();
                if(code>=200&&code<300&&id>0){
                    success=true;msg="Video numarası "+id+". Tamam’a basınca Keşfet yenilenecek.";
                }else{
                    String detail="";
                    if(result!=null)for(String key:new String[]{"mesaj","detail","message","hata"}){
                        String value=result.path(key).asText("").strip();
                        if(!value.isEmpty()&&value.length()<260&&!value.contains("Exception")&&!value.contains("SQL")){detail=value;break;}
                    }
                    String hint=switch(code){
                        case 400 -> "MP4 süresi 5–60 saniye olmalı. Açıklama en fazla 500 karakter olabilir.";
                        case 401 -> "Çıkış yapıp tekrar giriş yap.";
                        case 403 -> "Hesap yetkisini kontrol et. İlan bağlıysa kendi aktif ilanını seç.";
                        case 409 -> "Bir ilana en fazla 3 video eklenebilir.";
                        case 413 -> "Sunucu boyut sınırını kontrol et.";
                        default -> code>=500?"Server terminalindeki son hataya bak.":"Keşfet’i kontrol etmeden tekrar yükleme.";
                    };
                    msg="HTTP "+code+(detail.isBlank()?"":" · "+detail)+"\n"+hint;
                }
            }catch(java.net.http.HttpTimeoutException e){msg="Yanıt zaman aşımına uğradı. Tekrar yüklemeden önce Keşfet’i kontrol et.";}
            catch(java.net.ConnectException e){msg="Sunucuya bağlanılamadı. 8080 portundaki sunucuyu kontrol et.";}
            catch(Exception e){msg="Dosya veya bağlantı hatası ("+e.getClass().getSimpleName()+"). Tekrar denemeden önce Keşfet’i kontrol et.";}
            String message=msg;boolean saved=success;
            Platform.runLater(()->{
                ok.setDisable(false);
                if(session!=sessionVersion||view!=version){box.close();return;}
                box.setHeaderText(saved?"Video paylaşıldı":"Yükleme doğrulanamadı");
                box.setContentText(info+"\n\n"+message);
                box.getDialogPane().getScene().getWindow().sizeToScene();
                if(saved)box.setOnHidden(e->{if(session==sessionVersion&&view==version)done.run();});
            });
        });
    }
    private HttpResponse<String> kdReelsPost(java.io.File file,Map<String,String> fields,String access)throws Exception{
        String boundary="Kampus"+java.util.UUID.randomUUID();
        StringBuilder head=new StringBuilder();
        for(String key:new String[]{"aciklama","ilanId"}){
            String value=fields.get(key);
            if(value!=null&&!value.isBlank())head.append("--"+boundary+"\r\nContent-Disposition: form-data; name=\""+key+"\"\r\nContent-Type: text/plain; charset=UTF-8\r\n\r\n"+value+"\r\n");
        }
        head.append("--"+boundary+"\r\nContent-Disposition: form-data; name=\"dosya\"; filename=\"video.mp4\"\r\nContent-Type: video/mp4\r\n\r\n");
        var payload=HttpRequest.BodyPublishers.concat(HttpRequest.BodyPublishers.ofString(head.toString(),StandardCharsets.UTF_8),
            HttpRequest.BodyPublishers.ofFile(file.toPath()),HttpRequest.BodyPublishers.ofString("\r\n--"+boundary+"--\r\n"));
        var req=HttpRequest.newBuilder(URI.create("http://127.0.0.1:8080/api/reels")).timeout(Duration.ofSeconds(90))
            .header("Authorization","Bearer "+access).header("Content-Type","multipart/form-data; boundary="+boundary)
            .POST(payload).build();
        return http.send(req,HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }
    private final java.util.Map<String,Image> krCache=new java.util.LinkedHashMap<String,Image>(32,0.75f,true){
        protected boolean removeEldestEntry(java.util.Map.Entry<String,Image> e){return size()>32;}
    };
    private final java.util.ArrayDeque<Runnable> krQueue=new java.util.ArrayDeque<>();
    private boolean krBusy;
    private Runnable krStop;
    private void krNext(){
        if(krBusy||krQueue.isEmpty())return;
        krBusy=true;krQueue.removeFirst().run();
    }
    private void krRelease(){krBusy=false;Platform.runLater(this::krNext);}
    private void krClean(java.nio.file.Path file){
        if(file!=null)try{java.nio.file.Files.deleteIfExists(file);}catch(Exception ignored){file.toFile().deleteOnExit();}
    }
    private void krDraw(StackPane cover,Image image){
        ImageView photo=new ImageView(image);
        photo.setPreserveRatio(false);photo.setSmooth(true);
        Runnable fit=()->{
            double w=cover.getWidth(),h=cover.getHeight();
            if(w<1||h<1)return;
            double iw=image.getWidth(),ih=image.getHeight(),scale=Math.max(w/iw,h/ih);
            photo.setViewport(new javafx.geometry.Rectangle2D((iw-w/scale)/2,(ih-h/scale)/2,w/scale,h/scale));
            photo.setFitWidth(w);photo.setFitHeight(h);
            var clip=new javafx.scene.shape.Rectangle(w,h);clip.setArcWidth(26);clip.setArcHeight(26);photo.setClip(clip);
        };
        photo.setManaged(false);photo.setMouseTransparent(true);
        cover.widthProperty().addListener((o,a,b)->fit.run());cover.heightProperty().addListener((o,a,b)->fit.run());
        fit.run();cover.getChildren().add(0,photo);
        for(var node:cover.getChildren()){
            if(node.getStyleClass().contains("m-reel-mark")){node.setManaged(false);node.setVisible(false);}
            if(node.getStyleClass().contains("m-reel-play"))node.setStyle("-fx-background-color:rgba(30,12,18,0.56);-fx-text-fill:white;-fx-background-radius:48;");
        }
    }
    private void krFrame(StackPane cover,String key,java.nio.file.Path file,int v,int s){
        if(v!=version||s!=sessionVersion||cover.getScene()==null){krClean(file);krRelease();return;}
        class Preview {
            javafx.scene.media.MediaPlayer mp;
            javafx.scene.media.MediaView surface;
            final javafx.animation.PauseTransition timeout=new javafx.animation.PauseTransition(javafx.util.Duration.seconds(7));
            final javafx.animation.PauseTransition delay=new javafx.animation.PauseTransition(javafx.util.Duration.millis(550));
            boolean finished;
            void finish(){
                if(finished)return;
                finished=true;krStop=null;timeout.stop();delay.stop();
                if(surface!=null)cover.getChildren().remove(surface);
                try{if(mp!=null)mp.dispose();}finally{krClean(file);krRelease();}
            }
            void start(){
                krStop=this::finish;
                try{
                    var media=new javafx.scene.media.Media(file.toUri().toString());
                    mp=new javafx.scene.media.MediaPlayer(media);mp.setMute(true);mp.setVolume(0);
                    surface=new javafx.scene.media.MediaView(mp);
                    surface.setFitWidth(360);surface.setFitHeight(540);surface.setPreserveRatio(true);
                    surface.setManaged(false);surface.setMouseTransparent(true);
                    surface.setOpacity(0.001);cover.getChildren().add(0,surface);
                    timeout.setOnFinished(e->finish());timeout.play();
                    mp.setOnError(this::finish);media.setOnError(this::finish);
                    delay.setOnFinished(e->{
                        if(finished)return;
                        try{
                            if(v!=version||s!=sessionVersion||cover.getScene()==null)return;
                            surface.setOpacity(1);
                            Image frame=surface.snapshot(null,null);
                            if(frame.getWidth()>5&&frame.getHeight()>5){
                                krCache.put(key,frame);krDraw(cover,frame);
                            }
                        }catch(RuntimeException ex){System.err.println("Reels kapak: "+ex.getClass().getSimpleName());}
                        finally{finish();}
                    });
                    mp.setOnPlaying(()->{if(!finished)delay.playFromStart();});
                    mp.play();
                }catch(RuntimeException ex){finish();}
            }
        }
        new Preview().start();
    }
    private void krLoad(StackPane cover,int id){
        int v=version,s=sessionVersion;String access=token,key=s+"-"+id;
        if(krCache.containsKey(key)){krDraw(cover,krCache.get(key));return;}
        krQueue.addLast(()->{
            if(v!=version||s!=sessionVersion||cover.getScene()==null){krRelease();return;}
            workers.execute(()->{
                java.nio.file.Path temp=null;
                try{
                    temp=java.nio.file.Files.createTempFile("kd-cover-",".mp4");
                    var req=HttpRequest.newBuilder(URI.create("http://127.0.0.1:8080/api/reels/"+id+"/video"))
                        .timeout(Duration.ofSeconds(25)).header("Authorization","Bearer "+access).GET().build();
                    var res=http.send(req,HttpResponse.BodyHandlers.ofFile(temp));
                    if(res.statusCode()!=200)throw new java.io.IOException("HTTP "+res.statusCode());
                    final var local=temp;
                    Platform.runLater(()->krFrame(cover,key,local,v,s));
                }catch(Exception ex){krClean(temp);Platform.runLater(this::krRelease);}
            });
        });
        Platform.runLater(this::krNext);
    }
    private final java.util.Map<StackPane,Integer> krWaiting=new java.util.LinkedHashMap<>();
    private final javafx.animation.Timeline krPoll=new javafx.animation.Timeline(
        new javafx.animation.KeyFrame(javafx.util.Duration.millis(220),e->krVisible()));
    private void krVisible(){
        if(root.getScene()==null||!(root.getCenter() instanceof ScrollPane scroll)){krCancel();return;}
        if(krBusy)return;
        var visible=scroll.localToScene(scroll.getLayoutBounds());
        var it=krWaiting.entrySet().iterator();
        while(it.hasNext()){
            var item=it.next();var cover=item.getKey();
            if(cover.getScene()==null){it.remove();continue;}
            if(visible.intersects(cover.localToScene(cover.getLayoutBounds()))){
                int id=item.getValue();it.remove();krLoad(cover,id);break;
            }
        }
        if(krWaiting.isEmpty())krPoll.stop();
    }
    private void krCancel(){
        krPoll.stop();krWaiting.clear();krQueue.clear();
        if(krStop!=null)krStop.run();
    }
    private void krBind(StackPane cover,int id,Runnable open){
        cover.setCursor(javafx.scene.Cursor.HAND);
        cover.setFocusTraversable(true);
        cover.setAccessibleRole(javafx.scene.AccessibleRole.BUTTON);
        cover.setAccessibleText("Videoyu izle");
        cover.setOnMouseClicked(e->{if(e.getButton()==javafx.scene.input.MouseButton.PRIMARY&&e.getClickCount()==1){e.consume();open.run();}});
        cover.setOnKeyPressed(e->{if(e.getCode()==javafx.scene.input.KeyCode.ENTER||e.getCode()==javafx.scene.input.KeyCode.SPACE){e.consume();open.run();}});
        cover.hoverProperty().addListener((o,was,on)->{cover.setScaleX(on?1.015:1);cover.setScaleY(on?1.015:1);});
        krWaiting.put(cover,id);
        if(krPoll.getStatus()!=javafx.animation.Animation.Status.RUNNING){
            krPoll.setCycleCount(javafx.animation.Animation.INDEFINITE);krPoll.playFromStart();
        }
    }
    private void krScan(javafx.scene.Node node,java.util.List<StackPane> covers,java.util.List<Button> buttons){
        if(node instanceof StackPane p&&p.getStyleClass().contains("m-reel-cover"))covers.add(p);
        else if(node instanceof Button b){
            String name=b.getText()==null?"":b.getText().toLowerCase(java.util.Locale.ROOT).replace("i\u0307","i");
            if(name.contains("izle")||name.contains("videoyu aç"))buttons.add(b);
        }else if(node instanceof Pane p)for(var child:p.getChildren())krScan(child,covers,buttons);
        else if(node instanceof ScrollPane sc)krScan(sc.getContent(),covers,buttons);
    }
    private void krConnect(String path,JsonNode rows){
        if(!(path.startsWith("/api/kesfet")||path.startsWith("/api/favorilerim/reels"))||!rows.isArray()||rows.isEmpty())return;
        var covers=new java.util.ArrayList<StackPane>();var buttons=new java.util.ArrayList<Button>();
        krScan(body,covers,buttons);
        if(covers.size()!=rows.size()||buttons.size()!=rows.size()){note("Kapaklar eşleştirilemedi. İzle düğmesini kullan.");return;}
        for(int i=0;i<rows.size();i++){
            var b=buttons.get(i);
            final int at=i;krBind(covers.get(i),rows.get(i).path("id").asInt(),()->rvBrowse(rows,at,path));
            b.setVisible(false);b.setManaged(false);
        }
    }
    private javafx.scene.media.MediaPlayer rvPlayer;
    private java.nio.file.Path rvFile;
    private void rvDispose(){
        var old=rvPlayer;rvPlayer=null;
        if(old!=null)old.dispose();
        if(rvFile!=null){krClean(rvFile);rvFile=null;}
    }
    private void rvBrowse(JsonNode list,int index,String path){
        int current=0;var match=java.util.regex.Pattern.compile("sayfa=([0-9]+)").matcher(path);
        if(match.find())current=Integer.parseInt(match.group(1));
        final int pageIndex=current;
        rvOpen(list,index,()->reels(path.startsWith("/api/favorilerim"),pageIndex));
    }
    private void rvComments(String base,VBox comments){
        call("GET",base+"/yorumlar",null,rows->{
            comments.getChildren().clear();
            if(rows.isEmpty())comments.getChildren().add(title("Henüz yorum yok.","rv-copy"));
            for(JsonNode c:rows){
                VBox line=new VBox(6,title("@"+c.path("kullaniciAdi").asText(),"rv-author"),title(c.path("yorum").asText(),"rv-copy"));
                line.getStyleClass().add("m-card");
                if(c.path("kullaniciId").asInt()==userId)line.getChildren().add(btn("Yorumumu sil",()->call("DELETE",base+"/yorumlar/"+c.path("id").asInt(),null,x->rvComments(base,comments))));
                comments.getChildren().add(line);
            }
        });
    }
    private String rvTime(double seconds){
        int sec=(int)Math.max(0,seconds);
        return String.format(java.util.Locale.ROOT,"%d:%02d",sec/60,sec%60);
    }
    private void rvOpen(JsonNode list,int index,Runnable returnTo){
        JsonNode n=list.get(index);
        reset("Reels","@"+n.path("kullaniciAdi").asText());
        int view=version,session=sessionVersion;
        String base="/api/reels/"+n.path("id").asInt(),access=token;
        String account="@"+n.path("kullaniciAdi").asText();
        double length=n.path("sureSaniye").asDouble(0);
        Button backButton=btn("‹  Geri",returnTo);
        Region gap=new Region();HBox.setHgrow(gap,Priority.ALWAYS);
        Label badge=title("KAMPÜS DOLABI    /    REELS","rv-small");
        HBox top=new HBox(14,backButton,badge,gap);
        top.setAlignment(Pos.CENTER_LEFT);
        Button prev=btn("‹ Önceki",()->rvOpen(list,index-1,returnTo));
        Button next=btn("Sonraki ›",()->rvOpen(list,index+1,returnTo));
        prev.setDisable(index==0);next.setDisable(index+1>=list.size());
        top.getChildren().addAll(prev,title((index+1)+" / "+list.size(),"rv-small"),next);
        StackPane screen=new StackPane(title("Video hazırlanıyor…","rv-white"));
        screen.getStyleClass().add("rv-screen");screen.setMinSize(0,300);
        screen.prefHeightProperty().bind(javafx.beans.binding.Bindings.min(710,javafx.beans.binding.Bindings.max(310,root.heightProperty().subtract(245))));
        screen.setCursor(javafx.scene.Cursor.HAND);
        Button play=new Button("Oynat"),sound=new Button("Sesi kapat"),again=new Button("↺ Baştan");
        Slider seek=new Slider(0,Math.max(length,1),0);seek.setMinWidth(40);seek.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(seek,Priority.ALWAYS);
        Label clock=title("0:00 / "+rvTime(length),"rv-white");clock.setMinWidth(90);
        HBox timeline=new HBox(12,seek,clock);timeline.setAlignment(Pos.CENTER_LEFT);
        HBox tools=new HBox(8,play,again,sound);tools.setAlignment(Pos.CENTER);
        VBox cinema=new VBox(10,screen,timeline,tools);cinema.getStyleClass().add("rv-cinema");
        cinema.setMinWidth(340);cinema.setPrefWidth(550);cinema.setMaxWidth(630);HBox.setHgrow(cinema,Priority.ALWAYS);
        tools.setDisable(true);timeline.setDisable(true);
        Label description=title(n.path("aciklama").asText("").strip(),"rv-copy");
        if(description.getText().isEmpty()){description.setManaged(false);description.setVisible(false);}
        VBox header=new VBox(8,title(account,"rv-user"),title(n.path("goruntulenme").asText("0")+" görüntülenme   •   "+rvTime(length),"rv-meta"),description);
        header.getStyleClass().add("rv-head");
        boolean[] liked={truth(n.path("favori"))};
        Button fav=new Button();fav.getStyleClass().add("rv-gold");
        Runnable render=()->fav.setText(liked[0]?"♥  Favorilerden çıkar":"♡  Favorilere ekle");
        render.run();
        fav.setOnAction(e->{
            if(fav.isDisabled())return;
            fav.setDisable(true);String method=liked[0]?"DELETE":"POST";
            workers.execute(()->{
                try{send(method,base+"/favori",null,access);
                    Platform.runLater(()->{if(view==version&&session==sessionVersion){liked[0]=!liked[0];if(n instanceof com.fasterxml.jackson.databind.node.ObjectNode obj)obj.put("favori",liked[0]);render.run();fav.setDisable(false);}});
                }catch(Exception ex){Platform.runLater(()->{if(view==version&&session==sessionVersion){fav.setDisable(false);note(ex.getMessage());}});}
            });
        });
        FlowPane actions=new FlowPane(8,8,fav);
        if(n.hasNonNull("ilanId")){
            Button listing=btn("İlanı incele  ›",()->detail(n.path("ilanId").asInt(),()->rvOpen(list,index,returnTo)));
            actions.getChildren().add(listing);
            if(!n.path("ilanBaslik").asText("").isBlank())header.getChildren().add(title(n.path("ilanBaslik").asText(),"rv-meta"));
        }
        VBox comments=new VBox(8);comments.setMinWidth(0);
        ScrollPane scroll=new ScrollPane(comments);scroll.setFitToWidth(true);scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setPrefViewportHeight(155);scroll.setMinHeight(100);VBox.setVgrow(scroll,Priority.ALWAYS);
        VBox info=new VBox(14,header,actions,title("Yorumlar","rv-title"),scroll);
        info.setMinWidth(290);info.setPrefWidth(390);info.setMaxWidth(505);HBox.setHgrow(info,Priority.ALWAYS);
        info.getStyleClass().add("rv-info");
        Runnable updateEntry=()->{while(info.getChildren().size()>4)info.getChildren().remove(4);if(truth(n.path("yorumlarAcik"))){
            TextField field=new TextField();field.setMinWidth(0);field.setPromptText("Yorum yaz…");HBox.setHgrow(field,Priority.ALWAYS);
            Button post=btn("Gönder",()->{
                String text=field.getText().strip();
                if(text.isBlank()||text.length()>500){note("Yorum 1–500 karakter olmalı.");return;}
                call("POST",base+"/yorumlar",Map.of("yorum",text),r->{field.clear();rvComments(base,comments);});
            });
            field.setOnAction(e->post.fire());info.getChildren().add(new HBox(8,field,post));
        }else info.getChildren().add(title("Yorumlar kapalı","rv-copy"));
        };updateEntry.run();
if(n.path("kullaniciId").asInt()==userId){
            Button remove=btn("Videoyu yayından kaldır",()->{
                Alert confirm=new Alert(Alert.AlertType.CONFIRMATION,"Bu video yayından kaldırılsın mı?",ButtonType.YES,ButtonType.NO);
                confirm.initOwner(root.getScene().getWindow());
                if(confirm.showAndWait().orElse(ButtonType.NO)==ButtonType.YES)call("DELETE",base,null,r->returnTo.run());
            });
                        MenuItem edit=new MenuItem("Bilgileri düzenle");
            edit.setOnAction(e->kfEdit(n,()->{
                description.setText(n.path("aciklama").asText("").strip());
                description.setVisible(!description.getText().isEmpty());description.setManaged(description.isVisible());
                while(header.getChildren().size()>3)header.getChildren().remove(3);
                while(actions.getChildren().size()>1)actions.getChildren().remove(1);
                if(n.hasNonNull("ilanId")){
                    actions.getChildren().add(btn("İlanı incele  ›",()->detail(n.path("ilanId").asInt(),()->rvOpen(list,index,returnTo))));
                    header.getChildren().add(title(n.path("ilanBaslik").asText(""),"rv-meta"));
                }
                updateEntry.run();
            }));
            MenuItem unpublish=new MenuItem("Videoyu yayından kaldır");
            unpublish.setOnAction(e->remove.fire());
            MenuButton more=new MenuButton("•••",null,edit,unpublish);
            more.setAccessibleText("Video seçenekleri");more.setTooltip(new Tooltip("Video seçenekleri"));
            more.setStyle("-fx-background-color:#f8d58c;-fx-background-radius:12;-fx-padding:3 6;-fx-cursor:hand;");
            var ownerName=header.getChildren().remove(0);
            Region space=new Region();HBox.setHgrow(space,Priority.ALWAYS);
            HBox owner=new HBox(8,ownerName,space,more);owner.setAlignment(Pos.CENTER_LEFT);
            header.getChildren().add(0,owner);
        }
        HBox stage=new HBox(18,cinema,info);stage.setAlignment(Pos.TOP_CENTER);
        VBox panel=new VBox(16,top,stage);panel.setMinWidth(0);panel.setMaxWidth(1153);
        StackPane centered=new StackPane(panel);centered.setMinWidth(0);body.getChildren().setAll(centered);
        rvComments(base,comments);
        workers.execute(()->{
            java.nio.file.Path file=null;
            try{
                file=java.nio.file.Files.createTempFile("kd-watch-",".mp4");
                var request=HttpRequest.newBuilder(URI.create("http://127.0.0.1:8080"+base+"/video")).timeout(Duration.ofSeconds(90)).header("Authorization","Bearer "+access).GET().build();
                int code=http.send(request,HttpResponse.BodyHandlers.ofFile(file)).statusCode();
                if(code!=200)throw new java.io.IOException("HTTP "+code);
                final var local=file;
                Platform.runLater(()->{
                    if(view!=version||session!=sessionVersion){krClean(local);return;}
                    try{
                        rvFile=local;local.toFile().deleteOnExit();
                        var media=new javafx.scene.media.Media(local.toUri().toString());
                        var mp=new javafx.scene.media.MediaPlayer(media);rvPlayer=mp;
                        var mv=new javafx.scene.media.MediaView(mp);mv.setPreserveRatio(true);
                        mv.fitWidthProperty().bind(screen.widthProperty());mv.fitHeightProperty().bind(screen.heightProperty());
                        mv.setManaged(false);mv.setMouseTransparent(true);
                        Runnable align=()->{mv.setLayoutX((screen.getWidth()-mv.getLayoutBounds().getWidth())/2);mv.setLayoutY((screen.getHeight()-mv.getLayoutBounds().getHeight())/2);};
                        mv.layoutBoundsProperty().addListener((o,a,b)->align.run());
                        screen.widthProperty().addListener((o,a,b)->align.run());screen.heightProperty().addListener((o,a,b)->align.run());
                        screen.getChildren().setAll(mv);align.run();
                        Runnable error=()->{if(rvPlayer==mp){screen.getChildren().setAll(title("Video açılamadı. H.264 MP4 kullanmayı dene.","rv-white"));tools.setDisable(true);timeline.setDisable(true);}};
                        mp.setOnError(error);media.setOnError(error);
                        boolean[] ended={false},counted={false},updating={false};
                        mp.setOnReady(()->{
                            if(rvPlayer!=mp)return;
                            double sec=mp.getTotalDuration().toSeconds();
                            if(Double.isFinite(sec)&&sec>0)seek.setMax(sec);
                            tools.setDisable(false);timeline.setDisable(false);align.run();mp.play();
                        });
                        mp.setOnPlaying(()->{if(rvPlayer!=mp)return;play.setText("Duraklat");if(!counted[0]){counted[0]=true;call("POST",base+"/goruntule",null,r->{});}});
                        mp.setOnPaused(()->play.setText("Oynat"));
                        mp.setOnEndOfMedia(()->{ended[0]=true;play.setText("Tekrar izle");});
                        again.setOnAction(e->{ended[0]=false;mp.seek(javafx.util.Duration.ZERO);mp.play();});
                        play.setOnAction(e->{if(ended[0])again.fire();else if(mp.getStatus()==javafx.scene.media.MediaPlayer.Status.PLAYING)mp.pause();else mp.play();});
                        screen.setOnMouseClicked(e->{if(e.getButton()==javafx.scene.input.MouseButton.PRIMARY)play.fire();});
                        sound.setOnAction(e->{mp.setMute(!mp.isMute());sound.setText(mp.isMute()?"Sesi aç":"Sesi kapat");});
                        mp.currentTimeProperty().addListener((o,a,b)->{
                            if(rvPlayer!=mp||seek.isValueChanging()||seek.isPressed())return;
                            updating[0]=true;seek.setValue(b.toSeconds());updating[0]=false;
                            clock.setText(rvTime(b.toSeconds())+" / "+rvTime(seek.getMax()));
                        });
                        seek.valueProperty().addListener((o,a,b)->{if(!updating[0]&&!seek.isValueChanging()&&!seek.isPressed()){ended[0]=false;mp.seek(javafx.util.Duration.seconds(b.doubleValue()));}});
                        seek.setOnMouseReleased(e->{ended[0]=false;mp.seek(javafx.util.Duration.seconds(seek.getValue()));});
                        if(mp.getError()!=null||media.getError()!=null)error.run();
                    }catch(Exception ex){clearVideo();screen.getChildren().setAll(title("Video oynatılamadı. H.264 MP4 kullanmayı dene.","rv-white"));}
                });
            }catch(Exception ex){krClean(file);Platform.runLater(()->{if(view==version&&session==sessionVersion)screen.getChildren().setAll(title("Video yüklenemedi: "+ex.getMessage(),"rv-white"));});}
        });
    }

    private void kfAll(){
        reset("Favorilerim","Kaydedilenler yükleniyor…");
        int view=version,ss=sessionVersion;String access=token;
        workers.execute(()->{
            try{
                var ads=request("GET","/api/favorilerim/ilanlar",null,access);
                var videos=request("GET","/api/favorilerim/reels",null,access);
                if(!ads.isArray()||!videos.isArray())throw new IllegalStateException();
                Platform.runLater(()->{
                    if(view!=version||ss!=sessionVersion)return;
                    int total=ads.size()+videos.size();
                    Region gap=new Region();HBox.setHgrow(gap,Priority.ALWAYS);
                    HBox bar=new HBox(16,title("Favorilerim","rv-user"),title(total+" kayıt","rv-meta"),gap,btn("Yenile",this::kfAll));
                    bar.getStyleClass().add("rv-head");bar.setAlignment(Pos.CENTER_LEFT);
                    body.getChildren().setAll(bar);
                    if(total==0){
                        VBox empty=new VBox(12,title("Henüz favorin yok","m-section"),title("Kaydettiğin ilanlar ve videolar burada görünecek.","m-muted"),btn("Vitrine git",()->home(true)));
                        empty.setAlignment(Pos.CENTER);empty.getStyleClass().add("m-empty");body.getChildren().add(empty);return;
                    }
                    FlowPane grid=new FlowPane(16,16);grid.setPrefWrapLength(850);body.getChildren().add(grid);
                    for(int i=0;i<Math.max(ads.size(),videos.size());i++){
                        if(i<ads.size())grid.getChildren().add(kfCard(ads,i,false));
                        if(i<videos.size())grid.getChildren().add(kfCard(videos,i,true));
                    }
                });
            }catch(Exception ex){Platform.runLater(()->{if(view==version&&ss==sessionVersion){
                body.getChildren().setAll(title("Favorilerim","m-heading"),title("Favoriler yüklenemedi.","m-muted"),btn("Tekrar dene",this::kfAll));
                note(ex.getMessage());
            }});}
        });
    }
    private VBox kfCard(JsonNode rows,int index,boolean video){
        JsonNode n=rows.get(index);int id=n.path("id").asInt();
        Runnable open=()->{if(video)rvOpen(rows,index,this::kfAll);else detail(id,this::kfAll);};
        StackPane pic=new StackPane();pic.setMinSize(230,202);pic.setMaxSize(230,202);pic.setPrefSize(230,202);
        if(video){
            pic.getStyleClass().add("m-reel-cover");
            var play=title("▶","m-reel-play");pic.getChildren().add(play);krBind(pic,id,open);
        }else{
            pic.getStyleClass().add("m-photo");
            var clip=new javafx.scene.shape.Rectangle(230,202);clip.setArcWidth(24);clip.setArcHeight(24);pic.setClip(clip);
            pic.getChildren().addListener((javafx.collections.ListChangeListener<javafx.scene.Node>) ch->{
                while(ch.next())for(var node:ch.getAddedSubList())if(node instanceof ImageView iv)kdGoldCrop(iv,230,202);
            });
            if(n.hasNonNull("kapakId"))image(pic,"/api/ilanlar/"+id+"/fotograflar/"+n.path("kapakId").asInt(),230,202);
            else pic.getChildren().add(title("Fotoğraf yok","m-muted"));
            pic.setCursor(javafx.scene.Cursor.HAND);pic.setOnMouseClicked(e->open.run());
        }
        Button heart=new Button("♥");heart.setAccessibleText("Favorilerden çıkar");heart.setTooltip(new Tooltip("Favorilerden çıkar"));
        heart.setStyle("-fx-background-color:#fff0d7;-fx-text-fill:#721e39;-fx-background-radius:30;-fx-font-size:18px;-fx-padding:3 9;-fx-cursor:hand;");
        heart.setOnAction(e->call("DELETE",(video?"/api/reels/":"/api/ilanlar/")+id+"/favori",null,r->kfAll()));
        StackPane visual=new StackPane(pic,heart);StackPane.setAlignment(heart,Pos.TOP_RIGHT);StackPane.setMargin(heart,new Insets(8));
        String text=video?n.path("aciklama").asText("").strip():n.path("baslik").asText("");
        if(text.isBlank())text=n.path("ilanBaslik").asText("Reels");
        Label heading=title(text,"m-section");heading.setTooltip(new Tooltip(text));heading.setMinHeight(50);heading.setMaxHeight(50);heading.setPrefWidth(230);
        Label meta=new Label("@"+n.path("kullaniciAdi").asText());meta.getStyleClass().add("m-muted");
        Label amount=new Label(video?"▶  "+rvTime(n.path("sureSaniye").asDouble())+"   ·   "+n.path("goruntulenme").asInt()+" görüntülenme":price(n).strip().replace(".0 ₺"," ₺"));
        amount.getStyleClass().add("m-price");amount.setStyle("-fx-font-size:15px;");amount.setMaxWidth(230);amount.setTooltip(new Tooltip(amount.getText()));
        Button go=btn(video?"Videoyu aç":"İncele",open);go.setMaxWidth(Double.MAX_VALUE);
        VBox card=new VBox(8,visual,heading,meta,amount,go);card.getStyleClass().addAll("m-card","kg-product");
        card.setStyle("-fx-padding:9;");card.setMinWidth(250);card.setPrefWidth(250);card.setMaxWidth(250);return card;
    }
    private void kfEdit(JsonNode n,Runnable after){
        if(rvPlayer!=null)rvPlayer.pause();
        call("GET","/api/ilanlarim",null,ads->{
            Dialog<ButtonType> dlg=new Dialog<>();dlg.initOwner(root.getScene().getWindow());dlg.setTitle("Reels bilgileri");
            var save=new ButtonType("Kaydet",ButtonBar.ButtonData.OK_DONE);
            dlg.getDialogPane().getButtonTypes().addAll(save,new ButtonType("Vazgeç",ButtonBar.ButtonData.CANCEL_CLOSE));
            TextArea caption=new TextArea(n.path("aciklama").asText(""));caption.setWrapText(true);caption.setPrefRowCount(4);
            ComboBox<Choice> links=new ComboBox<>();links.setMaxWidth(Double.MAX_VALUE);
            links.getItems().add(new Choice("","Bağımsız video"));links.getSelectionModel().selectFirst();
            for(var ad:ads)if("AKTIF".equals(ad.path("ilanDurumu").asText())&&!truth(ad.path("adminGizlendi"))){
                var option=new Choice(ad.path("id").asText(),ad.path("baslik").asText());links.getItems().add(option);
                if(option.id().equals(n.path("ilanId").asText("")))links.setValue(option);
            }
            if(n.hasNonNull("ilanId")&&links.getValue().id().isEmpty()){note("Bağlı ilan bulunamadı. Keşfet’i yenile.");return;}
            CheckBox comments=new CheckBox("Yorumlara izin ver");comments.setSelected(truth(n.path("yorumlarAcik")));
            Label limit=new Label();Label err=new Label();err.setWrapText(true);err.setStyle("-fx-text-fill:#ac243c;");
            VBox form=new VBox(10,new Label("Açıklama"),caption,limit,new Label("Bağlı ilan"),links,comments,err);
            form.setPrefWidth(420);form.setPadding(new Insets(12));dlg.getDialogPane().setContent(form);
            dlg.getDialogPane().setStyle("-fx-background-color:#fff6e9;-fx-font-size:14px;-fx-accent:#703044;");
            Button ok=(Button)dlg.getDialogPane().lookupButton(save);
            ok.setStyle("-fx-background-color:#693042;-fx-text-fill:white;-fx-padding:8 20;-fx-background-radius:9;");
            Runnable check=()->{limit.setText(caption.getLength()+" / 500");ok.setDisable(caption.getLength()>500);};
            caption.textProperty().addListener((o,a,b)->check.run());check.run();
            String access=token;int ss=sessionVersion,view=version;
            ok.addEventFilter(javafx.event.ActionEvent.ACTION,e->{
                e.consume();if(ok.isDisabled())return;
                String selected=links.getValue().id();
                Map<String,Object> data=new java.util.LinkedHashMap<>();data.put("aciklama",caption.getText().strip());data.put("yorumlarAcik",comments.isSelected());
                data.put("ilanId",selected.isEmpty()?null:Integer.valueOf(selected));
                form.setDisable(true);ok.setDisable(true);err.setText("Kaydediliyor…");
                dlg.setOnCloseRequest(ev->{if(form.isDisabled())ev.consume();});
                workers.execute(()->{
                    try{
                        var updated=request("PUT","/api/reels/"+n.path("id").asInt()+"/bilgi",data,access);
                        Platform.runLater(()->{
                            form.setDisable(false);dlg.close();
                            if(view!=version||ss!=sessionVersion)return;
                            if(n instanceof com.fasterxml.jackson.databind.node.ObjectNode obj){
                                obj.set("aciklama",updated.path("aciklama"));obj.set("yorumlarAcik",updated.path("yorumlarAcik"));
                                if(selected.isEmpty()){obj.remove("ilanId");obj.remove("ilanBaslik");}
                                else {obj.set("ilanId",updated.path("ilanId"));obj.set("ilanBaslik",updated.path("ilanBaslik"));}
                            }
                            after.run();note("Reels bilgileri kaydedildi.");
                        });
                    }catch(Exception ex){Platform.runLater(()->{
                        form.setDisable(false);check.run();String msg=String.valueOf(ex.getMessage());
                        err.setText(msg.contains("409")?"Bu ilanda zaten üç video var. Başka bir ilan seç.":"Kaydedilemedi. "+msg);
                        dlg.getDialogPane().getScene().getWindow().sizeToScene();
                    });}
                });
            });
            dlg.show();
        });
    }

    private String ixMoney(JsonNode value){
        return java.text.NumberFormat.getNumberInstance(java.util.Locale.forLanguageTag("tr-TR")).format(value.decimalValue())+" ₺";
    }
    private VBox ixFact(String tag,String value){
        VBox v=new VBox(5,title(tag,"ix-muted"),title(value.isBlank()?"—":value,"ix-strong"));
        v.setMinWidth(0);v.setPrefWidth(140);HBox.setHgrow(v,Priority.ALWAYS);return v;
    }
    private Button ixHeart(String base,int id){
        Button heart=new Button("…");heart.getStyleClass().add("ix-heart");
        heart.setMinWidth(48);heart.setDisable(true);
        String access=token;int view=version,ss=sessionVersion;
        class State {
            boolean liked;
            void show(){
                String action=liked?"Favoriden çıkar":"Favoriye ekle";
                heart.setText(liked?"♥":"♡");heart.setTooltip(new Tooltip(action));heart.setAccessibleText(action);heart.setDisable(false);
                heart.setOnAction(e->{
                    heart.setDisable(true);boolean next=!liked;
                    workers.execute(()->{
                        try{send(next?"POST":"DELETE",base+"/favori",null,access);
                            Platform.runLater(()->{if(version==view&&sessionVersion==ss){liked=next;show();note(next?"Favoriye eklendi.":"Favoriden çıkarıldı.");}});
                        }catch(Exception ex){Platform.runLater(()->{if(version==view&&sessionVersion==ss){show();note("Favori değiştirilemedi.");}});}
                    });
                });
            }
            void load(){
                heart.setDisable(true);
                workers.execute(()->{
                    try{
                        var rows=request("GET","/api/favorilerim/ilanlar",null,access);
                        if(!rows.isArray())throw new IllegalStateException();
                        boolean found=false;for(var row:rows)if(row.path("id").asInt()==id)found=true;
                        boolean saved=found;
                        Platform.runLater(()->{if(version==view&&sessionVersion==ss){liked=saved;show();}});
                    }catch(Exception ex){Platform.runLater(()->{if(version==view&&sessionVersion==ss){
                        heart.setText("↻");heart.setTooltip(new Tooltip("Favori durumunu tekrar yükle"));heart.setDisable(false);heart.setOnAction(e->load());
                    }});}
                });
            }
        }
        new State().load();return heart;
    }
    private StackPane ixAvatar(int uid,String name){
        var box=kpFace(kpFirst(name),40);
        int v=version,ss=sessionVersion;String access=token;
        workers.execute(()->{
            try{
                byte[] bytes=send("GET","/api/profiller/"+uid+"/fotograf",null,access).body();
                Image photo=new Image(new ByteArrayInputStream(bytes),120,120,true,true);
                if(!photo.isError())Platform.runLater(()->{if(v==version&&ss==sessionVersion)kpPhoto(box,photo);});
            }catch(Exception ignored){}
        });
        return box;
    }
    private void ixComments(String base,VBox card,boolean enabled){
        Label h=title("Yorumlar","ix-strong");
        VBox rows=new VBox(8);card.getChildren().addAll(h,rows);
        TextField input=new TextField();input.setPromptText("Yorum yaz…");input.setMinWidth(0);HBox.setHgrow(input,Priority.ALWAYS);
        class Replies{
            void refresh(){
                call("GET",base+"/yorumlar",null,list->{
                    rows.getChildren().clear();rows.setManaged(!list.isEmpty());
                    h.setText("Yorumlar ("+list.size()+")");input.setPromptText(list.isEmpty()?"İlk yorumu sen yaz…":"Yorum yaz…");
                    for(JsonNode reply:list){
                        VBox item=new VBox(4,title("@"+reply.path("kullaniciAdi").asText(),"ix-strong"),title(reply.path("yorum").asText(),"ix-text"));
                        if(reply.path("kullaniciId").asInt()==userId)item.getChildren().add(btn("Yorumumu sil",()->{
                            if(ixConfirm("Yorumun silinsin mi?"))call("DELETE",base+"/yorumlar/"+reply.path("id").asInt(),null,x->refresh());
                        }));
                        rows.getChildren().add(item);
                    }
                });
            }
        }
        Replies replies=new Replies();replies.refresh();
        if(enabled){
            Button post=btn("Gönder",()->{
                String msg=input.getText().strip();
                if(msg.isEmpty()||msg.length()>500){note("1–500 karakterlik yorum gir.");return;}
                call("POST",base+"/yorumlar",Map.of("yorum",msg),r->{input.clear();replies.refresh();});
            });
            input.setOnAction(e->post.fire());
            HBox line=new HBox(10,input,post);line.setAlignment(Pos.CENTER_LEFT);card.getChildren().add(line);
        }else card.getChildren().add(title("Yorumlar kapalı.","ix-muted"));
    }
    private boolean ixConfirm(String message){
        Alert alert=new Alert(Alert.AlertType.CONFIRMATION,message,ButtonType.YES,ButtonType.NO);
        alert.initOwner(root.getScene().getWindow());alert.setHeaderText("İlan yönetimi");
        return alert.showAndWait().orElse(ButtonType.NO)==ButtonType.YES;
    }
    private void ixDetail(int id,Runnable returnTo){
        reset("İlan detayı","Ürün yükleniyor…");
        Button backBtn=btn("‹  Geri",returnTo);body.getChildren().add(backBtn);
        String base="/api/ilanlar/"+id;
        call("GET",base,null,n->{
            int seller=n.path("kullaniciId").asInt(),view=version,ss=sessionVersion;
            String state=n.path("ilanDurumu").asText(),login=n.path("kullaniciAdi").asText(),access=token;
            boolean own=seller==userId,hidden=truth(n.path("adminGizlendi")),active="AKTIF".equals(state)&&!hidden;
            String raw=n.path("baslik").asText("").strip();
            String name=raw.replaceFirst("(?i)^DEMO\\s*[-–—]\\s*","");
            java.util.List<Integer> ids=new java.util.ArrayList<>();
            if(n.hasNonNull("kapakId"))ids.add(n.path("kapakId").asInt());
            for(var f:n.path("fotograflar")){int fid=f.path("id").asInt();if(fid>0&&!ids.contains(fid))ids.add(fid);}
            StackPane stage=new StackPane();stage.getStyleClass().add("ix-stage");
            stage.setMinSize(0,340);stage.setPrefHeight(500);stage.setMaxHeight(640);
            var clip=new javafx.scene.shape.Rectangle();clip.widthProperty().bind(stage.widthProperty());clip.heightProperty().bind(stage.heightProperty());
            clip.setArcWidth(30);clip.setArcHeight(30);stage.setClip(clip);
            ImageView main=new ImageView();main.setSmooth(true);main.setPreserveRatio(true);main.setManaged(false);
            main.fitWidthProperty().bind(stage.widthProperty());main.fitHeightProperty().bind(stage.heightProperty());
            Runnable align=()->{main.setLayoutX((stage.getWidth()-main.getLayoutBounds().getWidth())/2);main.setLayoutY((stage.getHeight()-main.getLayoutBounds().getHeight())/2);};
            main.layoutBoundsProperty().addListener((o,a,b)->align.run());stage.widthProperty().addListener((o,a,b)->align.run());stage.heightProperty().addListener((o,a,b)->align.run());
            Label statusText=title("Fotoğraf yok","ix-muted");
            Button expand=btn("⤢",()->{
                if(main.getImage()==null)return;
                var pop=new javafx.stage.Stage();pop.initOwner(root.getScene().getWindow());pop.setTitle(name);
                ImageView big=new ImageView(main.getImage());big.setPreserveRatio(true);big.setSmooth(true);
                var pane=new StackPane(big);pane.setStyle("-fx-background-color:#191418;");
                var scene=new javafx.scene.Scene(pane,Math.max(360,root.getWidth()*.76),Math.max(320,root.getHeight()*.85));
                big.fitWidthProperty().bind(scene.widthProperty());big.fitHeightProperty().bind(scene.heightProperty());
                scene.setOnKeyPressed(e->{if(e.getCode()==javafx.scene.input.KeyCode.ESCAPE)pop.close();});
                pane.setOnMouseClicked(e->pop.close());pop.setScene(scene);pop.show();
            });
            expand.setTooltip(new Tooltip("Fotoğrafı büyüt"));expand.setAccessibleText("Fotoğrafı büyüt");
            expand.setDisable(true);expand.getStyleClass().add("ix-overlay");
            stage.getChildren().addAll(main,statusText,expand);StackPane.setAlignment(expand,Pos.BOTTOM_RIGHT);StackPane.setMargin(expand,new Insets(12));
            main.setCursor(javafx.scene.Cursor.HAND);main.setOnMouseClicked(e->expand.fire());
            Label number=title("","ix-number");int[] at={0},sequence={0};
            Runnable show=()->{
                if(ids.isEmpty()){expand.setVisible(false);return;}
                int seq=++sequence[0],fid=ids.get(at[0]);number.setText((at[0]+1)+" / "+ids.size());
                main.setImage(null);expand.setDisable(true);statusText.setText("Yükleniyor…");statusText.setVisible(true);
                workers.execute(()->{
                    try{
                        var bytes=send("GET",base+"/fotograflar/"+fid,null,access).body();
                        var loaded=new Image(new ByteArrayInputStream(bytes),1600,1600,true,true);
                        if(loaded.isError())throw new java.io.IOException();
                        Platform.runLater(()->{if(view==version&&ss==sessionVersion&&seq==sequence[0]){
                            main.setImage(loaded);align.run();statusText.setVisible(false);expand.setDisable(false);
                        }});
                    }catch(Exception ex){Platform.runLater(()->{if(view==version&&ss==sessionVersion&&seq==sequence[0])statusText.setText("Fotoğraf yüklenemedi.");});}
                });
            };
            if(ids.size()>1){
                Button prev=btn("‹",()->{at[0]=(at[0]+ids.size()-1)%ids.size();show.run();});
                Button next=btn("›",()->{at[0]=(at[0]+1)%ids.size();show.run();});
                prev.setAccessibleText("Önceki fotoğraf");next.setAccessibleText("Sonraki fotoğraf");
                for(Button b:new Button[]{prev,next}){b.getStyleClass().add("ix-overlay");StackPane.setMargin(b,new Insets(10));}
                StackPane.setAlignment(prev,Pos.CENTER_LEFT);StackPane.setAlignment(next,Pos.CENTER_RIGHT);
                StackPane.setAlignment(number,Pos.BOTTOM_CENTER);StackPane.setMargin(number,new Insets(16));
                stage.getChildren().addAll(prev,next,number);
            }
            show.run();
            Region space=new Region();HBox.setHgrow(space,Priority.ALWAYS);
            HBox statusBar=new HBox(10,title(hidden?"Gizli":displayState(state),active?"ix-live":"ix-tag"));
            statusBar.setAlignment(Pos.CENTER_LEFT);
            if(!name.equals(raw))statusBar.getChildren().add(title("Demo ilan","ix-tag"));
            statusBar.getChildren().add(space);if(active)statusBar.getChildren().add(ixHeart(base,id));
            FlowPane prices=new FlowPane(12,6);prices.setAlignment(Pos.CENTER_LEFT);
            if(n.hasNonNull("satisFiyati"))prices.getChildren().addAll(title(ixMoney(n.path("satisFiyati")),"ix-price"),title("Satılık","ix-tag"));
            if(n.hasNonNull("gunlukUcret"))prices.getChildren().addAll(title(ixMoney(n.path("gunlukUcret"))+" / gün","ix-price"),title("Kiralık","ix-tag"));
            if(n.hasNonNull("takasDegeri"))prices.getChildren().add(title("Takasa açık","ix-tag"));
            HBox facts=new HBox(12,ixFact("Kategori",n.path("kategori").asText("")),ixFact("Beden",n.path("beden").asText("")),ixFact("Durum",displayState(n.path("urunDurumu").asText())));
            facts.getStyleClass().add("ix-facts");
            VBox info=new VBox(14,statusBar,title(name.isBlank()?raw:name,"ix-name"),prices,facts,title("Açıklama","ix-strong"));
            info.setMinWidth(0);info.setMaxWidth(Double.MAX_VALUE);
            String desc=n.path("aciklama").asText("").strip(),flaw=n.path("kusurAciklamasi").asText("").strip();
            info.getChildren().addAll(title(desc.isEmpty()?"Açıklama eklenmemiş.":desc,"ix-text"),title(flaw.isBlank()?"Kusur belirtilmemiş.":"Kusur açıklaması: "+flaw,"ix-text"));
            HBox person=new HBox(10,ixAvatar(seller,login),title("@"+login,"ix-strong"),title("İlan #"+id,"ix-muted"));
            person.setAlignment(Pos.CENTER_LEFT);info.getChildren().add(person);
            FlowPane actions=new FlowPane(10,8);actions.setPrefWrapLength(440);
            if(own&&!hidden&&java.util.Set.of("AKTIF","PASIF","TASLAK").contains(state)){
                Button edit=btn("İlanı düzenle",()->editListing(n));
                Button add=btn("＋ Fotoğraf ekle",()->upload(base+"/fotograflar",false,Map.of(),()->detail(id,returnTo)));
                add.setDisable(ids.size()>=8);add.getStyleClass().add("ix-outline");
                MenuItem publish=new MenuItem(active?"Yayından kaldır":"Yayınla");
                publish.setOnAction(e->{
                    if(active&&!ixConfirm("Bu ilan yayından kaldırılsın mı?"))return;
                    if(!active&&!n.hasNonNull("satisFiyati")&&!n.hasNonNull("takasDegeri")&&!n.hasNonNull("gunlukUcret")){editListing(n);return;}
                    call("PATCH",base+"/durum",Map.of("aktif",!active),r->detail(id,returnTo));
                });
                MenuButton more=new MenuButton("•••",null,publish);more.setAccessibleText("İlan seçenekleri");more.getStyleClass().add("ix-outline");
                if(!ids.isEmpty()){
                    MenuItem remove=new MenuItem("Seçili fotoğrafı sil");
                    remove.setOnAction(e->{
                        int fid=ids.get(at[0]);
                        Alert ask=new Alert(Alert.AlertType.CONFIRMATION,"Seçili fotoğraf kalıcı olarak silinsin mi?",ButtonType.YES,ButtonType.NO);
                        ask.initOwner(root.getScene().getWindow());ask.setHeaderText("Fotoğraf "+(at[0]+1)+" / "+ids.size());
                        if(main.getImage()==null){note("Silmeden önce fotoğrafın yüklenmesini bekle.");return;}
                        ImageView thumb=new ImageView(main.getImage());thumb.setFitWidth(112);thumb.setFitHeight(132);thumb.setPreserveRatio(true);ask.setGraphic(thumb);
                        if(ask.showAndWait().orElse(ButtonType.NO)==ButtonType.YES)call("DELETE",base+"/fotograflar/"+fid,null,r->detail(id,returnTo));
                    });
                    more.getItems().add(remove);
                }
                actions.getChildren().addAll(edit,add,more);
            }else if(active&&!own){
                if(transactionPanel!=null)actions.getChildren().add(btn("İşlem merkezi",this::openTransactions));
                if(n.hasNonNull("takasDegeri"))actions.getChildren().add(btn("Takas teklif et",()->swapOffer(id,()->detail(id,returnTo))));
            }
            if(!actions.getChildren().isEmpty())info.getChildren().add(actions);
            GridPane layout=new GridPane();layout.setHgap(28);layout.getStyleClass().add("ix-panel");
            ColumnConstraints left=new ColumnConstraints(),right=new ColumnConstraints();left.setPercentWidth(42);right.setPercentWidth(58);
            layout.getColumnConstraints().addAll(left,right);layout.add(stage,0,0);layout.add(info,1,0);
            GridPane.setValignment(stage,javafx.geometry.VPos.TOP);GridPane.setValignment(info,javafx.geometry.VPos.CENTER);
            body.getChildren().remove(backBtn);
            HBox nav=new HBox(14,backBtn,title("İlan detayı","ix-strong"));nav.setAlignment(Pos.CENTER_LEFT);
            VBox content=new VBox(16,nav,layout);content.setMaxWidth(1320);content.setMinWidth(0);
            if(active){VBox replies=new VBox(10);replies.getStyleClass().add("ix-panel");content.getChildren().add(replies);ixComments(base,replies,truth(n.path("yorumlarAcik")));}
            StackPane center=new StackPane(content);center.setMinWidth(0);body.getChildren().setAll(center);
        });
    }
}