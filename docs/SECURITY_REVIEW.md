# CurTrack - Güvenlik İncelemesi

İnceleme tarihi: 16.12.2026
Kaynak kodu referansı: `5e190d4` (tarama ve testler commit öncesindeki aynı kaynak değişiklikleri üzerinde yapıldı).

## 1. Uygulama güvenliği

- HTTPS REST bağlantısı, sistem güvenilir sertifikaları ve cleartext HTTP engeli.
- Gereksiz tehlikeli kullanıcı izinleri son release manifestinde görülmedi.
- Son release manifestinde INTERNET ve dinamik alıcı için uygulamaya özel izin; launcher MainActivity dışarıya açık, AndroidX Startup provider dışarıya kapalıdır.
- AndroidX ProfileInstallReceiver dışarıya açık olmakla birlikte `android.permission.DUMP` ile korunur.
- Release için hata ayıklama etkinleştirilmemiştir. Uygulama bulut yedeklemesi kapalıdır; `allowBackup=false` bütün üreticilerde cihazlar arası veri aktarımını kesin olarak engellemeyebilir.
- Kalıcı fiyat/geçmiş önbellekleri uygulamaya özel depolamada tutulur. Ana API okuma uç noktaları gizli anahtar gerektirmez.

## 2. Gradle bütünlüğü

Gradle 9.9.4, resmi HTTPS dağıtım adresi:

- Wrapper JAR SHA-256: `621008afc4f5d59357fcf06ffa644dd5aade5e091bdc363742710445f73cdaf8`.
- Binary ZIP için yapılandırılan SHA-256: `b2e9488498a2495d12f499d55c9a16fc48b1961ef051d384e13276e333de9f9b`.
- Her ikisi resmi yayın değerleriyle eşleşti; `validateDistributionUrl=true`. Mevcut açılmış yerel Gradle dağıtımının tüm dosyalarının yeniden hash'lendiği iddia edilmez.

Kaynak: [Gradle yayın özetleri](https://gradle.org/release-checksums/).

## 3. Bağımlılık incelemesi

16.12.2026 tarihinde Gradle'ın seçtiği gerçek Maven sürümleri, OSV querybatch uç noktasıyla tarandı. Aynı paket-sürüm çiftleri kapsam içinde bir kez sayıldı; kapsamlar arasında ortak paketler vardır.

| Kapsam | Paket-sürüm çifti | Bildirim |
|---|---:|---:|
| Release runtime | 124 | 0 |
| Debug runtime | 129 | 0 |
| Debug unit test runtime | 134 | 0 |
| Debug Android test runtime | 112 | 0 |
| Build environment | 113 | 7 |

Toplam 260 benzersiz paket-sürüm çifti, uygulama ve test kapsamı birleşiminde 150 çift. Altı derleme paketi etkilendi. Her sorgu sonucu alındı. Bu inceleme OSV'nin bilinen kayıtlarıyla sınırlıdır; kaynak kodu sömürülebilirlik analizi ya da bütün olası açıkların bulunmadığının garantisi değildir.

## 4. Açık derleme güvenlik bulguları

| Paket | Sürüm | GHSA | OSV önem | Kayıttaki düzeltme sınırı |
|---|---|---|---|---|
| bcprov-jdk18on | 1.80.2 | [GHSA-9pwp-9qqc-pr26](https://osv.dev/vulnerability/GHSA-9pwp-9qqc-pr26) | Kritik | 1.85 |
| bcprov-jdk18on | 1.80.2 | [GHSA-qp49-qgx5-5m26](https://osv.dev/vulnerability/GHSA-qp49-qgx5-5m26) | Yüksek | 1.85 |
| bcpkix-jdk18on | 1.80.2 | [GHSA-wg6q-6289-32hp](https://osv.dev/vulnerability/GHSA-wg6q-6289-32hp) | Orta | 1.84 |
| jdom2 | 2.0.6 | [GHSA-2363-cqg2-863c](https://osv.dev/vulnerability/GHSA-2363-cqg2-863c) | Yüksek | 2.0.6.1 |
| jose4j | 0.9.5 | [GHSA-3677-xxcr-wjqv](https://osv.dev/vulnerability/GHSA-3677-xxcr-wjqv) | Yüksek | 0.9.6 |
| commons-lang3 | 3.16.0 | [GHSA-j288-q9x7-2f5v](https://osv.dev/vulnerability/GHSA-j288-q9x7-2f5v) | Orta | 3.18.0 |
| guava | 33.4.0-jre | [GHSA-xxph-c9ww-hj94](https://osv.dev/vulnerability/GHSA-xxph-c9ww-hj94) | Yüksek | 33.7.2-android* |

* Guava için kayıt Android varyantını düzeltme sınırı olarak verir; Gradle JRE varyantı için uygun düzeltme sürümü ayrıca doğrulanmalıdır.

Bulgular AGP 9.5.3 derleme bağımlılık ağından gelir; taranan uygulama/test runtime kapsamlarında eşleşme yoktur. Gerçek sömürülebilirlik değerlendirmesi tamamlanmamıştır ve yedi bildirim açık kalmaktadır.

## 5. Geçici risk yönetimi

- Güvenilmeyen kaynak, derleme girdileri ve harici önbelleklerden kaçınılması.
- Gerektiğinde güvenlik kontrollerinde `--no-build-cache` kullanılması.
- 16.12.2026 kontrolünde AGP 9.5.3 kararlı, 9.6.0-rc01 ön sürüm olarak listelenmiştir. [Resmi AGP referansı](https://developer.android.com/reference/tools/gradle-api).
- Sunum öncesi doğrulanmış kararlı yapı korunur; geçişli sürümler uyumluluk kontrolü olmaksızın zorlanmaz. Bu bir düzeltme değil, geçici risk yönetimidir.
- GitHub deposu herkese açılmadan önce desteklenen kararlı güncellemeler yeniden değerlendirilmelidir. Sürüm değişirse yeni bağımlılık taraması, derleme, test ve ilgili APK kontrolleri yapılmalıdır.

## 6. Git gizli bilgi kontrolü

16.12.2026 tarihinde kaynak commit'i oluşturulmadan önce 36 erişilebilir commit, 157 benzersiz geçmiş/index blob'u ve 109 çalışma ağacı yolu kalıp tabanlı incelendi. Şüpheli eşleşme: 0; şüpheli dosya adı: 0; okuma hatası: 0. 34 ikili dosya tarama işlemi metin kapsamı dışında kaldı. Bu, bütün gizli bilgi türlerinin bulunabileceği anlamına gelmez. Yeni belgeler ve Git entegrasyonu sonrası, yayımlamadan önce kontrol tekrarlanmalıdır.

## 7. Nihai APK kontrolleri

| Paket | Boyut (bayt) | SHA-256 |
|---|---:|---|
| Debug | 12982421 | `bd3aa4ba9173719b35847e29f87195cd7a07853aec603391f0acb8c08aff5195` |
| AndroidTest | 1102885 | `5deeb3e9b66b27b2e6ed95754faff527aace8be1e82019bcebe822c18157b46c` |
| Release (imzasız) | 2174214 | `abdc569c86bfd7e351d51c0aedda804ebca959eea2daf7b6636acbe68bcfb266` |

- Üç paket için ZIP 16 KB hizalama doğrulaması başarılı.
- Native ELF: debug 4, AndroidTest 0, release 4 giriş; 8 girişin PT_LOAD hizalaması 16 KB, hata 0.
- Debug ve AndroidTest APK v2 imzaları doğrulandı (RSA 2048). Release bilerek imzasız; imzalanıp dağıtıma hazır olduğu iddia edilmez.
- 4 KB ve 16 KB emülatörlerde seçili cihaz ve çevrimdışı geçmiş testleri başarılı. Fiziksel ARM64 çalışma testi yapılmış sayılmaz.

APK hash'leri doğrulanmış yerel derlemelere aittir; başka ortamda yeniden derlenen APK'nın birebir hash eşitliği garanti edilmez.

## 8. Veri sağlayıcısı ve yayımlama

[biquote kullanım koşulları](https://api.biquote.io/terms.html) 16.12.2026 tarihinde incelendi. Uygulama içinde fiyat/geçmiş gösterimi ve ürün içi önbellek koşullu olarak izin verilen kullanım kapsamındadır. Ham veri akışını veya kayıtlı fiyat verisini ayrı bir veri ürünü veya herkese açık API olarak dağıtmamak gerekir. Üçüncü taraf veri kaynaklarının hakları ve koşulları ayrıca geçerli olabilir. Fiyatların kesin işlem fiyatı olduğu iddia edilmez; ücretsiz servis için kesintisiz erişim garantisi yoktur.

Kaynak kodu deposuna kişisel SDK ayarı, özel anahtar, erişim belirteci, cihaz önbelleği veya ham fiyat arşivi eklenmez. Tarama ve doğrulama logları repo dışında saklanır.

## 9. Kontrol listesi

- [x] Güncel OSV paket taraması.
- [x] Nihai kaynak kapsamının kalıp tabanlı Git gizli bilgi kontrolü.
- [x] Gradle Wrapper bütünlük kontrolü.
- [x] Release manifesti, APK imza durumu, ZIP ve ELF hizalama.
- [x] Çevrimdışı fiyat/geçmiş testi.
- [ ] Açık derleme güvenlik bildirimlerinin desteklenen sürümle giderilmesi veya güncel risk değerlendirmesi.
- [ ] Nihai yayımlama öncesi Git geçmişi, hassas bilgi ve erişim kontrolü.
