# RiseOn – Senin yapman gerekenler (sırayla)

## A. Şimdi (10 dk)
1. GitHub → Releases → `son-surum` → **RiseOn.apk** indir, eskisinin üstüne kur. Giriş yap.
2. Profil (sağ üst kafa simgesi) → e-postanın yanında **"Pro aktif"** yazmalı. Yazmıyorsa o satırı bana yaz.
3. Alarm sekmesi → **Alarm izinleri** kartındaki 3 düğmeyi sırayla aç (Üstte göster, Tam ekran bildirim, Pil kısıtlaması yok).
4. Alarmı 2 dk sonraya kur → **Kaydet** → uygulamayı son uygulamalardan kapat → alarmın çalmasını bekle. Çalmazsa saatin altındaki "Telefonda planlandı … Son: …" satırını bana yaz.

## B. Supabase (bitti / senin işin kalmadı)
- Tablo izinleri düzeltildi (profil okuma/yazma, puan tablosu). Kayıt: `riseon-server/supabase/migrations/005_izinler.sql`
- `verify-purchase` fonksiyonu yüklendi.
- `ANTHROPIC_API_KEY` ekli.
- E-posta gelmiyorsa: Authentication → Emails → SMTP Settings → özel SMTP (Resend veya Brevo). Yerleşik servis saatte çok az e-posta yollar.

## C. Google Play Console (sırayla)
1. Uygulama oluştur → ad: RiseOn, dil Türkçe, uygulama, ücretsiz.
2. Uygulama içeriği formları: `PLAY_FORMLARI.md` dosyasındaki cevapları kopyala (hassas izinler, Data safety, sağlık, hedef kitle).
3. Gizlilik: https://alperenckyr.github.io/RiseON/privacy.html — Hesap silme: https://alperenckyr.github.io/RiseON/delete.html
4. Mağaza sayfası: `store/` klasöründeki metinler, 512 ikon, öne çıkan görsel, 5 ekran görüntüsü.
5. Test → Kapalı test → yeni sürüm → **RiseOn.aab** yükle → test kullanıcılarına e-posta listesi ekle (12 kişi) → incelemeye gönder.
6. AAB yüklendikten sonra: Para kazanma → Abonelikler → `riseon_pro` oluştur; base plan `aylik` (400 ₺) ve `yillik` (3.499 ₺); ikisini etkinleştir. "Diğer ülkelere otomatik dönüştür" açık olsun.
7. Satıcı türü sorusu: **Tüccar (Trader)**.

## D. Ödemenin sunucuda çalışması için (abonelikten sonra)
1. Play Console → Kurulum → API erişimi → Google Cloud projesi bağla → servis hesabı oluştur.
2. Cloud Console → IAM → Servis hesapları → Anahtarlar → JSON anahtarı oluştur.
3. Play Console → Kullanıcılar ve izinler → servis hesabı e-postasını davet et (Finansal verileri görüntüle + Siparişleri ve abonelikleri yönet).
4. Supabase → Edge Functions → Secrets → `GOOGLE_SA_JSON` = JSON dosyasının **tüm içeriği**. (Bunu sadece sen yapıştır.)

## E. Para / yasal
- Üretime çıkmadan önce mali müşavire danış (Bağ-Kur, gelir vergisi, şahıs / şirket).
- Anthropic: aylık harcama limiti koy, bakiye 5 dolar yeter.
- Reklam (AdMob) ve yapay zekâ sesi (ElevenLabs) sonraki sürüme bırakıldı.

## F. Kapalı test (14 gün)
- 12 test kullanıcısı bul, hepsi Play'den indirip 14 gün yüklü tutsun.
- 14 gün dolunca Play Console → Üretim erişimi iste.

## G. Güvenlik güncellemesi (4 Aralık) — senin yapacağın tek şey
Supabase'te `coach` fonksiyonunu güncelle: Edge Functions → coach → Code → `riseon-server.zip` içindeki
`supabase/functions/coach/index.ts` dosyasının içeriğini yapıştır → Deploy.
(Girdi boyutu sınırı ve kullanıcı başına günde 80 koç isteği sınırı gelir. Veritabanı kısmı zaten uygulandı.)
