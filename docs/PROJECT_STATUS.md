# CurTrack - Güncel Proje Durumu

Son güncelleme: 13.12.2026
Doğrulanan kaynak kodu commit'i: 7bdb45a

## Mevcut aşama

Veri ve API katmanının temel geliştirmeleri ve testleri
tamamlandı. Ortak altyapı onayı ve arayüz entegrasyonu
bekleniyor.

## Git ve ekip durumu

| Dal                  | Son doğrulanan commit |
|----------------------|-----------------------|
| main                 | 911ea88               |
| develop              | 911ea88               |
| feature/shared-setup | 04491f1               |
| feature/data         | 7bdb45a               |
| feature/ui           | 911ea88               |

- Ortak altyapı Pull Request #1 açık.
- Ekip arkadaşının inceleme onayı bekleniyor.
- Arayüz geliştiricisinin yerel çalışma durumu doğrulanmadı.
- Veri katmanı değişiklikleri GitHub'a gönderildi.
- Ortak teknik sözleşme v1.1 korunuyor.

## Tamamlanan ortak altyapı

- [x] Android Studio ve SDK yapılandırması
- [x] Kotlin ve Jetpack Compose altyapısı
- [x] Git ve GitHub çalışma dalları
- [x] Ortak veri modelleri
- [x] Ortak teknik sözleşme
- [x] API araştırması ve seçimi
- [x] Ortak altyapı Pull Request işlemi
- [x] Uygulamalı v3.0 geliştirme rehberleri
- [ ] Ekip onayı
- [ ] develop dalına entegrasyon

## 1. kişi - Arayüz geliştirme

Çalışma dalı: feature/ui

Aşağıdaki çalışmaların tamamlanma durumu henüz
doğrulanmadı.

- [ ] Döviz takip ekranı
- [ ] Döviz çevirici ekranı
- [ ] Alış, satış ve orta fiyat gösterimi
- [ ] Günlük değişim göstergeleri
- [ ] Piyasa durumu göstergeleri
- [ ] Veri zamanı ve güncellik göstergeleri
- [ ] Yüklenme ve yenileme durumları
- [ ] Hata ve önbellek göstergeleri
- [ ] Veri kaynağının gösterilmesi
- [ ] Tema ve navigasyon
- [ ] Arayüz testleri

## 2. kişi - Veri ve API geliştirme

Çalışma dalı: feature/data

- [x] Altı API sağlayıcısının araştırılması
- [x] Ana API sağlayıcısının seçilmesi
- [x] Android internet erişim izni
- [x] Retrofit ve OkHttp yapılandırması
- [x] API yanıt modelleri
- [x] Repository
- [x] Veri doğrulama
- [x] Kur normalizasyonu
- [x] Çapraz kur hesaplamaları
- [x] Döviz dönüştürme algoritması
- [x] ViewModel ve StateFlow
- [x] Manuel yenileme
- [x] Otomatik yenileme mekanizması
- [x] Çakışan API isteklerinin önlenmesi
- [x] Kontrollü yeniden deneme
- [x] Hata yönetimi
- [x] Bellek içi önbellek
- [x] Kalıcı dosya önbelleği
- [x] ViewModel Factory
- [x] Giriş doğrulama düzeltmeleri
- [x] Kur görüntüsü tutarlılığı iyileştirmesi
- [x] Gradle Version Catalog
- [x] Gradle ve Kotlin güncellemeleri
- [x] Ağ güvenliği yapılandırması
- [x] Bulut yedeklemesinin kapatılması
- [x] Birim testleri
- [x] Android cihaz testleri
- [x] Gerçek API bağlantı testi
- [ ] Yedek API sağlayıcısının değerlendirilmesi

## API yapılandırması

- Sağlayıcı: biquote
- Base URL: https://biquote.io/
- Endpoint: api/latest
- Bağlantı: HTTPS, REST, Retrofit
- API anahtarı: Gerekmiyor
- Otomatik yenileme hedefi: 10 saniye
- Dönüşüm fiyatı: Mid
- Para birimleri: USD, TRY, EUR, GBP, JPY, CHF, CAD, AUD
- Farklı para birimleri arasında 56 yönlü dönüşüm
- Sorgulanan parite sayısı: 9

Gerçek fiyat güncelliği piyasa koşullarına ve sağlayıcıya
bağlıdır. Kapalı piyasalarda son geçerli fiyatlar dönebilir.

## Teknik ortam

- Gradle Wrapper: 9.9.4
- Android Gradle Plugin: 9.5.3
- Kotlin: 2.4.21
- Compose BOM: 2026.02.01
- compileSdk: 37
- targetSdk: 37
- minSdk: 26
- Java kaynak ve hedef uyumluluğu: 11

Mevcut sürümlerle derleme ve testler başarılıdır.
Resmi tam sürüm uyumluluğu ayrıca doğrulanacaktır.

## Son test sonuçları

| Kontrol                    | Sonuç            |
|----------------------------|------------------|
| Birim testleri             | 72/72 başarılı   |
| Android testleri           | 8/8 başarılı     |
| Debug derlemesi            | Başarılı         |
| Release derlemesi          | Başarılı         |
| Debug Lint                 | 0 hata, 19 uyarı |
| Release Lint               | 0 hata, 19 uyarı |
| Gradle SHA-256 doğrulaması | Başarılı         |

Son gerçek API testi: 13.12.2026

- API işlem süresi: 831 ms
- Alınan parite sayısı: 9
- Normalize para birimi sayısı: 8
- TRY karşılığı oluşturulan yabancı para birimi: 7
- Piyasa durumu: Kapalı
- Gösterilen fiyatların güncellik durumu: Eski veri

Bu testler veri katmanını doğrular.
Arayüzün ve nihai uygulamanın tamamlandığını göstermez.

## Nihai aşama

- [ ] Ortak altyapı onayı
- [ ] Veri ve arayüz dallarının entegrasyonu
- [ ] Android yaşam döngüsü bağlantısı
- [ ] Gerçek çevrimdışı kullanım testi
- [ ] Uçtan uca arayüz testleri
- [ ] Yedek API değerlendirmesi
- [ ] Kalan derleme güvenlik bulgularının değerlendirilmesi
- [ ] Tam 16 KB uyumluluk kontrolü
- [ ] Nihai APK kontrolü
- [ ] Veri kullanım koşullarının son kontrolü
- [ ] Nihai README ve ekran görüntüleri
- [ ] Canlı sunum provası
- [ ] Fiziksel proje raporu
- [ ] GitHub deposunun teslim için herkese açılması

## Teslim takvimi

- 17.12.2026: Canlı uygulama sunumu
- 30.12.2026 saat 17.00: Fiziksel proje raporu
- 31.12.2026 saat 23.59: GitHub teslimi

Hedef: 16.12.2026 akşamına kadar sunulabilir uygulamanın
hazırlanması ve doğrulanması.
