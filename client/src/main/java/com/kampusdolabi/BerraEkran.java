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
    public Parent giris(Consumer<String> onLogin) {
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
        form.getStyleClass().add("auth-card"); form.setMaxWidth(410);form.setPrefWidth(410);
        Label intro=new Label("Kampüste paylaşımın yeni hali");intro.getStyleClass().add("page-title");intro.setWrapText(true);
        Label copy=new Label("Dolabındaki fazlalıklara yeni bir hikâye yaz. Satın al, kirala, takas et ve kampüs topluluğuna katıl.");copy.getStyleClass().add("subtitle");copy.setWrapText(true);
        VBox hero=new VBox(18,intro,copy,new Label("SATIŞ  •  KİRALAMA  •  TAKAS"));hero.getStyleClass().add("login-hero");hero.setPrefWidth(330);hero.setMaxWidth(330);hero.setMinHeight(350);hero.setAlignment(Pos.CENTER_LEFT);
        FlowPane layout=new FlowPane(24,24,hero,form);layout.setAlignment(Pos.CENTER);body.setAlignment(Pos.TOP_CENTER);body.getChildren().add(layout);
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
    }
    private void verifyEmail() {
        page("E-posta doğrulama","Kod iste ve öğrenci e-postanı doğrula.");TextField e=field("E-posta"),c=field("6 haneli kod");
        body.getChildren().addAll(e,c,button("Kod gönder",()->post("/api/auth/kod-gonder",map("email",e.getText().trim()),null)),button("Doğrula",()->call("POST","/api/auth/email-dogrula",map("email",e.getText().trim(),"kod",c.getText().trim()),r->{note(r.path("mesaj").asText("Doğrulandı"),false);})),button("Girişe dön",this::loginView));
    }
    private void resetPassword() {
        page("Şifre yenileme","E-posta koduyla yeni şifre belirle.");TextField e=field("E-posta"),c=field("6 haneli kod");PasswordField p=password("Yeni şifre"),p2=password("Yeni şifre tekrar");
        body.getChildren().addAll(e,c,p,p2,button("Kod gönder",()->post("/api/auth/sifremi-unuttum",map("email",e.getText().trim()),null)),button("Şifreyi değiştir",()->{var d=map("email",e.getText().trim(),"kod",c.getText().trim(),"yeniSifre",p.getText(),"yeniSifreTekrar",p2.getText());p.clear();p2.clear();post("/api/auth/sifre-sifirla",d,null);}),button("Girişe dön",this::loginView));
    }
    private boolean admin(){return Set.of("ADMIN","SUPER_ADMIN").contains(session.path("rol").asText());}
    private boolean active(){return session.path("emailDogrulandi").asBoolean()&&"AKTIF".equals(session.path("hesapDurumu").asText());}
    private void dashboard(){
        VBox nav=new VBox(8);nav.getStyleClass().add("sidebar");nav.setPrefWidth(220);nav.setMinWidth(190);
        Label brand=new Label("KAMPÜS DOLABI");brand.getStyleClass().add("brand");
        nav.getChildren().addAll(brand,new Label(session.path("kullaniciAdi").asText()),new Label(session.path("rol").asText()),button("Genel bakış",this::home));
        if(admin()) nav.getChildren().addAll(button("Kullanıcı yönetimi",this::adminUsers),button("İçerik moderasyonu",this::adminContent),button("Şikâyet yönetimi",()->complaints(true)),button("İtiraz yönetimi",this::adminAppeals));
        else if(active()) nav.getChildren().addAll(button("Sanal cüzdan",this::wallet),button("Satış ve siparişler",this::sales),button("Kiralama",this::rentals),button("Mesajlar",this::messages),button("Bildirimler",this::notifications),button("Şikâyetler",()->complaints(false)));
        else if(session.path("emailDogrulandi").asBoolean()&&"KISITLI".equals(session.path("hesapDurumu").asText()))nav.getChildren().add(button("Şikâyetler",()->complaints(false)));
        Region spacer=new Region();VBox.setVgrow(spacer,Priority.ALWAYS);nav.getChildren().addAll(spacer,button(logoutOnBack?"Çıkış yap":"← Kampüs vitrinine dön",()->{if(logoutOnBack)call("POST","/api/auth/cikis",null,r->{token=null;back.run();});else{token=null;back.run();}}));
        root.setLeft(nav); home();
    }
    private void home(){page(admin()?"Yönetim paneli":"İşlem merkezi", "Hoş geldin, "+session.path("kullaniciAdi").asText()+". Sol menüden bir işlem seç.");body.getChildren().addAll(new Label("Hesap durumu: "+session.path("hesapDurumu").asText()),new Label("E-posta doğrulandı: "+(session.path("emailDogrulandi").asBoolean()?"Evet":"Hayır")));if(admin())call("GET","/api/admin/yetkilerim",null,r->body.getChildren().add(new Label("Yetkiler: "+r.path("yetkiKodlari").toString())));else if(!active())body.getChildren().add(new Label("İşlemler için aktif, doğrulanmış öğrenci hesabı gerekir."));}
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
    private void messages(){page("Mesajlar","Özel sohbetler • metin mesajları");TextField user=field("Diğer öğrenci no"),text=field("Mesaj yaz");TableView<JsonNode> chats=table("id:Sohbet","kullanici_adi:Kullanıcı","diger_kullanici_id:Kullanıcı no","okunmamis_bildirim_sayisi:Yeni","son_mesaj_tarihi:Son mesaj");chats.setPrefHeight(185);TableView<JsonNode> msgs=table("gonderen_id:Gönderen","icerik:Mesaj","gonderilme_tarihi:Tarih");Runnable refresh=()->load(chats,"/api/sohbetler");Runnable read=()->load(msgs,"/api/sohbetler/"+selected(chats,"id")+"/mesajlar");
        chats.getSelectionModel().selectedItemProperty().addListener((o,x,y)->{msgs.getItems().clear();});
        body.getChildren().addAll(row(user,button("Sohbet aç",()->post("/api/sohbetler",map("kullaniciId",id(user)),refresh)),button("Yenile",refresh)),chats,row(button("Mesajları göster",read),button("Okundu",()->post("/api/sohbetler/"+selected(chats,"id")+"/oku",null,refresh))),msgs,row(text,button("Gönder",()->{long n=selected(chats,"id");String m=text.getText();post("/api/sohbetler/"+n+"/mesajlar",map("icerik",m),()->{text.clear();load(msgs,"/api/sohbetler/"+n+"/mesajlar");});}),button("Sessize al",()->call("PUT","/api/sohbetler/"+selected(chats,"id")+"/sessiz",map("aktif",true),r->refresh.run())),button("Sesi aç",()->call("PUT","/api/sohbetler/"+selected(chats,"id")+"/sessiz",map("aktif",false),r->refresh.run()))));refresh.run();}
    private void notifications(){page("Bildirimler","Mesaj bildirimlerini görüntüle ve yönet.");TableView<JsonNode> t=table("id:No","baslik:Başlık","icerik:İçerik","okundu:Okundu","olusturma_tarihi:Tarih");CheckBox unread=new CheckBox("Sadece okunmamış");Label count=new Label();Runnable refresh=()->call("GET","/api/bildirimler/okunmamis",null,r->{count.setText("Okunmamış: "+r.path("sayi").asText());load(t,"/api/bildirimler?sadeceOkunmamis="+unread.isSelected());});body.getChildren().addAll(count,row(unread,button("Yenile",refresh),button("Okundu",()->post("/api/bildirimler/"+selected(t,"id")+"/oku",null,refresh)),button("Tümünü oku",()->post("/api/bildirimler/tumunu-oku",null,refresh))),t,row(button("Mesaj bildirimi kapat",()->call("PUT","/api/bildirimler/tercihler/mesaj",map("aktif",false),r->note("Tercih kaydedildi.",false))),button("Mesaj bildirimi aç",()->call("PUT","/api/bildirimler/tercihler/mesaj",map("aktif",true),r->note("Tercih kaydedildi.",false)))));refresh.run();}
    private void complaints(boolean admin){page(admin?"Şikâyet yönetimi":"Şikâyetler","Gerekçeli şikâyet ve itiraz işlemleri.");TableView<JsonNode> t=table("id:No","sikayet_eden_id:Başvuran","sikayet_edilen_id:Hedef","sikayet_turu:Tür","aciklama:Açıklama","durum:Durum","karar:Karar","karar_aciklamasi:Gerekçe","itiraz_durumu:İtiraz");String path=admin?"/api/admin/sikayetler":"/api/sikayetler";Runnable refresh=()->load(t,path);body.getChildren().addAll(t,row(button("Yenile",refresh),button("Detay",()->detail(selectedRow(t)))));
        if(admin){ComboBox<String> karar=choose("KABUL_EDILDI","KISMEN_KABUL_EDILDI","REDDEDILDI");body.getChildren().add(row(button("İncelemeye al",()->post(path+"/"+selected(t,"id")+"/incele",null,refresh)),karar,button("Karar ver",()->{long n=selected(t,"id");String reason=ask("Karar gerekçesi");if(reason!=null)post(path+"/"+n+"/karar",map("karar",karar.getValue(),"aciklama",reason),refresh);})));
        }else{TextField user=field("Şikâyet edilen öğrenci no"),ilan=field("İlan no (isteğe bağlı)");ComboBox<String> tur=choose("DIGER","DOLANDIRICILIK","YANILTICI_ILAN","UYGUNSUZ_ICERIK","HAKARET_TACIZ","BULUSMAYA_GELMEME","GIZLI_KUSUR","URUN_HASARI","GEC_IADE","IADE_ETMEME","ODEME_SORUNU");if(active())body.getChildren().add(row(user,ilan,tur,button("Şikâyet oluştur",()->{String reason=ask("Şikâyet açıklaması");if(reason!=null)post(path,map("sikayetEdilenId",id(user),"ilanId",ilan.getText().isBlank()?null:id(ilan),"sikayetTuru",tur.getValue(),"aciklama",reason),refresh);})));body.getChildren().add(button("İtiraz et",()->{long n=selected(t,"id");String reason=ask("İtiraz açıklaması");if(reason!=null)post(path+"/"+n+"/itiraz",map("aciklama",reason),refresh);}));}refresh.run();}
    private void adminAppeals(){page("İtiraz yönetimi","İlk kararı veren yönetici itirazı sonuçlandıramaz.");TableView<JsonNode> t=table("itiraz_id:İtiraz","id:Şikâyet","karar:İlk karar","itiraz_aciklamasi:Açıklama","itiraz_durumu:Durum","itiraz_karari:Sonuç");String p="/api/admin/itirazlar";Runnable refresh=()->load(t,p);ComboBox<String> decision=choose("KARAR_ONANDI","KARAR_DEGISTIRILDI","KARAR_IPTAL_EDILDI"),newDecision=choose("KABUL_EDILDI","KISMEN_KABUL_EDILDI","REDDEDILDI");body.getChildren().addAll(t,row(decision,newDecision,button("Sonuçlandır",()->{long n=selected(t,"itiraz_id");String reason=ask("İtiraz karar gerekçesi");if(reason!=null)post(p+"/"+n+"/karar",map("karar",decision.getValue(),"yeniKarar","KARAR_DEGISTIRILDI".equals(decision.getValue())?newDecision.getValue():null,"aciklama",reason),refresh);}),button("Yenile",refresh),button("Detay",()->detail(selectedRow(t)))));refresh.run();}
    private void adminUsers(){page("Kullanıcı yönetimi","Hesapları incele ve gerekçeli geçici yaptırım uygula.");TableView<JsonNode> t=table("id:No","kullaniciAdi:Kullanıcı","ad:Ad","soyad:Soyad","rol:Rol","hesapDurumu:Durum","guvenPuani:Güven");TextField search=field("Kullanıcı ara");String p="/api/admin/kullanicilar";Runnable refresh=()->load(t,p+"?boyut=100&arama="+java.net.URLEncoder.encode(search.getText(),java.nio.charset.StandardCharsets.UTF_8));ComboBox<String> tur=choose("UYARI","ISLEM_KISITLAMASI","HESAP_ASKIYA_ALMA"),days=choose("1","3","7","15","30");body.getChildren().addAll(row(search,button("Ara / yenile",refresh)),t,row(button("Detay",()->call("GET",p+"/"+selected(t,"id"),null,this::detail)),button("Yaptırımlar",()->call("GET",p+"/"+selected(t,"id")+"/yaptirimlar",null,this::detail)),tur,days,button("Uygula",()->{long n=selected(t,"id");String reason=ask("Yaptırım nedeni");if(reason!=null&&confirm("Yaptırım uygulanacak. Onaylıyor musun?"))post(p+"/"+n+"/yaptirimlar",map("yaptirimTuru",tur.getValue(),"sureGun","UYARI".equals(tur.getValue())?null:Integer.parseInt(days.getValue()),"neden",reason),refresh);}),button("Yaptırım kaldır",()->{long n=selected(t,"id");String no=ask("Yaptırım no");if(no==null)return;long y=Long.parseLong(no);String reason=ask("Kaldırma gerekçesi");if(reason!=null)post(p+"/"+n+"/yaptirimlar/"+y+"/kaldir",map("gerekce",reason),refresh);})));refresh.run();}
    private void adminContent(){page("İçerik moderasyonu","İlan, Reels ve yorumları incele, gizle veya geri yükle.");ComboBox<String> type=choose("ILAN","REELS","ILAN_YORUM","REELS_YORUM");TableView<JsonNode> t=table("id:No","kullaniciAdi:Kullanıcı","baslik:Başlık","aciklama:Açıklama","mevcutDurum:Durum","adminGizlendi:Gizli");String p="/api/admin/icerikler/";Runnable refresh=()->load(t,p+type.getValue()+"?boyut=100");type.setOnAction(e->refresh.run());body.getChildren().addAll(row(type,button("Yenile",refresh),button("Detay",()->call("GET",p+type.getValue()+"/"+selected(t,"id"),null,this::detail))),t,row(button("Gizle",()->moderate(t,p+type.getValue(),true,refresh)),button("Geri yükle",()->moderate(t,p+type.getValue(),false,refresh))));refresh.run();}
    private void moderate(TableView<JsonNode> t,String p,boolean hide,Runnable refresh){long n=selected(t,"id");String reason=ask("Moderasyon gerekçesi");if(reason!=null)post(p+"/"+n+"/moderasyon",map("gizle",hide,"gerekce",reason),refresh);}
    private void page(String title,String subtitle){body=new VBox(14);body.setPadding(new Insets(28,30,28,30));Label h=new Label(title);h.getStyleClass().add("page-title");Label sub=new Label(subtitle);sub.setWrapText(true);sub.getStyleClass().add("subtitle");body.getChildren().addAll(h,sub);ScrollPane sc=new ScrollPane(body);sc.setFitToWidth(true);body.setMinWidth(0);root.setCenter(sc);}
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
    private void note(String msg,boolean error){status.setText(msg);status.setStyle(error?"-fx-text-fill: #a33232;":"-fx-text-fill: #41634b;");}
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
