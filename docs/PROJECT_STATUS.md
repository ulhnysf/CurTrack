# CurTrack - Güncel Proje Durumu

Son güncelleme: 17.12.2026
Doğrulanan uygulama ve derleme yapılandırması commit'i: `a198fb6`
Durum: Uygulama işlevleri entegre edilmiş; nihai otomatik ve manuel kontroller, derleme güvenlik iyileştirmesi ve ilgili yeniden doğrulamalar tamamlanmıştır. Git teslimi, sunum ve fiziksel rapor işlemleri henüz tamamlanmamıştır.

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

17.12.2026 tarihli yerel ve uzak depo kontrollerinde gözlenen durum:

| Dal | Son doğrulanan commit |
|---|---|
| main (yerel/uzak) | 911ea88 |
| develop (yerel/uzak) | 911ea88 |
| feature/ui (yerel/uzak) | 911ea88 |
| feature/shared-setup (yerel/uzak) | 04491f1 |
| feature/data (yerel/uzak) | c840b96 |
| integration/contingency (yerel, doğrulanan kaynak) | a198fb6 |

Entegre çalışan uygulama `integration/contingency` dalında bulunmaktadır. Derleme sınıf yolu güvenlik iyileştirmesi `a198fb6` commit'inde uygulanmıştır. Bu gözlemde uzak depoya entegrasyon dalının gönderimi ve main/develop entegrasyonu henüz yapılmamıştır. Ortak altyapı PR #1 açıktır ve ekip onayı beklenmektedir. Dal verileri başka bir üyenin yerelde çalışmadığı anlamına gelmez; katkılar doğrulanmış geçmiş ve ekip beyanına göre raporlanmalıdır.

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
| Manuel görsel ve işlevsel kontroller | Pixel 8 Pro ve Medium Phone üzerinde ayrı ayrı 21/21 başarılı |
| Debug / Release / AndroidTest derleme | Başarılı |
| Debug / Release Lint | Her birinde 0 hata, 20 uyarı |
| Paket hizalama, manifest ve imza | Üç APK ZIP hizalama başarılı; 8 kütüphane girdisi ve 24 PT_LOAD segmenti başarılı; debug/test v2 imzalı, release imzasız |
| Gradle Wrapper | Resmi JAR özeti ve dağıtım yapılandırması eşleşti |

Her cihazdaki 16 test, 15 yerel test ile 39 grafiği kapsayan tek geçmiş testinden oluşur. Önceden hazırlanmamış çevrimdışı ilk kurulum için grafik garantisi yoktur. Emülatör testleri fiziksel cihaz ve bütün API seviyeleri doğrulaması değildir.

### Kısa performans ölçümü (Pixel 8 Pro emülatörü)

Soğuk başlangıç 1253 ms; 3831 çizilen karede 297 janky kare (%7,75); PSS 87928 → 97553 KB. Ölçüm sırasında aynı süreçte çökme logu gözlenmedi. Bu tek emülatör ölçümü kapsamlı benchmark veya bellek sızıntısının bulunmadığının kanıtı değildir.

## Güvenlik ve veri sınırları

16.12.2026 tarihli nihai OSV taramasında 261 benzersiz Maven paket-sürüm çiftinin tamamı sorgulandı; uygulama, test ve derleme kapsamlarında eşleşme bulunmadı. Önceki yedi bildirimin pozitif kontrolleri doğru sonuç verdi ve güncel bağımlılık grubunda yeniden tespit edilmedi. AGP 9.5.3 korunmuş, geçişli derleme bağımlılıkları için geçici sürüm sabitlemeleri uygulanmış ve test edilmiştir. Sonuç, tarama tarihindeki bilinen bildirilerle sınırlıdır.

Kaynak metinleri, Git geçmişi, dosya adları ve benzersiz takipli ikili dosyalar incelendi. Hassas kimlik, erişim anahtarı veya benzeri gizli veri desenlerine ilişkin ek bulgu tespit edilmedi; standart Git yazar bilgileri geçmişte bulunabilir. Yalnızca kaynak ve gerekli belgeler paylaşılacaktır; yerel ayarlar, önbellekler, derleme çıktıları, ham piyasa verisi ve doğrulama logları depo dışında tutulur. Nihai yayımlama öncesinde değişen içerik ve uzak depo tekrar kontrol edilir.

biquote ana sağlayıcıdır; fiyatlar gösterge niteliğindedir. Verinin ürün içinde gösterilmesi ve önbelleklenmesi sağlayıcı koşullarına tabidir, ham veri dağıtımı yapılmaz. Yedek API uygulanmış değildir; kalıcı önbellek ayrı bir hata yönetimi mekanizmasıdır. Ayrıntı: [SECURITY_REVIEW.md](SECURITY_REVIEW.md).

## Kalan teslim işleri

- [ ] Proje belgelerinin ve son kaynak commit'inin GitHub entegrasyonu.
- [ ] Ekip ve PR durumunun teyidi; doğru teslim dallarında çalışır kodun bulunması.
- [x] Geçici derleme bağımlılığı güvenlik iyileştirmesi ve ilgili yeniden doğrulamalar.
- [ ] Nihai Git gizli bilgi/izin kontrolü ve GitHub teslim erişimi.
- [ ] Canlı uygulama sunumu provası ve gerçek ekran görüntüleri.
- [ ] Fiziksel proje raporu.
- [ ] GitHub deposunun teslim için herkese açılması ve bağlantının doğrulanması.

## Teslim takvimi

- 17.12.2026: Canlı uygulama sunumu (proje planındaki tarih).
- 30.12.2026 saat 17.00: Fiziksel proje raporu.
- 31.12.2026 saat 23.59: GitHub teslimi.
