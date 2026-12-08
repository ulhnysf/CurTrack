# CurTrack - Değişiklik Geçmişi

Bu dosyada projedeki önemli değişiklikler tutulur.

## [Unreleased] - Ortak altyapı v1.1

### API kararı

- Altı farklı API sağlayıcısı araştırıldı ve test edildi.
- ExchangeRate-API
- exchangerate.dev
- UniRateAPI
- Open Exchange Rates
- Twelve Data
- biquote
- Ana API sağlayıcısı olarak biquote seçildi.
- REST + Retrofit bağlantı yöntemi belirlendi.
- 10 saniyelik ön plan yenilemesi hedeflendi.
- Döviz dönüşümünde orta fiyat kullanılması belirlendi.

### Eklenenler

- model/CurrencyQuote.kt ortak fiyat modeli.
- Alış, satış ve orta fiyat alanları.
- Günlük yüksek ve düşük fiyat alanları.
- Günlük değişim yüzdesi.
- Piyasa durumu.
- Pariteye özel veri zamanı.
- Eskimiş veri işareti.
- Türetilmiş parite işareti.

### Değiştirilenler

- CurrencyUiState.kt genişletildi.
- quotes alanı eklendi.
- tryQuotes alanı eklendi.
- isRefreshing alanı eklendi.
- isFromCache alanı eklendi.
- supportedCurrencies alanı eklendi.
- Mevcut CurrencyUiState alanları korundu.
- Başlangıç kapsamı sekiz para birimiyle sınırlandı.
- CONTRACT.md v1.1 olarak güncellendi.
- PROJECT_STATUS.md güncellendi.

### Doğrulamalar

- Altı API'nin bağlantı testleri başarılı.
- biquote toplu parite sorgusu başarılı.
- biquote saniyelik fiyat değişimi gözlemlendi.
- biquote geçmiş OHLC veri testi başarılı.
- 30 pariteden 29'unda veri alındı.
- Temel paritelerde fiyat karşılaştırması yapıldı.
- Yeni ortak modellerle debug derlemesi başarılı.
- Mevcut birim testleri başarılı.

### Bekleyen işlemler

- Ortak dokümantasyonun son kontrolü tamamlandı.
- Nihai derleme ve test başarılı.
- Commit ve push.
- PDF rehberlerinin gözden geçirilmesi.
- Ekip onayı ve develop entegrasyonu.
- Gerçek API entegrasyonu ve yeni birim testleri.

## Ortak altyapı v1.0

### Eklenenler

- feature/shared-setup çalışma dalı.
- CurrencyUiState ortak veri modeli.
- Retrofit 2.11.0.
- Gson Converter 2.11.0.
- OkHttp 4.12.0.
- Lifecycle ViewModel KTX 2.11.0.
- Lifecycle ViewModel Compose 2.11.0.
- Lifecycle Runtime Compose 2.11.0.
- Navigation Compose 2.10.2.
- Kotlin Coroutines Android 1.10.2.
- MockWebServer 4.12.0.
- CONTRACT.md.
- PROJECT_STATUS.md.
- CHANGELOG.md.

### Doğrulamalar

- Debug derlemesi başarılı.
- Mevcut birim testleri başarılı.
- Commit: 68d4803.
- feature/shared-setup dalı GitHub'a gönderildi.
- Pull Request #1 oluşturuldu.

## 0.1.0 - Başlangıç altyapısı

### Eklenenler

- CurTrack Android Studio projesi.
- Kotlin ve Jetpack Compose yapılandırması.
- Material Design 3.
- Gradle yapılandırması.
- Git ve GitHub altyapısı.
- .gitignore.
- .gitattributes.
- main çalışma dalı.
- develop çalışma dalı.
- feature/ui çalışma dalı.
- feature/data çalışma dalı.
