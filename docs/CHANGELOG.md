# CurTrack - Değişiklik Geçmişi

Bu dosyada projedeki önemli değişiklikler tutulur.

## 29.12.2026 - Dokümantasyon ve final teslim hazırlığı

- README'ye 16.12.2026 tarihinde alınan Kurlar, Altın ve Çevirici ekran görüntüleri eklendi; görüntüler örnek arayüz gösterimidir, güncel piyasa verisi değildir.
- PROJECT_STATUS belgesinde 17.12.2026 tarihli canlı sunumun tamamlandığı, fiziksel ve LMS PDF rapor teslimlerinin beklediği kaydedildi.
- CONTRACT belgesinde başlangıç sözleşmesi korunarak nihai uygulama kapsamı ayrı bölümde açıklandı.
- SECURITY_REVIEW belgesindeki yayımlama kontrolü tarihsel kanıtla eşleştirildi ve görsellerin herkese açık belge kapsamı açıklandı.
- Uygulama kaynak kodu, derleme yapılandırması, bağımlılıklar ve önceki test sonuçları değiştirilmedi. Yeni derleme, cihaz testi veya OSV taraması yapıldığı iddia edilmez.

## 17.12.2026 - Nihai güvenlik ve doğrulama güncellemesi (Tarihsel kayıt)

Doğrulanan uygulama ve derleme yapılandırması referansı: `a198fb6`.

### Güvenlik

- AGP 9.5.3 korunarak geçişli derleme sınıf yolu bağımlılıklarının düzeltilmiş sürümleri geçici olarak sabitlendi.
- OSV ile 261/261 benzersiz paket-sürüm çifti tarandı; uygulama, test ve derleme kapsamlarında 0 eşleşme.
- Önceki yedi bildirimin 7/7 pozitif kontrolü doğrulandı; güncel bağımlılık grubunda bu bildirimler tespit edilmedi.
- Kaynak kodları, Git geçmişi, dosya adları ve takipli ikili dosyalar gizlilik açısından incelendi; standart commit yazar bilgileri dışında hassas kişisel bilgi desenlerine ilişkin ek bulgu tespit edilmedi.

### Doğrulamalar

- 200/200 birim testi, her iki emülatörde 16/16 seçili cihaz testi ve ayrı ayrı 21/21 manuel görsel/işlevsel kontrol başarılı.
- Her iki emülatörde 39/39 çevrimdışı grafik kapsamı; derleme, Lint (0 hata, 20 uyarı / varyant) ve üç APK hizalama kontrolü başarılı.
- Sekiz yerel kütüphane girdisi ve 24 PT_LOAD segmenti 16 KB hizalama denetiminden geçti. Debug/test APK imzaları doğrulandı; release imzasızdır.
- Test ve güvenlik sonuçları için README, PROJECT_STATUS ve SECURITY_REVIEW güncellendi.

### GitHub entegrasyonu

- Main ve develop dalları doğrulanan `9ae8e11` sürümüne geçmiş korunarak entegre edildi.
- PR #1 ve PR #2 birleştirilmiş durumdadır; ekip onayı ayrıca teyit edilmemiştir.

- GitHub deposu 17.12.2026 tarihinde herkese açık hale getirildi; depo görünürlüğü ve varsayılan main dalı GitHub üzerinden doğrulandı.

### O tarihte kalan işler

- Sunum ve fiziksel rapor (17.12.2026 tarihli kayıt; son durum için yukarıdaki güncellemeyi okuyun).
- Sürüm sabitlemeleri uyumlu AGP güncellemesiyle gereksiz hale geldiğinde kaldırılmalı; bir değişiklik yapılırsa tekrar doğrulanmalı.
- Fiziksel ARM64 cihaz testi ve ayrı yedek API kapsamında doğrulama yapılmış sayılmaz.

## Entegre uygulama - 16.12.2026 (Tarihsel kayıt)

Kaynak kodu referansı: `5e190d4`. Henüz GitHub teslimi veya imzalı dağıtım yapılmış değildir.

### Eklenenler

- Kurlar, Altın ve Çevirici sekmeleri; modern Compose arayüzü, arama, kalıcı favoriler, gündüz/gece temaları.
- QAR, SAR ve ZAR ile TRY karşılığı izlenen yabancı para birimi sayısı 10'a çıktı.
- Gram, ons ve çeyrek altın; gösterge fiyatı, alış/satış, veri kaynağı ve günlük istatistikler.
- 13 varlık için 1G, 5G ve 1A grafik desteği (39 varlık-dönem birleşimi); etkileşimli çizgi/alan ve nokta inceleme.
- Kalıcı geçmiş önbelleği, çevrimdışı grafik erişimi ve altın sekmesi açılmadan önce fiyat hazırlama.
- CurrencyFreshnessProbeTest, OfflineHistoryCoverageTest, CurrencyUiStateTest ve genişletilmiş repository/history/GoldViewModel testleri.

### İyileştirmeler

- Gerçek son geçerli fiyat zamanının korunması, UTC günlük kayıt ve referans kapanış gösterimi.
- Eksik/geçersiz fiyat ve geçmiş kayıtlarının doğrulanması; bağlantı hatasında mevcut verinin korunması.
- Önde çalışan yenilemelerin ve altın ön hazırlama sorgularının kontrollü zamanlaması; yaşam döngüsünde iptal ve istek birleştirme.
- İlk çevrimdışı çalıştırmada kayıt yoksa veya geçmiş yetersizse dürüst durum gösterimi; fiyat uydurulmaması.

### Doğrulamalar

- 200/200 birim testi (22 sınıf); Gold ViewModel 17/17 bu toplama dahildir.
- Pixel 8 Pro API 36 / 4 KB ve Medium Phone API 35 / 16 KB üzerinde ayrı ayrı 16/16 seçili cihaz testi.
- İki cihazda da 39/39 çizilebilir kalıcı grafik; 3/3 altın fiyatının sekme açılmadan kalıcı hazırlığı ve offline SHA-256 korunumu.
- Debug/Release derleme başarılı; her iki Lint raporunda 0 hata, 20 uyarı.
- Nihai manifest, ZIP ve native ELF 16 KB hizalama; debug/test APK imzaları doğrulandı. Release imzasızdır.
- 260 paket-sürüm çifti OSV ile tarandı: runtime/test kapsamında 0 eşleşme, build kapsamında 6 pakette 7 açık bildirim.
- Gradle Wrapper bütünlüğü ve 36 erişilebilir commit üzerindeki kalıp tabanlı gizli bilgi taraması doğrulandı.

### Açık konular

- GitHub entegrasyonu, ekip/PR durumu, sunum ve fiziksel rapor.
- Derleme araçlarındaki açık güvenlik bildirimleri; desteklenen kararlı düzeltme sürümlerinin değerlendirilmesi.
- Yayımlama öncesi Git hassas bilgi ve erişim kontrolü.
- Ayrı bir yedek API veya fiziksel ARM64 testi yapılmış sayılmaz.

## Veri ve API katmanı - 13.12.2026 (Tarihsel kayıt)

### Eklenenler

- biquote REST API entegrasyonu.
- API yanıt modelleri ve Retrofit servisi.
- Repository ve veri bütünlüğü kontrolleri.
- Doğrudan ve çapraz kur normalizasyonu.
- Sekiz para birimi için dönüşüm algoritması.
- CurrencyViewModel ve StateFlow.
- Otomatik ve manuel yenileme.
- Kontrollü yeniden deneme ve Retry-After desteği.
- Kalıcı AtomicFile önbelleği.
- ViewModel Factory.
- Gradle Version Catalog.
- Ağ güvenliği yapılandırması.
- SECURITY_REVIEW.md.

### İyileştirmeler

- Eksik, geçersiz ve geriye giden kur verisi kontrolleri.
- Eşzamanlı API isteklerinin önlenmesi.
- Başarısız yenilemelerde son geçerli verilerin korunması.
- Çevrimdışı başlangıç desteği.
- Para birimi değişimlerinde giriş hatasının korunması.
- Kur görüntüsü tutarlılığının iyileştirilmesi.
- Gradle Wrapper 9.9.4 güncellemesi.
- Kotlin 2.4.21 güncellemesi.
- Şifrelenmemiş HTTP trafiğinin engellenmesi.
- Uygulama bulut yedeklemesinin kapatılması.

### Doğrulamalar

- 72 birim testi başarılı.
- 8 Android testi başarılı.
- Debug ve Release derlemeleri başarılı.
- Debug ve Release Lint: 0 hata, 19 uyarı.
- Gerçek API testi başarılı: 831 ms.
- Gradle resmi SHA-256 değerleri eşleşiyor.
- Önceki APK imza ve ZIP hizalama kontrolleri başarılı.

### Açık konular

- Ortak altyapı PR onayı.
- Arayüz ve yaşam döngüsü entegrasyonu.
- Yedek API değerlendirmesi.
- Nihai çevrimdışı kullanım ve arayüz testleri.
- Derleme bağımlılıklarındaki 7 güvenlik bulgusu.
- Resmi sürüm uyumluluğu ve tam 16 KB kontrolü.
- Nihai sunum ve teslim hazırlıkları.


## Ortak altyapı v1.1 - Tarihsel kayıt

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
