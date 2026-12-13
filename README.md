# CurTrack

Anlık döviz takip ve çevirici Android uygulaması.

## Projenin amacı

CurTrack, döviz kurlarının internet üzerinden takip
edilmesini ve farklı para birimleri arasında dönüşüm
yapılmasını amaçlayan bir mobil uygulamadır.

## Geliştirme durumu

Proje geliştirme aşamasındadır.

Veri ve API katmanının temel geliştirmeleri tamamlanmış
ve test edilmiştir. Arayüz entegrasyonu beklenmektedir.

## Temel özellikler

- Güncel döviz verilerinin HTTPS üzerinden alınması
- Sekiz farklı para biriminin desteklenmesi
- Döviz dönüştürme
- Otomatik ve manuel yenileme
- Kur verilerinin doğrulanması
- Alış, satış ve orta fiyat desteği
- Piyasa durumu ve veri güncelliği desteği
- Kalıcı çevrimdışı önbellek
- Bağlantı ve API hata yönetimi

Bu özelliklerin arayüz üzerinden nihai doğrulaması
entegrasyon sonrasında yapılacaktır.

## Kullanılan teknolojiler

- Kotlin
- Jetpack Compose
- Material 3
- MVVM ve Repository
- Retrofit
- OkHttp
- Gson
- Kotlin Coroutines
- StateFlow
- Android Lifecycle
- Navigation Compose
- AtomicFile
- JUnit
- MockWebServer
- Android Instrumentation Tests

## Desteklenen para birimleri

| Kod | Para birimi       |
|-----|-------------------|
| USD | Amerikan doları   |
| TRY | Türk lirası       |
| EUR | Euro              |
| GBP | İngiliz sterlini  |
| JPY | Japon yeni        |
| CHF | İsviçre frangı    |
| CAD | Kanada doları     |
| AUD | Avustralya doları |

## Veri kaynağı

Ana veri sağlayıcısı: [biquote](https://biquote.io/)

Fiyatlar bilgilendirme amaçlıdır. Gerçek güncelleme
sıklığı piyasa koşullarına ve sağlayıcıya bağlıdır.

## Geliştirme ortamı

- Android Studio
- Android SDK 37
- Android SDK Build Tools 36.0.0
- Minimum Android API seviyesi: 26
- Gradle Wrapper 9.9.4
- Android Gradle Plugin 9.5.3
- Kotlin 2.4.21

## Kurulum

1. GitHub deposunu klonlayın.
2. Proje klasörünü Android Studio ile açın.
3. Gerekli Android SDK bileşenlerini kurun.
4. Gradle Sync işlemini tamamlayın.
5. Android emülatörü veya uyumlu cihaz hazırlayın.

Mevcut veri katmanında API anahtarı gerekmemektedir.

## Derleme ve test

Windows PowerShell üzerinden proje klasöründe:

    .\gradlew.bat :app:assembleDebug
    .\gradlew.bat :app:testDebugUnitTest
    .\gradlew.bat :app:lintDebug :app:lintRelease

## Mimari

Arayüz -> ViewModel -> Repository -> API / Yerel Önbellek

Kur normalizasyonu ve dönüşüm işlemleri domain
katmanında gerçekleştirilir.

## Test sonuçları

13.12.2026 tarihinde doğrulanan veri katmanı:

| Kontrol               | Sonuç            |
|-----------------------|------------------|
| Birim testleri        | 72/72 başarılı   |
| Android testleri      | 8/8 başarılı     |
| Debug derlemesi       | Başarılı         |
| Release derlemesi     | Başarılı         |
| Debug Lint            | 0 hata, 19 uyarı |
| Release Lint          | 0 hata, 19 uyarı |
| Gerçek API bağlantısı | Başarılı         |

Nihai uygulama testleri entegrasyon sonrasında
gerçekleştirilecektir.

## Dokümantasyon

- [Ortak proje sözleşmesi](docs/CONTRACT.md)
- [Proje durumu](docs/PROJECT_STATUS.md)
- [Değişiklik geçmişi](docs/CHANGELOG.md)
- [Güvenlik incelemesi](docs/SECURITY_REVIEW.md)
