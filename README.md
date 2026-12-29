# CurTrack

Anlık döviz takip, döviz çevirici, altın fiyatları ve geçmiş fiyat grafikleri sunan Android uygulaması. Mobil Sistemlerde Uygulama Geliştirme dersi kapsamında Kotlin ve Jetpack Compose ile geliştirilmiştir.

## Uygulama ekranları

| Kurlar | Altın | Çevirici |
| :---: | :---: | :---: |
| <img src="docs/screenshots/curtrack-kurlar.png" alt="Kurlar: döviz arama, favoriler ve ayrıntılı kur kartı" width="260"> | <img src="docs/screenshots/curtrack-altin.png" alt="Altın: gram altın fiyatı ve günlük istatistikler" width="260"> | <img src="docs/screenshots/curtrack-cevirici.png" alt="Çevirici: USD ile TRY arasında gösterge kuru üzerinden dönüşüm" width="260"> |

Gerçek CurTrack ekran görüntüleri, 16.12.2026 tarihli Pixel 8 Pro (API 36) emülatör doğrulamasından alınmıştır. Görüntülerdeki fiyatlar çekim anına aittir; güncel kur olarak kullanılmamalıdır. Veri sağlayıcısı: [biquote](https://biquote.io/).

### Geçmiş fiyat grafikleri

| USD/TRY — 1 ay (1A) | Gram altın — 1 ay (1A) |
| :---: | :---: |
| <img src="docs/screenshots/curtrack-doviz-grafik.webp" alt="USD/TRY ayrıntı ekranı: bir aylık alan grafiği ve dönem değişimi" width="300"> | <img src="docs/screenshots/curtrack-altin-grafik.webp" alt="Gram altın ayrıntı ekranı: bir aylık alan grafiği ve dönem değişimi" width="300"> |

29.12.2026 tarihli gerçek uygulama ekranları. Her iki grafik de 30.11.2026–29.12.2026 kayıt aralığını (UTC) ve alan gösterimini örnekler. Görüntülerdeki fiyatlar çekim tarihine ait gösterge değerleridir.

## Projenin amacı

Farklı para birimlerinin TRY karşılıklarını takip etmek, geçerli gösterge kurlarıyla dönüşüm yapmak ve geçmiş piyasa verisini anlaşılır bir mobil arayüzde incelemek. Bağlantı kesildiğinde son geçerli kayıtları korumak ve kullanıcının verinin güncelliğini değerlendirebilmesini sağlamak.

## Özellikler

- **Kurlar:** 10 yabancı para biriminin TRY karşılığı, alış, satış ve gösterge kuru; günlük yüksek/düşük ve değişim; arama, kalıcı favoriler ve açılır ayrıntılar.
- **Altın:** Gram, ons ve çeyrek altın; gösterge fiyatı, alış/satış, fiyat kaynağı ve günlük istatistikler.
- **Çevirici:** TRY dahil 11 para birimi arasında orta fiyat üzerinden dönüşüm; miktar doğrulaması ve kaynak/hedef değişimi.
- **Grafikler:** 13 varlık için 1 gün (1G), 5 gün (5G) ve 1 ay (1A) olmak üzere 39 varlık-dönem birleşimi; çizgi/alan gösterimi ve veri noktası inceleme.
- Ön planda otomatik yenileme, manuel yenileme, piyasa durumu, gerçek fiyat zamanı, ağ/API hataları ve kalıcı çevrimdışı önbellek.
- Gündüz/gece teması ve Kurlar, Altın, Çevirici sekmeleri.

### Desteklenen para birimleri

| Kod | Para birimi |
|---|---|
| TRY | Türk lirası |
| USD | Amerikan doları |
| EUR | Euro |
| GBP | İngiliz sterlini |
| JPY | Japon yeni |
| CHF | İsviçre frangı |
| CAD | Kanada doları |
| AUD | Avustralya doları |
| QAR | Katar riyali |
| SAR | Suudi Arabistan riyali |
| ZAR | Güney Afrika randı |

Altın sembolleri: `HASTRY_HKN` (TRY/gram), `XAUUSD` (USD/troy ons) ve `YENICEYREKALTIN_HKN` (TRY/adet). Altın fiyatları çeviricinin döviz para birimi listesine eklenmez.

## Veri kaynağı ve çevrimdışı çalışma

Veri sağlayıcısı: [biquote](https://biquote.io/) — [API dokümantasyonu](https://biquote.io/docs/) — [kullanım koşulları](https://api.biquote.io/terms.html).

Uygulama HTTPS üzerinden REST sorguları yapar; okuma uç noktaları için API anahtarı gerekmez. Ön planda hedef yenileme aralığı 10 saniyedir; gerçek fiyatın değişme sıklığı, piyasa koşulları ve servis erişilebilirliği sağlayıcıya bağlıdır. Altın ve geçmiş veri hazırlama sorgularında ayrıca kontrollü yenileme ve yeniden deneme aralıkları uygulanır. Günlük kayıtlar UTC tarihine göre hesaplanır; son geçerli fiyatın gerçek zaman bilgisi korunur.

İnternet kesilirse önceki geçerli fiyatlar ve daha önceden kaydedilmiş grafikler kullanılır; eski veri durumu ekranda belirtilir. İlk kurulum tamamen çevrimdışıysa verinin mevcut olması garanti edilmez. Altın fiyatları sekmeye girilmeden de önceden hazırlanabilir. Kaynak verinin eksik olduğu durumlarda sentetik fiyat veya grafik üretilmez.

Fiyatlar gösterge niteliğindedir; resmi kur, kesin işlem fiyatı veya yatırım tavsiyesi değildir. Sağlayıcının verisi yalnız uygulama içinde kullanılır; ham fiyat önbellekleri ve OHLC veri dosyaları depoda yayımlanmamalıdır.

## Teknolojiler ve mimari

- Kotlin, Jetpack Compose, Material 3, Navigation Compose.
- MVVM, ViewModel, StateFlow, Kotlin Coroutines, Android Lifecycle.
- Retrofit, OkHttp, Gson; Repository, domain katmanı ve AtomicFile kalıcı önbellek.
- JUnit, MockWebServer ve Android Instrumentation Tests.
- Gradle Wrapper ve Version Catalog.

```text
Compose UI
    |
    v
ViewModel / UiState (StateFlow)
    |
    v
Repository ----> HTTPS REST API (biquote)
    |
    +----------> Kalıcı fiyat / geçmiş önbelleği

Domain: veri doğrulama, kur normalizasyonu,
        dönüşüm ve günlük/geçmiş fiyat analizi
```

Arayüz uygulama durumunu gözlemler; ViewModel yaşam döngüsüne bağlı yenilemeyi ve durum geçişlerini yönetir. Repository veri kaynağı, doğrulama ve önbellek yönetimini kapsar. Domain katmanı arayüzden bağımsız hesaplamaları gerçekleştirir.

## Geliştirme ortamı

| Bileşen | Sürüm |
|---|---|
| Gradle Wrapper | 9.9.4 |
| Android Gradle Plugin | 9.5.3 |
| Kotlin | 2.4.21 |
| Compose BOM | 2026.02.01 |
| Retrofit / OkHttp | 2.11.0 / 4.12.0 |
| compileSdk / targetSdk | 37 / 37 |
| minSdk | 26 (Android 8.0) |
| Java kaynak/hedef uyumluluğu | 11 |

Doğrulama ortamı Windows 11, Android Studio'nun JDK 25 çalışma zamanı ve Android SDK Build Tools 36.0.0 kullanmıştır. Java kaynak/hedef seviyesi ile Gradle'ı çalıştıran JDK aynı kavram değildir. Projenin Gradle ve AGP ile uyumlu JDK/SDK bileşenleri kurulmalıdır.

## Kurulum ve çalıştırma

1. GitHub'daki CurTrack deposunu klonlayın ve proje kök klasörünü Android Studio ile açın.
2. SDK Manager üzerinden Android SDK 37, SDK Build Tools, Platform Tools ve gerektiğinde Emulator bileşenlerini kurun.
3. Gradle Sync işlemini tamamlayın. SDK yolu yerel Android Studio ayarlarından belirlenir; kişisel `local.properties` dosyasını depoya eklemeyin.
4. Android API 26 veya üzeri uyumlu bir cihaz/emülatör seçin.
5. `app` çalıştırma yapılandırması ile Run düğmesine basın. İlk çevrimiçi çalıştırmada geçerli fiyat/geçmiş verisinin alınmasını bekleyin.

Windows PowerShell'de proje kökünden:

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug :app:lintRelease
.\gradlew.bat :app:assembleRelease
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`. Release APK bu proje yapılandırmasında imzasızdır; imzalanmadan dağıtıma/kuruluma hazır değildir.

Android cihaz testleri için tek bir bağlı emülatör veya cihazla:

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest
```

Canlı API ve önceden hazırlanmış çevrimdışı geçmiş testleri ayrı koşullara bağlıdır; ilgili test sınıflarında tanımlı opt-in argümanları kullanılmalıdır. Çevrimdışı testi çalıştırmadan önce bağlantı açıkken gerçek grafik geçmişini hazırlayın. Uygulama verisini silmeyin.

## Son doğrulama — 16–17.12.2026

Doğrulanan uygulama ve derleme yapılandırması referansı: `a198fb6`.

| Kontrol | Sonuç |
|---|---|
| Yerel birim testleri | 200/200 başarılı (22 test sınıfı) |
| Pixel 8 Pro, API 36, 4 KB | 16/16 seçili cihaz testi; 21/21 manuel görsel ve işlevsel kontrol başarılı |
| Medium Phone, API 35, 16 KB | 16/16 seçili cihaz testi; 21/21 manuel görsel ve işlevsel kontrol başarılı |
| Kalıcı çevrimdışı geçmiş | Her iki emülatörde 39/39 grafik |
| Debug / Release / AndroidTest derleme | Başarılı |
| Debug / Release Lint | Her birinde 0 hata, 20 uyarı |
| APK ZIP ve ELF 16 KB hizalama | Üç paket, sekiz kütüphane girdisi ve 24 PT_LOAD segmenti başarılı |
| OSV bağımlılık incelemesi (16.12.2026) | 261/261 benzersiz paket-sürüm çifti tarandı; 0 eşleşme |
| Önceki derleme bildirimleri | 7/7 pozitif kontrol doğrulandı; güncel bağımlılıklarda eşleşme yok |

Cihaz testleri emülatörlerde yapılmıştır; fiziksel ARM64 cihaz denemesi yerine geçmez. 39 grafik kapsam testi, 39 ayrı cihaz testi değildir. Lint uyarıları devam etmektedir. OSV sonucu tarama tarihindeki veri tabanıyla sınırlıdır ve bütün güvenlik açıklarının yokluğunu kanıtlamaz. Derleme sınıf yolu için eklenen geçici bağımlılık sürüm sabitlemeleri ve tekrar doğrulama ayrıntıları güvenlik belgesinde açıklanmıştır. Release APK imzasızdır.

## Dokümantasyon

- [Ortak proje sözleşmesi ve nihai uygulama kapsamı](docs/CONTRACT.md)
- [Güncel proje durumu ve teslim takvimi](docs/PROJECT_STATUS.md)
- [Değişiklik geçmişi](docs/CHANGELOG.md)
- [Güvenlik incelemesi](docs/SECURITY_REVIEW.md)
