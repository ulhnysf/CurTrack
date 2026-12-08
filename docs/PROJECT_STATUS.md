# CurTrack - Güncel Proje Durumu

Son güncelleme: 08.12.2026

## Mevcut aşama

biquote API kararına göre ortak altyapının güncellenmesi.

## Tamamlanan başlangıç işlemleri

- [x] Proje kapsamının belirlenmesi
- [x] Görev dağılımının yapılması
- [x] Android Studio projesinin oluşturulması
- [x] SDK ve Gradle yapılandırması
- [x] Emülatör kontrolleri
- [x] Boş uygulamanın çalıştırılması
- [x] Git ve GitHub yapılandırması
- [x] .gitignore ve .gitattributes
- [x] Başlangıç commit ve push işlemleri
- [x] Ekip arkadaşının daveti kabul etmesi
- [x] main dalının oluşturulması
- [x] develop dalının oluşturulması
- [x] feature/ui dalının oluşturulması
- [x] feature/data dalının oluşturulması
- [x] Dört uygulamalı v2.0 rehberin hazırlanması
- [x] feature/shared-setup dalının oluşturulması
- [x] CurrencyUiState ilk sürümünün oluşturulması
- [x] Ortak Gradle bağımlılıklarının eklenmesi
- [x] CONTRACT.md v1.0 oluşturulması
- [x] PROJECT_STATUS.md oluşturulması
- [x] CHANGELOG.md oluşturulması
- [x] İlk ortak altyapı derlemesi ve testleri
- [x] Ortak altyapının commit ve push işlemleri
- [x] Pull Request #1 oluşturulması
- [x] Kutalp20 kullanıcısının reviewer olarak eklenmesi

## API araştırması

- [x] ExchangeRate-API araştırması ve testi
- [x] exchangerate.dev araştırması ve testleri
- [x] UniRateAPI araştırması ve bağlantı testi
- [x] Open Exchange Rates araştırması ve testi
- [x] Twelve Data araştırması ve testi
- [x] biquote araştırması ve bağlantı testleri
- [x] biquote toplu parite testi
- [x] biquote veri güncelliği testi
- [x] biquote geçmiş OHLC veri testi
- [x] 30 parite kapsam testi
- [x] API'ler arası fiyat karşılaştırması
- [x] Ana API seçimi: biquote

## API test sonuçları

- Altı sağlayıcıda bağlantı başarılı.
- biquote dokuz pariteyi tek istekte döndürdü.
- 30 pariteden 29'unda fiyat verisi alındı.
- Yedi temel paritede karşılaştırma farkı en fazla %0.02.
- Son karşılaştırmada temel paritelerin veri yaşı 0-1 saniye.
- INR ve EGP fiyatlarında önemli farklılıklar görüldü.
- RUB için son karşılaştırmada veri alınamadı.
- Bu nedenle başlangıç kapsamı sekiz para birimiyle sınırlandı.

## Kesinleşen API yapılandırması

- Sağlayıcı: biquote
- Base URL: https://biquote.io/
- Endpoint: api/latest
- API anahtarı: Gerekmez
- Bağlantı: REST + Retrofit
- Otomatik yenileme hedefi: 10 saniye
- Manuel yenileme: Var
- Dönüşüm fiyatı: Mid
- Desteklenen para birimleri: USD, TRY, EUR, GBP,
  JPY, CHF, CAD, AUD

## Ortak altyapı v1.1

- [x] CurrencyQuote.kt oluşturulması
- [x] CurrencyUiState.kt güncellenmesi
- [x] Güncellenen modellerle debug derlemesi
- [x] Mevcut birim testlerinin çalıştırılması
- [x] Dokümantasyonun son kontrolü
- [x] Güncel altyapının nihai derleme ve testleri
- [ ] Commit ve push
- [ ] Pull Request açıklamasının güncellenmesi
- [ ] PDF rehberlerinin gözden geçirilmesi
- [ ] Ekip arkadaşının güncel sözleşmeyi onaylaması
- [ ] develop dalına birleştirme
- [ ] feature/data dalının güncellenmesi
- [ ] feature/ui dalının güncellenmesi

## 1. kişi - Arayüz geliştirme

Çalışma dalı: feature/ui

Bilgisayar kurulumu ve yerel çalışma durumu
henüz yeniden doğrulanmadı.

- [ ] Döviz takip ekranı
- [ ] Döviz çevirici ekranı
- [ ] Alış, satış ve orta fiyat gösterimi
- [ ] Günlük değişim göstergeleri
- [ ] Piyasa durumu göstergeleri
- [ ] Veri zamanı ve eskimiş veri uyarıları
- [ ] Yüklenme, yenileme ve hata durumları
- [ ] Önbellek durumunun gösterilmesi
- [ ] Veri kaynağının gösterilmesi
- [ ] Tema ve navigasyon
- [ ] Arayüz testleri

## 2. kişi - Veri ve API geliştirme

Çalışma dalı: feature/data
Geçici aktif dal: feature/shared-setup

- [x] API araştırması ve seçimi
- [x] API erişim testleri
- [x] Ortak veri modellerinin güncellenmesi
- [ ] Android internet erişim izni
- [ ] biquote API yanıt modelleri
- [ ] Retrofit yapılandırması
- [ ] Repository
- [ ] Veri doğrulama
- [ ] Kur normalizasyonu
- [ ] Çapraz kur hesaplamaları
- [ ] Döviz dönüştürme algoritması
- [ ] ViewModel ve StateFlow
- [ ] Otomatik yenileme
- [ ] Çevrimdışı önbellek
- [ ] Hata yönetimi
- [ ] Yeni birim testleri

## Nihai aşama

- [ ] Arayüz ve veri katmanının entegrasyonu
- [ ] Uygulama testleri
- [ ] Ek özelliklerin değerlendirilmesi
- [ ] Veri kullanım izinlerinin son kontrolü
- [ ] Proje raporu
- [ ] Proje sunumu
- [ ] Teslim

## Son doğrulanan derleme

:app:assembleDebug - BUILD SUCCESSFUL
:app:testDebugUnitTest - BUILD SUCCESSFUL

Mevcut testlerin başarılı olması yeni API entegrasyonunun
tamamlandığı anlamına gelmez.

Ortak altyapı v1.1, Pull Request #1 kapsamında ekip onayına ve develop entegrasyonuna hazırlanmıştır.
