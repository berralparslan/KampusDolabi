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
    private void nav(){
        VBox nav=new VBox(7,title("KAMPÜS DOLABI","m-brand"),title("@"+username,"m-user"),title("KEŞFET","m-nav-heading"),btn("Ana sayfa",()->home(true)),btn("Keşfet / Reels",()->reels(false,0)),title("KİŞİSEL ALAN","m-nav-heading"),btn("Profilim",this::profile),btn("Favoriler",()->collection("Favorilerim","/api/favorilerim/ilanlar")),btn("Dolabım",()->collection("Dolabım","/api/ilanlarim")),title("İŞLEMLER","m-nav-heading"),btn("Takas tekliflerim",this::swaps));
        nav.getStyleClass().add("m-nav");nav.setPrefWidth(220);nav.setMinWidth(190);nav.setFillWidth(true);
        if(transactionPanel!=null)nav.getChildren().add(btn("İşlem merkezi",()->openTransactions()));
        Region space=new Region();VBox.setVgrow(space,Priority.ALWAYS);nav.getChildren().addAll(space,btn("Çıkış yap",()->call("POST","/api/auth/cikis",null,r->{token=null;sessionVersion++;back.run();})));root.setLeft(nav);
    }
    private void loadCategories(){
        String access=token;int session=sessionVersion;
        workers.execute(()->{try{JsonNode data=request("GET","/api/kategoriler",null,access);Platform.runLater(()->{if(session!=sessionVersion)return;category.getItems().setAll(new Choice("","Tüm kategoriler"));for(JsonNode n:data)category.getItems().add(new Choice(n.path("id").asText(),n.path("kategori").asText()+" / "+n.path("ad").asText()));category.getSelectionModel().selectFirst();});}catch(Exception e){Platform.runLater(()->{if(session==sessionVersion)note("Kategoriler yüklenemedi: "+e.getMessage());});}});
    }
    private void home(boolean first){
        if(first)page=0;reset("Kampüs vitrini","İhtiyacın olanı bul, fazlanı paylaş.");
        VBox hero=new VBox(10,title("Kampüste yeniden hayat bulan parçalar","m-section"),title("Satın al, kirala veya takas et. Kendi dolabından başlayabilirsin.","m-muted"),btn("+ Yeni ilan oluştur",()->editListing(json.createObjectNode())));hero.getStyleClass().add("m-hero");body.getChildren().add(hero);
        search.setMinWidth(0);search.setMaxWidth(Double.MAX_VALUE);
        Button find=btn("Ara",()->home(true));find.setMinWidth(70);
        HBox searchRow=new HBox(10,search,find);searchRow.setAlignment(Pos.CENTER_LEFT);HBox.setHgrow(search,Priority.ALWAYS);
        category.setPrefWidth(260);category.setMaxWidth(260);type.setPrefWidth(155);
        FlowPane filters=new FlowPane(10,10,category,type,btn("Temizle",()->{search.clear();category.getSelectionModel().selectFirst();type.getSelectionModel().selectFirst();home(true);}));filters.setAlignment(Pos.CENTER_LEFT);
        VBox filterCard=new VBox(10,title("İlanları keşfet","m-section"),searchRow,filters);filterCard.getStyleClass().add("m-card");body.getChildren().add(filterCard);search.setOnAction(e->home(true));
        String path="/api/ilanlar?sayfa="+page+"&arama="+URLEncoder.encode(search.getText().trim(),StandardCharsets.UTF_8);
        if(category.getValue()!=null&&!category.getValue().id().isEmpty())path+="&altKategoriId="+category.getValue().id();if(type.getValue()!=null&&!type.getValue().id().isEmpty())path+="&tur="+type.getValue().id();
        call("GET",path,null,r->{cards(r,()->home(false));Button previous=btn("Önceki",()->{page--;home(false);}),next=btn("Sonraki",()->{page++;home(false);});previous.setDisable(page==0);next.setDisable(r.size()<30);body.getChildren().add(new HBox(12,previous,new Label("Sayfa "+(page+1)),next));});
    }
    private void collection(String heading,String path){reset(heading,heading.equals("Dolabım")?"Kendi ürünlerin ve ilan durumları":"Kaydettiğin ürünler");if(heading.equals("Dolabım"))body.getChildren().add(btn("+ Yeni ilan",()->editListing(json.createObjectNode())));else body.getChildren().add(btn("Favori videolar",()->reels(true,0)));call("GET",path,null,r->cards(r,()->collection(heading,path)));}
    private void cards(JsonNode rows,Runnable returnTo){
        if(!rows.isArray()||rows.isEmpty()){VBox empty=new VBox(10,title("Henüz gösterilecek ilan yok","m-section"),title("Filtreleri değiştir veya dolabına yeni bir ürün ekle.","m-muted"),btn("Dolabıma git",()->collection("Dolabım","/api/ilanlarim")));empty.getStyleClass().add("m-empty");empty.setAlignment(Pos.CENTER);empty.setMinHeight(175);body.getChildren().add(empty);return;}
        FlowPane grid=new FlowPane(16,16);grid.setPrefWrapLength(850);body.getChildren().add(grid);
        for(JsonNode n:rows){int id=n.path("id").asInt();VBox card=new VBox(8);card.getStyleClass().add("m-card");card.setPrefWidth(248);card.setMaxWidth(248);
            StackPane photo=photo(n,"kapakId",218,185);Label heading=title(n.path("baslik").asText(),"m-section");heading.setWrapText(true);
            card.getChildren().addAll(photo,heading,new Label(n.path("kategori").asText()+" • "+n.path("beden").asText()),title(price(n),"m-price"),new Label("@"+n.path("kullaniciAdi").asText()+" · "+displayState(n.path("ilanDurumu").asText())),btn("İncele",()->detail(id,returnTo)));grid.getChildren().add(card);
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
    private void detail(int id,Runnable returnTo){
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
    private void profile(){reset("Profilim","Kişisel bilgilerini ve görünürlüğünü düzenle.");call("GET","/api/profilim",null,n->{
        JsonNode p=n.path("profil");StackPane avatar=new StackPane(new Label("Profil fotoğrafı yok"));avatar.setPrefSize(140,140);avatar.setMaxSize(140,140);avatar.getStyleClass().add("m-photo");if(p.hasNonNull("profilFotografi")&&!p.path("profilFotografi").asText().isBlank())image(avatar,"/api/profiller/"+userId+"/fotograf",140,140);
        body.getChildren().addAll(title(n.path("ad").asText()+" "+n.path("soyad").asText(),"m-section"),new Label(n.path("fakulte").asText()+" / "+n.path("bolum").asText()),new Label("@"+username+" • Güven puanı: "+p.path("guvenPuani").asText("—")),avatar,new HBox(8,btn("Fotoğraf yükle",()->upload("/api/profilim/fotograf",false,Map.of(),this::profile)),btn("Fotoğrafı kaldır",()->call("DELETE","/api/profilim/fotograf",null,r->profile()))));
        GridPane g=form();TextArea bio=area(p,"biyografi","Kendinden bahset (200 karakter)");TextField height=field(n,"boyCm","165"),weight=field(n,"kiloKg","55");CheckBox hidden=new CheckBox("Favorilerimi gizle");hidden.setSelected(truth(n.path("favorilerGizli")));rowField(g,0,"Biyografi",bio);rowField(g,1,"Boy (cm)",height);rowField(g,2,"Kilo (kg)",weight);rowField(g,3,"Gizlilik",hidden);body.getChildren().addAll(g,btn("Profili kaydet",()->{try{Map<String,Object> data=new java.util.LinkedHashMap<>();data.put("biyografi",bio.getText());data.put("boyCm",integer(height));data.put("kiloKg",decimal(weight));data.put("favorilerGizli",hidden.isSelected());call("PUT","/api/profilim",data,r->{profile();note("Profil kaydedildi.");});}catch(IllegalArgumentException ex){note("Boy ve kilo sayısal olmalı.");}}));
    });}
    private void swapOffer(int desired,Runnable returnTo){reset("Takas teklif et","Kendi aktif takas ilanlarından birini seç.");body.getChildren().add(btn("← Geri",returnTo));call("GET","/api/ilanlarim",null,r->{ComboBox<Choice> own=new ComboBox<>();for(JsonNode n:r)if(n.hasNonNull("takasDegeri")&&n.path("ilanDurumu").asText().equals("AKTIF")&&!truth(n.path("adminGizlendi")))own.getItems().add(new Choice(n.path("id").asText(),n.path("baslik").asText()));own.getSelectionModel().selectFirst();TextArea msg=new TextArea();msg.setPromptText("Mesaj (isteğe bağlı)");msg.setPrefRowCount(2);body.getChildren().addAll(own,msg,btn("Teklif gönder",()->{if(own.getValue()==null){note("Önce takasa açık bir ilan oluştur.");return;}call("POST","/api/takas/teklifler",Map.of("verenIlanId",Integer.valueOf(own.getValue().id()),"isteyenIlanId",desired,"mesaj",msg.getText()),x->swaps());}));});}
    private void swaps(){reset("Takas tekliflerim","Gelen ve gönderdiğin teklifler, teslimat onayları.");call("GET","/api/takas/teklifler",null,r->{if(r.isEmpty())body.getChildren().add(new Label("Henüz takas teklifi yok."));for(JsonNode n:r){long id=n.path("id").asLong();String state=n.path("durum").asText();boolean incoming=n.path("teklifAlanId").asInt()==userId;VBox card=new VBox(10,title(n.path("verenBaslik").asText()+" ↔ "+n.path("isteyenBaslik").asText(),"m-section"),new Label((incoming?"Gelen":"Gönderilen")+" • "+state),new Label(n.path("mesaj").asText("")));card.getStyleClass().add("m-card");FlowPane actions=new FlowPane(8,8);String base="/api/takas/teklifler/"+id;if(state.equals("BEKLIYOR")){if(incoming)actions.getChildren().addAll(btn("Kabul et",()->call("POST",base+"/kabul",null,x->swaps())),btn("Reddet",()->call("POST",base+"/reddet",null,x->swaps())));else actions.getChildren().add(btn("İptal et",()->call("POST",base+"/iptal",null,x->swaps())));}if(n.hasNonNull("islemId")){card.getChildren().add(new Label("İşlem: "+n.path("islemDurumu").asText()));if(n.path("islemDurumu").asText().equals("TESLIMAT_BEKLIYOR")&&!truth(n.path("benimOnayim")))actions.getChildren().add(btn("Ürünü teslim aldım",()->{Alert confirm=new Alert(Alert.AlertType.CONFIRMATION,"Ürünü gerçekten teslim aldın mı?",ButtonType.YES,ButtonType.NO);if(confirm.showAndWait().orElse(ButtonType.NO)==ButtonType.YES)call("POST","/api/takas/islemler/"+n.path("islemId").asLong()+"/onay",null,x->swaps());}));}card.getChildren().add(actions);body.getChildren().add(card);}});}
    private javafx.scene.media.MediaPlayer player;
    private java.nio.file.Path playingFile;
    private void reels(boolean favorites,int pageNo){reset(favorites?"Favori videolar":"Keşfet","Kampüsten kısa ürün videoları");body.getChildren().add(new HBox(8,btn("Video yükle",this::newReel),btn(favorites?"Keşfet":"Favori videolar",()->reels(!favorites,0))));call("GET",favorites?"/api/favorilerim/reels":"/api/kesfet?sayfa="+pageNo,null,r->{if(r.isEmpty())body.getChildren().add(new Label("Henüz video yok."));for(JsonNode n:r){int id=n.path("id").asInt();VBox card=new VBox(8,title("@"+n.path("kullaniciAdi").asText(),"m-section"),new Label(n.path("aciklama").asText("")),new Label(n.path("sureSaniye").asText()+" sn • "+n.path("goruntulenme").asText()+" görüntülenme"),btn("Videoyu aç",()->reelDetail(n,()->reels(favorites,pageNo))));card.getStyleClass().add("m-card");body.getChildren().add(card);}if(!favorites){Button prev=btn("Önceki",()->reels(false,pageNo-1)),next=btn("Sonraki",()->reels(false,pageNo+1));prev.setDisable(pageNo==0);next.setDisable(r.size()<20);body.getChildren().add(new HBox(8,prev,new Label("Sayfa "+(pageNo+1)),next));}});}
    private void newReel(){reset("Reels paylaş","5–60 saniyelik, en fazla 30 MB MP4.");body.getChildren().add(btn("← Keşfet",()->reels(false,0)));call("GET","/api/ilanlarim",null,r->{ComboBox<Choice> listing=new ComboBox<>();listing.getItems().add(new Choice("","İlana bağlama"));for(JsonNode n:r)if(n.path("ilanDurumu").asText().equals("AKTIF")&&!truth(n.path("adminGizlendi")))listing.getItems().add(new Choice(n.path("id").asText(),n.path("baslik").asText()));listing.getSelectionModel().selectFirst();TextArea desc=new TextArea();desc.setPromptText("Video açıklaması");desc.setPrefRowCount(3);body.getChildren().addAll(listing,desc,btn("MP4 seç ve yükle",()->{Map<String,String> fields=new java.util.LinkedHashMap<>();fields.put("aciklama",desc.getText());if(!listing.getValue().id().isEmpty())fields.put("ilanId",listing.getValue().id());upload("/api/reels",true,fields,()->reels(false,0));}));});}
    private void reelDetail(JsonNode n,Runnable returnTo){reset("Reels","@"+n.path("kullaniciAdi").asText());int id=n.path("id").asInt();String base="/api/reels/"+id;StackPane video=new StackPane(new Label("Video yükleniyor…"));video.setPrefSize(570,350);video.setMaxWidth(650);video.getStyleClass().add("m-photo");body.getChildren().addAll(btn("← Geri",returnTo),video,new Label(n.path("aciklama").asText("")));FlowPane actions=new FlowPane(8,8);actions.getChildren().addAll(btn("Oynat",()->{if(player!=null)player.play();}),btn("Duraklat",()->{if(player!=null)player.pause();}),btn("Favoriye ekle",()->call("POST",base+"/favori",null,r->note("Video favorilere eklendi."))),btn("Favoriden çıkar",()->call("DELETE",base+"/favori",null,r->note("Video favorilerden çıkarıldı."))));if(n.hasNonNull("ilanId"))actions.getChildren().add(btn("İlanı incele",()->detail(n.path("ilanId").asInt(),()->reelDetail(n,returnTo))));if(n.path("kullaniciId").asInt()==userId)actions.getChildren().add(btn("Videoyu yayından kaldır",()->call("DELETE",base,null,r->returnTo.run())));body.getChildren().add(actions);VBox comments=new VBox(8);body.getChildren().addAll(title("Yorumlar","m-section"),comments);loadComments(base,comments);if(truth(n.path("yorumlarAcik"))){TextField msg=new TextField();msg.setPromptText("Yorum yaz");body.getChildren().add(new HBox(8,msg,btn("Gönder",()->{if(msg.getText().isBlank()||msg.getText().length()>500){note("1–500 karakterlik yorum gir.");return;}call("POST",base+"/yorumlar",Map.of("yorum",msg.getText()),r->{msg.clear();loadComments(base,comments);});})));}loadVideo(base,video);}
    private void clearVideo(){if(player!=null){player.dispose();player=null;}if(playingFile!=null){try{java.nio.file.Files.deleteIfExists(playingFile);}catch(java.io.IOException ignored){playingFile.toFile().deleteOnExit();}playingFile=null;}}
    private void loadVideo(String base,StackPane view){String access=token;int v=version,s=sessionVersion;workers.execute(()->{java.nio.file.Path file=null;try{byte[] bytes=send("GET",base+"/video",null,access).body();file=java.nio.file.Files.createTempFile("kampus-reel-",".mp4");file.toFile().deleteOnExit();java.nio.file.Files.write(file,bytes);final java.nio.file.Path local=file;Platform.runLater(()->{if(v!=version||s!=sessionVersion){try{java.nio.file.Files.deleteIfExists(local);}catch(java.io.IOException ignored){}return;}try{playingFile=local;player=new javafx.scene.media.MediaPlayer(new javafx.scene.media.Media(local.toUri().toString()));javafx.scene.media.MediaView mv=new javafx.scene.media.MediaView(player);mv.setFitWidth(570);mv.setFitHeight(350);mv.setPreserveRatio(true);view.getChildren().setAll(mv);player.setOnError(()->{if(v==version&&s==sessionVersion&&player!=null&&player.getError()!=null)note("Video oynatılamadı: "+player.getError().getMessage());});player.setOnReady(()->{if(v==version&&s==sessionVersion){player.play();call("POST",base+"/goruntule",null,r->{});}});}catch(Exception ex){clearVideo();view.getChildren().setAll(new Label("Video oynatılamadı: "+ex.getMessage()));}});}catch(Exception ex){if(file!=null)try{java.nio.file.Files.deleteIfExists(file);}catch(java.io.IOException ignored){}Platform.runLater(()->{if(v==version&&s==sessionVersion)view.getChildren().setAll(new Label("Video yüklenemedi: "+ex.getMessage()));});}});}
    private void upload(String path,boolean video,Map<String,String> fields,Runnable done){javafx.stage.FileChooser chooser=new javafx.stage.FileChooser();chooser.setTitle(video?"MP4 video seç":"Fotoğraf seç");chooser.getExtensionFilters().add(video?new javafx.stage.FileChooser.ExtensionFilter("MP4 video","*.mp4"):new javafx.stage.FileChooser.ExtensionFilter("JPEG / PNG","*.jpg","*.jpeg","*.png"));java.io.File file=chooser.showOpenDialog(root.getScene().getWindow());if(file==null)return;long limit=video?30_000_000L:5_000_000L;if(file.length()==0||file.length()>limit){note("Dosya boş veya boyut sınırını aşıyor.");return;}String access=token;int v=version,s=sessionVersion;note("Dosya yükleniyor…");workers.execute(()->{try{String boundary="Kampus"+java.util.UUID.randomUUID();java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();for(var entry:fields.entrySet())out.write(("--"+boundary+"\r\nContent-Disposition: form-data; name=\""+entry.getKey()+"\"\r\n\r\n"+entry.getValue()+"\r\n").getBytes(StandardCharsets.UTF_8));String lower=file.getName().toLowerCase(java.util.Locale.ROOT),mime=video?"video/mp4":lower.endsWith(".png")?"image/png":"image/jpeg",filename=video?"video.mp4":lower.endsWith(".png")?"photo.png":"photo.jpg";out.write(("--"+boundary+"\r\nContent-Disposition: form-data; name=\"dosya\"; filename=\""+filename+"\"\r\nContent-Type: "+mime+"\r\n\r\n").getBytes(StandardCharsets.UTF_8));java.nio.file.Files.copy(file.toPath(),out);out.write(("\r\n--"+boundary+"--\r\n").getBytes(StandardCharsets.UTF_8));var req=HttpRequest.newBuilder(URI.create("http://127.0.0.1:8080"+path)).timeout(Duration.ofSeconds(90)).header("Authorization","Bearer "+access).header("Content-Type","multipart/form-data; boundary="+boundary).POST(HttpRequest.BodyPublishers.ofByteArray(out.toByteArray())).build();var res=http.send(req,HttpResponse.BodyHandlers.ofString());if(res.statusCode()<200||res.statusCode()>=300)throw new IllegalStateException("HTTP "+res.statusCode()+" — Dosya yüklenemedi. Boyut ve biçimi kontrol et.");Platform.runLater(()->{if(v==version&&s==sessionVersion){done.run();note("Dosya yüklendi.");}});}catch(Exception ex){Platform.runLater(()->{if(v==version&&s==sessionVersion)note(ex.getMessage());});}});}

    private void reset(String heading,String sub){clearVideo();version++;body.getChildren().setAll(title(heading,"m-heading"),title(sub,"m-muted"));body.setAlignment(Pos.TOP_LEFT);if(root.getCenter() instanceof ScrollPane sc)sc.setVvalue(0);note("");}
    private Label title(String value,String css){Label l=new Label(value);l.getStyleClass().add(css);l.setWrapText(true);return l;}
    private Button btn(String name,Runnable action){Button b=new Button(name);b.setMinWidth(Region.USE_PREF_SIZE);b.setOnAction(e->action.run());return b;}
    private void note(String text){status.setText(text);}
    private void call(String method,String path,Object data,Consumer<JsonNode> done){
        final int view=version,session=sessionVersion;final String access=token;note("Sunucuya bağlanılıyor…");
        workers.execute(()->{try{JsonNode result=request(method,path,data,access);Platform.runLater(()->{if(view==version&&session==sessionVersion){note("");done.accept(result);}});}catch(Exception e){Platform.runLater(()->{if(view==version&&session==sessionVersion)note(e.getMessage());});}});
    }
    private JsonNode request(String method,String path,Object body,String access)throws Exception{byte[] bytes=send(method,path,body,access).body();return bytes.length==0?json.createObjectNode():json.readTree(bytes);}
    private HttpResponse<byte[]> send(String method,String path,Object data,String access)throws Exception{
        var b=HttpRequest.newBuilder(URI.create("http://127.0.0.1:8080"+path)).timeout(Duration.ofSeconds(15));if(access!=null)b.header("Authorization","Bearer "+access);if(data!=null)b.header("Content-Type","application/json");b.method(method,data==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(json.writeValueAsString(data)));var r=http.send(b.build(),HttpResponse.BodyHandlers.ofByteArray());if(r.statusCode()<200||r.statusCode()>=300){String message="";try{JsonNode error=json.readTree(r.body());message=error.path("mesaj").asText(error.path("message").asText(""));}catch(Exception ignored){}throw new IllegalStateException("HTTP "+r.statusCode()+(message.isBlank()?"":" — "+message));}return r;
    }
}
