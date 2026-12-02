# Google Play Console – form cevapları (RiseOn)

## 0. Satıcı mı tüccar mı?
**Tüccar (Trader).** Ücretli abonelik satıyorsun. AB'de iletişim bilgilerin mağazada görünür: risetheon@gmail.com kullan.

## 1. Hassas izinler (Uygulama içeriği → Hassas izin bildirimleri)
Her izin için "uygulamanın temel işlevi" olarak şunu yaz:

- **Kullanım erişimi (PACKAGE_USAGE_STATS):** Kullanıcı alarm görevini tamamlamadan telefon kullanmaya çalışırsa, hangi uygulamanın açık olduğunu anlayıp RiseOn'un görev ekranını öne getirmek için. Veri cihazdan çıkmaz, kaydedilmez.
- **Diğer uygulamaların üzerinde görüntüleme (SYSTEM_ALERT_WINDOW):** Alarm çaldığında görev ekranını kilit ekranı dahil üstte göstermek için. Uygulamanın temel özelliği (uyanma alarmı + egzersiz görevi).
- **Tam ekran bildirimi (USE_FULL_SCREEN_INTENT):** Alarm saatinde ekran kapalıyken alarm ekranını açmak için (alarm saati uygulaması gibi).
- **Tam zamanlı alarm (SCHEDULE_EXACT_ALARM / USE_EXACT_ALARM):** Kullanıcının belirlediği saatte alarmın tam zamanında çalması için. Temel işlev alarm.
- **Ön plan servisi (özel kullanım):** Alarm görevi tamamlanana kadar alarmın kesintisiz sürmesi ve görev takibi için. Süre: görev bitene kadar.
- **Kamera:** Hareket (squat, şınav vb.) tekrarlarını saymak için. Görüntü cihazda işlenir, kaydedilmez ve gönderilmez.
- **Konum:** Hava durumuna göre dışarıda yürüyüş/koşu önerisi için. İsteğe bağlı, izin verilmezse uygulama çalışır.
- **Bildirimler:** Alarm, hatırlatma ve koç mesajları için.

Video açıklaması istenirse: alarmın kurulması → çalması → görevin yapılması akışını ekran kaydıyla göster.

## 2. Veri güvenliği (Data safety)
Veri toplanıyor mu? **Evet.** Şifreli aktarım: **Evet.** Silme isteği yolu: **Evet** (uygulama içi "Hesabı sil" + https://alperenckyr.github.io/RiseON/delete.html).
Üçüncü taraflarla paylaşım: **Hayır** (Supabase, Anthropic, ElevenLabs "hizmet sağlayıcı" sayılır, paylaşım değil).

| Veri | Toplanıyor | Amaç | İsteğe bağlı |
|---|---|---|---|
| E-posta adresi | Evet | Hesap yönetimi | Hayır |
| Ad / kullanıcı adı | Evet | Uygulama işlevi (lig) | Hayır |
| Yaş, boy, kilo, cinsiyet | Evet | Uygulama işlevi (kişisel program) – Sağlık ve fitness | Hayır |
| Yaklaşık/kesin konum | Evet | Uygulama işlevi (hava) | Evet |
| Satın alma geçmişi | Evet | Uygulama işlevi (Pro doğrulama) | Hayır |
| Koç sohbet metni | Evet | Uygulama işlevi (AI koç) | Hayır |
| Fotoğraf/video | **Hayır** (kamera cihazda işlenir) | – | – |
| Reklam kimliği | Hayır | – | – |

Reklam var mı: **Hayır.**

## 3. Sağlık uygulamaları bildirimi
Kategori: **Fitness / egzersiz**. Tıbbi tanı veya tedavi iddiası yok. Uygulama içinde "tıbbi tavsiye değildir" uyarısı bulunsun.

## 4. Diğer
- Hedef kitle: **13+ (ya da 18+)**. Çocuklara yönelik değil.
- Reklam: yok. Haber uygulaması: hayır. Finansal özellik: hayır.
- İçerik derecelendirme: şiddet/cinsellik yok → herkes için uygun çıkar.
- Hesap silme URL: https://alperenckyr.github.io/RiseON/delete.html
- Gizlilik politikası: https://alperenckyr.github.io/RiseON/privacy.html
- Test hesabı (inceleme için): bir e-posta/şifre oluşturup "Uygulama erişimi" bölümüne yaz.

## 5. Abonelik oluşturma (AAB'yi yükledikten sonra)
Para kazanma → Ürünler → Abonelikler → Abonelik oluştur: Ürün kimliği **riseon_pro**.
Base plan 1: kimlik **aylik**, her ay, otomatik yenilenir, 400 ₺ (diğer ülkeler ≈ $4.99).
Base plan 2: kimlik **yillik**, her yıl, 3.499 ₺ (≈ $29.99). İkisini de **etkinleştir**.

## 6. Sunucu doğrulama için servis hesabı
1. Play Console → Kurulum → API erişimi → Google Cloud projesine bağla → Servis hesabı oluştur.
2. Servis hesabına JSON anahtarı üret (Cloud Console → IAM → Servis hesapları → Anahtarlar).
3. Play Console → Kullanıcılar ve izinler → servis hesabı e-postasını davet et: "Finansal verileri görüntüle" + "Siparişleri ve abonelikleri yönet".
4. Supabase → Edge Functions → Secrets → `GOOGLE_SA_JSON` = JSON dosyasının tüm içeriği.
