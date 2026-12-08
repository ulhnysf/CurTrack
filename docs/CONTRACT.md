# CurTrack - Ortak Proje Sözleşmesi v1.0

## 1. Proje bilgileri

- Proje: CurTrack
- Paket: com.example.curtrack
- Mimari: MVVM + Repository
- Programlama dili: Kotlin
- Arayüz: Jetpack Compose + Material 3
- GitHub: ulhnysf/CurTrack

## 2. Çalışma dalları

- main: Kararlı ve teslim edilebilir sürüm
- develop: Ortak entegrasyon
- feature/ui: 1. kişinin çalışma dalı
- feature/data: 2. kişinin çalışma dalı
- feature/shared-setup: Ortak altyapı hazırlığı

## 3. Görev dağılımı

### 1. kişi

- Arayüz ve kullanıcı deneyimi
- Jetpack Compose
- Döviz takip ekranı
- Döviz çevirici ekranı
- Tema ve navigasyon
- Arayüz testleri

### 2. kişi

- API seçimi ve entegrasyonu
- Retrofit, OkHttp ve Gson
- Veri modelleri
- Repository
- Döviz hesaplama algoritması
- ViewModel ve StateFlow
- Hata yönetimi
- Birim testleri

## 4. Ortak veri modeli

Dosya: viewmodel/CurrencyUiState.kt

- isLoading: Boolean
- rates: Map<String, Double>
- tryRates: Map<String, Double>
- amount: String
- fromCurrency: String
- toCurrency: String
- conversionResult: Double?
- lastUpdated: Long?
- errorMessage: String?
- inputError: String?

## 5. Veri kuralları

- rates: USD bazına normalize edilmiş döviz kurları.
- tryRates: Bir birim yabancı paranın TRY karşılığı.
- lastUpdated: Sağlayıcının veri güncelleme zamanı,
  Unix saniye cinsinden. Bilinmiyorsa null.
- errorMessage: Ağ ve veri hataları.
- inputError: Kullanıcı girdisi hataları.
- Miktar veya para birimleri değiştiğinde
  önceki dönüşüm sonucu temizlenir.
- Kur verileri yenilendiğinde eski sonuç temizlenir.
- Arayüz doğrudan API isteği veya kur hesabı yapmaz.

## 6. CurrencyViewModel sözleşmesi

- uiState: StateFlow<CurrencyUiState>
- loadRates()
- updateAmount(amount: String)
- selectFromCurrency(code: String)
- selectToCurrency(code: String)
- swapCurrencies()
- convert()
- Factory: ViewModelProvider.Factory

İki ekran aynı ViewModel nesnesini kullanacaktır.

## 7. Arayüz sözleşmesi

- RatesScreen(state, onRefresh)
- ConverterScreen(state, onAmount, onFrom, onTo,
  onSwap, onConvert)
- AppNavigation(state, onRefresh, onAmount, onFrom,
  onTo, onSwap, onConvert)

Arayüz geliştirme sırasında örnek veriler kullanılabilir.
Gerçek ViewModel hazır olduğunda entegrasyon yapılır.

## 8. API kararı

- API sağlayıcısı: Henüz kesinleşmedi.
- Veri güncelleme sıklığı: Henüz kesinleşmedi.
- Otomatik sorgulama sıklığı: Henüz kesinleşmedi.
- Saniyelik güncelleme zorunlu değildir.
- API seçimi 2. kişinin sorumluluğundadır.
- Sağlayıcıya özel veri yapıları arayüzden gizlenir.
- Arayüz mevcut CurrencyUiState sözleşmesini kullanır.
- API anahtarları GitHub'a yüklenmez.
- Veri sağlayıcısının kullanım koşullarına uyulur.

## 9. GitHub çalışma kuralları

- Her geliştirici kendi feature dalında çalışır.
- main dalına doğrudan geliştirme yapılmaz.
- Ortak değişiklikler Pull Request ile develop'a alınır.
- Push öncesinde derleme ve ilgili testler yapılır.
- Ortak dosyalar değiştirilmeden önce ekip bilgilendirilir.
- Git çakışması oluşursa sonraki işlemlere geçilmez.

## 10. Dokümantasyon ve iletişim

- CONTRACT.md: Ortak teknik sözleşme
- PROJECT_STATUS.md: Güncel proje durumu
- CHANGELOG.md: Önemli değişiklikler

PDF rehberleri eğitim ve uygulama kılavuzudur.
Güncel ve onaylanmış CONTRACT.md teknik kararlarda
esas alınır.

Ortak sözleşme değişiklikleri iki geliştiricinin
onayından sonra uygulanır.
