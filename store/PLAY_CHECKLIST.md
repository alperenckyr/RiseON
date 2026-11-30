# Eve gelince yapılacaklar (sırayla)
1. Play Console hesabı (25 USD) ve kimlik doğrulama.
2. İmza anahtarı: bir kez üret, GitHub Secrets'a koy (aşağıda komutlar).
3. Actions çalışınca Releases sayfasında RiseOn.aab oluşur. Play Console → Üretim/Kapalı test → yükle.
4. Mağaza girişi: store/store_listing_tr.md, store/screenshots/*.png, store/feature_graphic_1024x500.png, store/icon_512.png.
5. Uygulama içeriği formları: Gizlilik politikası URL, Hesap silme URL, Data safety, Reklam yok, Hedef kitle 13+, İçerik derecelendirme.
6. Hassas izin formları (Play inceler):
   - Kullanım erişimi (PACKAGE_USAGE_STATS) + üstte gösterme: "Kullanıcının seçtiği sosyal medya uygulamalarının süresini ölçüp sınır aşılınca spor görevi göstermek, özellik tamamen isteğe bağlı."
   - Tam ekran bildirim ve tam zamanlı alarm: "Çalar saat uygulaması, alarm çalınca ekranı açar."
   - Ön plan servisi (special use): "Sosyal medya süre sınırı ve su hatırlatıcısı."
7. Yeni kişisel hesap: 12 test kullanıcı ile 14 gün kapalı test, sonra üretim başvurusu.

## İmza anahtarı (bilgisayarda bir kez)
keytool -genkeypair -v -keystore riseon-upload.jks -alias riseon -keyalg RSA -keysize 2048 -validity 10000
(şifreyi not al; dosyayı ve şifreyi SAKLA, yedekle)
base64 -w0 riseon-upload.jks   (Mac: base64 -i riseon-upload.jks)
GitHub → depo → Settings → Secrets and variables → Actions → New secret:
  KEYSTORE_B64 = yukarıdaki base64 çıktısı
  KEYSTORE_PASSWORD = şifre
(Alias "riseon" olmalı.) Play App Signing'i açık bırak; yüklediğin anahtar "upload key" olur, kaybedersen Google sıfırlar.
