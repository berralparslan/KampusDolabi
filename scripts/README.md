# Windows baslatma ve test araclari

Proje kok klasorunde PowerShell acin. JDK 25, Maven, MySQL Server 8 ve SQL semasi hazir olmalidir. `kampus_user` kullanicisinin yerel veritabanina gerekli yetkileri olmalidir.

MySQL Workbench sorgusu: `SELECT id, ad FROM kampus_dolabi.universiteler;` BAIBU satirinin ID degerini kullanin.

## Terminal 1: Sunucu

```powershell
Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass
.\scripts\Sunucu.ps1 -Demo
```

`-Demo` SMTP teslimatini kapatmak yerine erisilemeyen bir yerel SMTP adresi kullanir; dogrulama, sifre sifirlama ve admin OTP e-postalari gonderilemez. Guvenlik kodu degismez. Gercek SMTP ile calismak icin `-Demo` olmadan calistirin ve istenen ayarlari girin (STARTTLS, genellikle 587).

## Terminal 2: Istemci

```powershell
Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass
.\scripts\Istemci.ps1 -BerraPreview
```

Ortak JavaFX entegrasyonu tamamlandiginda `-BerraPreview` olmadan calistirin.

## Testler

Sunucu ve istemciyi once durdurun. Yalnizca gelistirme/test veritabani kullanin.

```powershell
.\scripts\Test.ps1
```

Test betigi gercek SMTP kullanmaz; gercek e-posta teslimat testi degildir. SMTP hatasi beklemeyen testler varsa ayri bir test posta saglayicisi gerekir. Sifreler dosyalara yazilmaz, ancak terminal oturumu ortaminda kalir. Is bitince terminali kapatin. Demo ve gercek SMTP arasinda gecis icin sunucuyu yeniden baslatin.
