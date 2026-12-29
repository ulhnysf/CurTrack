# CurTrack - Ortak Proje Sözleşmesi

Bu belgenin 1–15. bölümleri başlangıçta belirlenen ortak teknik sözleşmenin tarihsel kaydıdır. Görev dağılımı bir çalışma planıdır; tek başına gerçekleşen bireysel katkıların kanıtı değildir. Nihai çalışan uygulamada gerçekleşen kapsam, 29.12.2026 tarihli 16. bölümde ayrıca belgelenmiştir. Güncel doğrulama ve teslim durumu için [PROJECT_STATUS.md](PROJECT_STATUS.md) esas alınır.

## 1. Proje bilgileri

- Proje: CurTrack
- Paket: com.example.curtrack
- Mimari: MVVM + Repository
- Programlama dili: Kotlin
- Arayüz: Jetpack Compose + Material 3
- GitHub: ulhnysf/CurTrack
- API sağlayıcısı: biquote

## 2. Çalışma dalları

- main: Kararlı ve teslim edilebilir sürüm
- develop: Ortak entegrasyon
- feature/ui: 1. kişinin çalışma dalı
- feature/data: 2. kişinin çalışma dalı
- feature/shared-setup: Ortak altyapı hazırlığı

## 3. Görev dağılımı

### 1. kişi (başlangıçta planlanan görevler)

- Arayüz ve kullanıcı deneyimi
- Jetpack Compose
- Döviz takip ekranı
- Döviz çevirici ekranı
- Alış ve satış fiyatlarının gösterilmesi
- Orta fiyatın gösterilmesi
- Günlük değişim göstergeleri
- Piyasa durumu göstergeleri
- Veri zamanı ve eskimiş veri uyarıları
- Yüklenme ve yenileme göstergeleri
- Önbellek ve hata durumlarının gösterilmesi
- Veri sağlayıcısının gösterilmesi
- Tema ve navigasyon
- Arayüz testleri

### 2. kişi (başlangıçta planlanan görevler)

- biquote API entegrasyonu
- Retrofit, OkHttp ve Gson
- API yanıt modelleri
- Veri doğrulama
- Repository
- Kur normalizasyonu
- Çapraz kur hesaplamaları
- Döviz dönüştürme algoritması
- ViewModel ve StateFlow
- Otomatik ve manuel yenileme
- Çevrimdışı önbellek
- Hata yönetimi
- Birim testleri

## 4. Desteklenen para birimleri

Başlangıçta desteklenecek para birimleri:

- USD: Amerikan doları
- TRY: Türk lirası
- EUR: Euro
- GBP: İngiliz sterlini
- JPY: Japon yeni
- CHF: İsviçre frangı
- CAD: Kanada doları
- AUD: Avustralya doları

Diğer para birimleri veri doğruluğu ve kapsam
kontrollerinden sonra eklenebilir.

INR, EGP ve RUB mevcut kapsamın dışındadır.

## 5. API yapılandırması

- Sağlayıcı: biquote
- Base URL: https://biquote.io/
- Toplu veri endpoint: api/latest
- HTTP metodu: GET
- Veri formatı: JSON
- API anahtarı: Gerekmez
- Bağlantı yöntemi: REST + Retrofit
- Otomatik yenileme hedefi: 10 saniye
- Manuel yenileme: Desteklenir

Başlangıçta sorgulanacak pariteler:

- USDTRY
- EURUSD
- GBPUSD
- USDJPY
- USDCHF
- USDCAD
- AUDUSD
- EURTRY
- GBPTRY

Otomatik sorgulama yalnızca uygulama ön plandayken
çalışır. Arka planda durdurulur.

Aynı anda birden fazla yenileme isteği başlatılmaz.
Başarısız isteklerde kontrollü yeniden deneme yapılır.

Gerçek veri güncelleme sıklığı piyasa koşullarına
ve veri sağlayıcısına bağlıdır.

## 6. Ortak veri modeli - CurrencyQuote

Dosya: model/CurrencyQuote.kt

- symbol: String
- baseCurrency: String
- quoteCurrency: String
- mid: Double
- lastUpdated: Long
- bid: Double?
- ask: Double?
- high: Double?
- low: Double?
- dayChangePercent: Double?
- direction: String?
- marketState: String
- isStale: Boolean
- source: String?
- isDerived: Boolean

Fiyatlar bir birim temel para biriminin karşıt
para birimi cinsinden değerini ifade eder.

lastUpdated, Unix saniye cinsindedir.

Bilinmeyen isteğe bağlı alanlar null olarak tutulur.
Eksik istatistikler yapay değerlerle doldurulmaz.

Piyasa durumu open, closed veya unknown olabilir.

## 7. Ortak arayüz veri modeli - CurrencyUiState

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
- quotes: Map<String, CurrencyQuote>
- tryQuotes: Map<String, CurrencyQuote>
- isRefreshing: Boolean
- isFromCache: Boolean
- supportedCurrencies: List<String>

## 8. Veri ve hesaplama kuralları

- quotes: Sağlayıcıdan alınan orijinal pariteler.
- quotes anahtarları: USDTRY, EURUSD gibi semboller.
- tryQuotes: TRY karşılığı gösterilecek kur modelleri.
- tryQuotes anahtarları: USD, EUR, GBP gibi para kodları.
- tryRates: Bir birim yabancı paranın TRY karşılığı.
- rates: USD bazına normalize edilmiş orta fiyatlar.
- rates içerisinde USD değeri 1.0 olmalıdır.
- TRY bazındaki hesaplamalarda TRY değeri 1.0 kabul edilir.

Doğrudan TRY paritesi mevcut ve geçerliyse tercih edilir.

Doğrudan TRY paritesi yoksa USD üzerinden çapraz
kur hesaplanır ve isDerived true olarak işaretlenir.

Döviz takip ve çevirici ekranlarının tutarlı olması için
rates değerleri seçilen ortak TRY orta fiyatlarından
normalize edilir.

Orijinal sağlayıcı pariteleri quotes alanında korunur.

Döviz dönüştürme formülü:

result = amount / rates[fromCurrency] * rates[toCurrency]

Aynı para birimine dönüşümde sonuç girilen miktardır.

Döviz dönüşümünde orta fiyat kullanılır.
Sonuçlar gösterge niteliğindedir.

Sıfır, negatif, NaN veya sonsuz kur değerleri kullanılmaz.

Geçersiz veya eksik veri sessizce geçerli kabul edilmez.

Türetilmiş paritelerde alış ve satış değerleri yalnızca
gerekli geçerli fiyatlar mevcutsa hesaplanır.

Türetilmiş pariteler için bilinmeyen günlük yüksek,
düşük ve değişim değerleri null olarak bırakılır.

## 9. Veri zamanı ve hata yönetimi

API yanıtındaki UTC timestamp alanı esas alınır.

Saat dilimi içermeyen time alanı kullanılmaz.

CurrencyQuote.lastUpdated ilgili paritenin veri zamanıdır.

Türetilmiş paritenin zamanı, hesaplamada kullanılan
paritelerin en eski veri zamanıdır.

CurrencyUiState.lastUpdated, gösterilen kur tablosunda
kullanılan en eski veri zamanıdır. Arayüz bu zamanı
bütün paritelerin ortak güncellenme anı olarak sunmaz.

isLoading ilk yükleme durumunu ifade eder.

isRefreshing mevcut veriler yenilenirken kullanılır.

isFromCache önbellekteki verilerin kullanıldığını belirtir.

isStale sağlayıcının eskimiş veri işaretini veya
uygulamanın tespit ettiği eskimiş veri durumunu gösterir.

Kapalı piyasalarda son geçerli fiyat gösterilebilir.
Piyasanın kapalı olduğu kullanıcıya belirtilir.

Başarısız yenilemede son geçerli veriler korunur.

İnternet bağlantısı yoksa mevcut önbellek kullanılır.

errorMessage ağ, API ve veri hatalarını ifade eder.

inputError kullanıcı girdisi hatalarını ifade eder.

## 10. CurrencyViewModel sözleşmesi

- uiState: StateFlow<CurrencyUiState>
- loadRates()
- updateAmount(amount: String)
- selectFromCurrency(code: String)
- selectToCurrency(code: String)
- swapCurrencies()
- convert()
- startAutoRefresh()
- stopAutoRefresh()
- Factory: ViewModelProvider.Factory

İki ekran aynı ViewModel nesnesini kullanır.

Otomatik yenileme uygulama yaşam döngüsüyle yönetilir.

Miktar veya para birimi değiştiğinde önceki dönüşüm
sonucu temizlenir.

Kur verileri otomatik veya manuel yenilendiğinde
mevcut geçerli dönüşüm sonucu yeniden hesaplanır.

Kullanıcının miktar ve para birimi seçimleri yenileme
sırasında korunur.

## 11. Arayüz sözleşmesi

- RatesScreen(state, onRefresh)
- ConverterScreen(state, onAmount, onFrom, onTo,
  onSwap, onConvert)
- AppNavigation(state, onRefresh, onAmount, onFrom,
  onTo, onSwap, onConvert)

Arayüz doğrudan API isteği veya kur hesabı yapmaz.

Arayüz, CurrencyUiState üzerinden beslenir.

Döviz takip ekranında tryQuotes esas alınır.

Döviz çevirici ekranında supportedCurrencies kullanılır.
Kur verisi bulunmayan seçimlerde hata durumu gösterilir.

Alış, satış, orta fiyat, değişim yüzdesi, piyasa durumu
ve veri zamanı mevcut olduğunda gösterilir.

Eksik değerler sıfır olarak gösterilmez.

Arayüz geliştirme sırasında örnek veriler kullanılabilir.
Gerçek ViewModel hazır olduğunda entegrasyon yapılır.

## 12. Veri kaynağı ve kullanım koşulları

Veri sağlayıcısı kullanıcıya gösterilir.

Sağlayıcı bağlantısı: https://biquote.io/

Gösterilen fiyatların bilgilendirme amaçlı olduğu
belirtilir.

Veri sağlayıcısının ve üçüncü taraf kaynakların
kullanım koşullarına uyulur.

Nihai dağıtım öncesinde kullanım izinleri kontrol edilir.

API anahtarları veya gizli bilgiler GitHub'a yüklenmez.

## 13. Ek özellikler

Temel özellikler tamamlandıktan sonra değerlendirilecekler:

- Geçmiş kur grafikleri
- Favori para birimleri
- Para birimi arama
- Dönüşüm geçmişi
- Gelişmiş tema seçenekleri

## 14. GitHub çalışma kuralları

- Her geliştirici kendi feature dalında çalışır.
- main dalına doğrudan geliştirme yapılmaz.
- Ortak değişiklikler Pull Request ile develop'a alınır.
- Push öncesinde derleme ve ilgili testler yapılır.
- Ortak dosya değişiklikleri ekip ile paylaşılır.
- Git çakışması oluşursa sonraki işlemlere geçilmez.

## 15. Dokümantasyon ve iletişim

- CONTRACT.md: Ortak teknik sözleşme
- PROJECT_STATUS.md: Güncel proje durumu
- CHANGELOG.md: Önemli değişiklikler

PDF rehberleri uygulama kılavuzudur.

Güncel ve onaylanmış CONTRACT.md teknik kararlarda
esas alınır.

Ortak sözleşme değişiklikleri iki geliştiricinin
onayından sonra uygulanır.

## 16. Nihai uygulama kapsamı (29.12.2026 tarihli belge notu)

Bu bölüm doğrulanan `a198fb6` uygulama ve derleme yapılandırmasındaki gerçekleşen kapsamı açıklar; yeni bir kod değişikliği veya ikinci bir ekip onayı beyanı değildir.

| Alan | Nihai gerçekleşen kapsam |
|---|---|
| Kurlar | USD, EUR, GBP, JPY, CHF, CAD, AUD, QAR, SAR ve ZAR için TRY karşılığı; alış, satış, gösterge fiyatı ve günlük istatistikler |
| Çevirici | TRY dahil 11 para birimi; USD bazlı normalize edilmiş orta fiyatlarla dönüşüm; aynı para birimine dönüşüm ve geçersiz giriş kontrolü |
| Altın | Gram altın (TRY/gram), ons altın (USD/troy ons), çeyrek altın (TRY/adet); çeviriciye altın eklenmez |
| Geçmiş grafikler | 10 kur ve 3 altın varlığı için 1G, 5G, 1A dönemleri; 39 varlık-dönem birleşimi; çizgi/alan ve nokta inceleme |
| Veri zamanı | Pariteye özel gerçek fiyat zamanı, UTC günlük kayıtlar, geçersiz/geri giden veri kontrolü, doğrudan ve çapraz kur normalizasyonu |
| Ağ ve çevrimdışı çalışma | HTTPS REST, kontrollü ön plan yenilemesi, kalıcı fiyat ve geçmiş önbelleği, altın ön hazırlığı, hata durumunda son geçerli kayıtların korunması |
| Arayüz | Kurlar, Altın, Çevirici sekmeleri; arama, kalıcı favoriler, gündüz/gece temaları ve grafik ekranı |

Nihai uygulamada CurrencyViewModel kur ve çevirici durumunu yönetir; GoldViewModel ile HistoryViewModel altın ve geçmiş veri durumlarını ayrıştırır. Repository ve domain katmanları ağ, kalıcı veri, doğrulama, normalizasyon ve hesaplamayı arayüzden ayırır. Geçersiz veya yetersiz geçmiş verisi için yapay fiyat/grafik üretilmez.

Başlangıçtaki genişletme adaylarından dönüşüm geçmişi ayrı bir tamamlanmış özellik olarak sayılmaz. Bağımsız yedek API uygulanmamıştır. İlk çalıştırma tamamen çevrimdışıysa önbellek hazır olmayabilir; fiziksel cihaz testi ve imzalı release dağıtımı tamamlanmış olarak gösterilmez.

Teknik doğrulama: [README.md](../README.md), [PROJECT_STATUS.md](PROJECT_STATUS.md) ve [SECURITY_REVIEW.md](SECURITY_REVIEW.md). Değişikliklerin tarihsel sırası: [CHANGELOG.md](CHANGELOG.md).
