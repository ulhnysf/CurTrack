# CurTrack - Güncel Proje Durumu

Son güncelleme: 16.12.2026
Doğrulanan kaynak kodu commit'i: `5e190d4`
Durum: Uygulama işlevleri entegre edilmiş ve seçili nihai testler tamamlanmıştır. Git teslimi, sunum ve fiziksel rapor işlemleri henüz tamamlanmamıştır.

## Kapsam

| Alan | Durum |
|---|---|
| 10 yabancı para biriminin TRY karşılığı ve 3 altın fiyatı | Uygulandı |
| TRY dahil 11 para birimiyle döviz çevirici | Uygulandı |
| Arama, favoriler, günlük yüksek/düşük/değişim | Uygulandı |
| 13 varlık × 3 dönem (39 grafik), nokta inceleme | Uygulandı |
| Ön plan yenileme, fiyat zamanları, hata ve eskilik uyarıları | Uygulandı |
| Kalıcı fiyat/geçmiş önbelleği, altın ön hazırlığı | Uygulandı |
| Gündüz/gece temaları ve üç sekmeli navigasyon | Uygulandı |

Ortak sözleşme v1.1 tarihsel ortak başlangıç kapsamını korur. QAR, SAR, ZAR, altın, geçmiş grafikler ve çevrimdışı kapsam sonradan genişletilmiştir; `CONTRACT.md` değiştirilmemiştir.

## Git ve ekip

16.12.2026 tarihli Git fetch ve yerel kaynak commit'i sonrası gözlem:

| Dal | Son doğrulanan commit |
|---|---|
| main (yerel/uzak) | 911ea88 |
| develop (yerel/uzak) | 911ea88 |
| feature/ui (yerel/uzak) | 911ea88 |
| feature/shared-setup (yerel/uzak) | 04491f1 |
| feature/data (yerel/uzak) | c840b96 |
| integration/contingency (yerel) | 5e190d4 |

Entegre çalışan uygulama `integration/contingency` dalında bulunmaktadır. Son commit 21 kaynak/test dosyasını kapsar. Uzak depoya gönderim ve main/develop entegrasyonu henüz doğrulanmamıştır. Ekip arkadaşının yerel çalışması ve ortak altyapı PR'sinin güncel durumu ayrıca teyit edilmelidir. Dal verileri başka bir üyenin yerelde çalışmadığı anlamına gelmez; katkılar doğrulanmış geçmiş ve ekip beyanına göre raporlanmalıdır.

## Teknik ve işlevsel doğrulama

| Kontrol | Sonuç |
|---|---|
| Gradle / AGP / Kotlin | 9.9.4 / 9.5.3 / 2.4.21 |
| Android SDK (min / target / compile) | 26 / 37 / 37 |
| Birim testleri | 200/200, 22 test sınıfı |
| Gold ViewModel birim testleri | 17/17 (200 teste dahil) |
| Pixel_8_Pro, Android 16/API 36, 4 KB | 16/16 seçili cihaz testi |
| Medium_Phone, Android 15/API 35, 16 KB | 16/16 seçili cihaz testi |
| OfflineHistoryCoverageTest | Her iki cihazda 39/39 kalıcı çizilebilir grafik |
| Altın ön hazırlama | Her iki cihazda sekme açılmadan 3/3 fiyat kalıcı önbellekte |
| Çevrimdışı soğuk başlangıç | Altın önbelleği SHA-256 korunumu doğrulandı |
| Bağlantı geri geldiğinde toparlanma | Medium'da uygulama açıkken otomatik toparlanma doğrulandı |
| Gündüz/gece ve çevrimdışı görünüm | Temsilî ekranlarla kontrol edildi |
| Debug / Release derleme | Başarılı |
| Debug / Release Lint | Her birinde 0 hata, 20 uyarı |
| Paket hizalama, manifest ve imza | İlgili kontroller tamamlandı; release imzasız |
| Gradle Wrapper | Resmi JAR özeti ve dağıtım yapılandırması eşleşti |

Her cihazdaki 16 test, 15 yerel test ile 39 grafiği kapsayan tek geçmiş testinden oluşur. Önceden hazırlanmamış çevrimdışı ilk kurulum için grafik garantisi yoktur. Emülatör testleri fiziksel cihaz ve bütün API seviyeleri doğrulaması değildir.

### Kısa performans ölçümü (Pixel 8 Pro emülatörü)

Soğuk başlangıç 1253 ms; 3831 çizilen karede 297 janky kare (%7,75); PSS 87928 → 97553 KB. Ölçüm sırasında aynı süreçte çökme logu gözlenmedi. Bu tek emülatör ölçümü kapsamlı benchmark veya bellek sızıntısının bulunmadığının kanıtı değildir.

## Güvenlik ve veri sınırları

16.12.2026 tarihinde 260 benzersiz Maven paket-sürüm çifti OSV ile tarandı. Uygulama ve test kapsamındaki 150 çiftte eşleşme yok; derleme araçlarında 6 pakette 7 bildirim açık. 36 erişilebilir commit ve mevcut kaynak dosyalarında yapılan kalıp tabanlı gizli bilgi taramasında eşleşme, şüpheli dosya adı veya okuma hatası bulunmadı. İkili dosyaların metin taraması sınırlıdır. Nihai repo yayımlanmadan önce güvenlik kontrolünün güncellenmesi gerekir.

biquote ana sağlayıcıdır; fiyatlar gösterge niteliğindedir. Verinin ürün içinde gösterilmesi ve önbelleklenmesi sağlayıcı koşullarına tabidir, ham veri dağıtımı yapılmaz. Yedek API uygulanmış değildir; kalıcı önbellek ayrı bir hata yönetimi mekanizmasıdır. Ayrıntı: [SECURITY_REVIEW.md](SECURITY_REVIEW.md).

## Kalan teslim işleri

- [ ] Proje belgelerinin ve son kaynak commit'inin GitHub entegrasyonu.
- [ ] Ekip ve PR durumunun teyidi; doğru teslim dallarında çalışır kodun bulunması.
- [ ] Derleme güvenlik bulguları için desteklenen kararlı güncellemelerin tekrar değerlendirilmesi; varsa düzeltme sonrası test.
- [ ] Nihai Git gizli bilgi/izin kontrolü ve GitHub teslim erişimi.
- [ ] Canlı uygulama sunumu provası ve gerçek ekran görüntüleri.
- [ ] Fiziksel proje raporu.
- [ ] GitHub deposunun teslim için herkese açılması ve bağlantının doğrulanması.

## Teslim takvimi

- 17.12.2026: Canlı uygulama sunumu (proje planındaki tarih).
- 30.12.2026 saat 17.00: Fiziksel proje raporu.
- 31.12.2026 saat 23.59: GitHub teslimi.
