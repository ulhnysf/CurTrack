# CurTrack - Güvenlik İncelemesi

İnceleme tarihi: 13.12.2026
Kaynak kodu referansı: 7bdb45a

## 1. Uygulama güvenliği

- HTTPS bağlantısı kullanılıyor.
- Cleartext HTTP trafiği engelleniyor.
- Sistem güvenilir sertifikaları kullanılıyor.
- Özel güven denetimi devre dışı bırakılmadı.
- Bulut yedeklemesi kapatıldı.
- Kalıcı kur önbelleği noBackupFilesDir altında tutuluyor.
- Ana API sağlayıcısı gizli anahtar gerektirmiyor.
- Önceki birleştirilmiş APK manifestlerinde gereksiz
  tehlikeli kullanıcı izinleri görülmedi.

allowBackup=false bütün üreticilerde cihazlar arası
veri aktarımını tamamen engellemeyebilir.

## 2. Gradle bütünlüğü

Gradle 9.9.4 için:

- Resmi SHA-256 değerlerinin biçimi doğrulandı.
- Yapılandırılmış dağıtım özeti resmi değerle eşleşti.
- Yerel Wrapper JAR özeti resmi değerle eşleşti.

Kaynak: https://services.gradle.org/distributions/

## 3. Bağımlılık incelemesi

Son OSV taramasında:

- Toplam farklı paket-sürüm çifti: 260
- Uygulama ve test kapsamındaki çiftler: 150
- Uygulama ve test kapsamındaki OSV bulguları: 0
- Derleme kapsamındaki etkilenen paketler: 6
- Derleme kapsamındaki güvenlik bulguları: 7

OSV taraması bütün olası güvenlik açıklarının
bulunmadığını garanti etmez.

## 4. Açık derleme güvenlik bulguları

| Paket          | Sürüm      | GHSA                | Önem   | Kayıttaki düzeltme sınırı |
|----------------|------------|---------------------|--------|---------------------------|
| bcprov-jdk18on | 1.80.2     | GHSA-9pwp-9qqc-pr26 | Kritik | 1.85                      |
| bcprov-jdk18on | 1.80.2     | GHSA-qp49-qgx5-5m26 | Yüksek | 1.85                      |
| bcpkix-jdk18on | 1.80.2     | GHSA-wg6q-6289-32hp | Orta   | 1.84                      |
| jdom2          | 2.0.6      | GHSA-2363-cqg2-863c | Yüksek | 2.0.6.1                   |
| jose4j         | 0.9.5      | GHSA-3677-xxcr-wjqv | Yüksek | 0.9.6                     |
| commons-lang3  | 3.16.0     | GHSA-j288-q9x7-2f5v | Orta   | 3.18.0                    |
| guava          | 33.4.0-jre | GHSA-xxph-c9ww-hj94 | Yüksek | 33.7.2-android*           |

* Guava JRE için uygun düzeltme sürümü ayrıca
  doğrulanmalıdır.

Kaynak: https://osv.dev/

Bu bulgular derleme araçlarının bağımlılıklarında
tespit edilmiştir. Uygulama çalışma zamanı kapsamındaki
önceki taramada raporlanmamıştır.

Gerçek sömürülebilirlik değerlendirmesi tamamlanmamıştır.
Bulgular kapatılmış kabul edilmemektedir.

## 5. Geçici risk yönetimi

- Güvenilmeyen derleme girdilerinden kaçınılması.
- Güvenilmeyen harici derleme önbelleklerinin kullanılmaması.
- Güvenlik kontrollerinde --no-build-cache kullanılması.
- Resmi araç ve bağımlılık güncellemelerinin değerlendirilmesi.
- Uyumluluk doğrulanmadan geçişli bağımlılıkların zorla
  değiştirilmemesi.
- Nihai entegrasyon sonrasında taramanın tekrarlanması.

## 6. Git hassas bilgi kontrolü

İlk taramada erişilebilir 17 commit incelendi.
Aranan hassas bilgi kalıplarında eşleşme bulunmadı.

Bu tarama bütün olası gizli bilgi biçimlerini kapsamaz.
GitHub deposu herkese açılmadan önce yeniden ve daha
kapsamlı tarama yapılmalıdır.

## 7. APK kontrolleri

Önceki APK sürümünde:

- Debug APK v2 imza doğrulaması başarılı.
- RSA 2048 bit geliştirme sertifikası kullanılıyor.
- Debug ve Release ZIP hizalama kontrolü başarılı.
- SHA-256 değerleri kaydedildi.
- Release APK imzasız.
- Release manifestinde hata ayıklama etkin değil.

Sonraki manifest güvenliği değişiklikleri derleme,
Lint ve gerçek HTTPS API testiyle doğrulandı.

Emülatörün 16 KB bellek sayfası kullandığı doğrulandı.
Native ELF hizalaması ve nihai APK uyumluluğu
henüz tamamen doğrulanmadı.

## 8. Nihai güvenlik kontrol listesi

- [ ] Derleme bulgularının yeniden değerlendirilmesi
- [ ] Resmi AGP, Gradle ve Kotlin uyumluluk kontrolü
- [ ] Güncel bağımlılık taraması
- [ ] Kapsamlı Git hassas bilgi taraması
- [ ] Native ELF hizalama kontrolü
- [ ] Nihai APK manifest kontrolü
- [ ] Nihai APK imza ve bütünlük kontrolü
- [ ] Gerçek çevrimdışı kullanım testi

Ham inceleme çıktıları geliştirme bilgisayarında,
proje deposunun dışında saklanmaktadır.
