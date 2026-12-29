# CurTrack - Güvenlik İncelemesi

Teknik inceleme tarihi: 16–17.12.2026

Son belge güncellemesi: 29.12.2026

Doğrulanan uygulama ve derleme yapılandırması referansı: `a198fb6`.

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

## 3. Güncel bağımlılık incelemesi

16.12.2026 tarihinde Gradle'ın seçtiği gerçek Maven sürümleri OSV querybatch uç noktasıyla tarandı. Kapsamlar arasında ortak paketler vardır.

| Kapsam | Paket-sürüm çifti | Bildirim |
|---|---:|---:|
| Release runtime | 124 | 0 |
| Debug runtime | 129 | 0 |
| Debug unit test runtime | 134 | 0 |
| Debug Android test runtime | 112 | 0 |
| Build environment | 114 | 0 |

261 benzersiz paket-sürüm çiftinin tamamı için sorgu sonucu alındı; etkilenen paket ve benzersiz bildirim sayısı 0. Önceki bildirilerin yedi pozitif kontrolü de 7/7 doğrulandı ve güncel bağımlılıklar üzerinde bu bildirimlere rastlanmadı. Bu inceleme tarama tarihindeki bilinen OSV kayıtlarıyla sınırlıdır; bütün olası güvenlik açıklarının yokluğunu veya sömürülebilirlik analizinin tamamlandığını kanıtlamaz.

## 4. Önceki derleme güvenlik bulguları (tarihsel kayıt)

| Paket | Sürüm | GHSA | OSV önem | Kayıttaki düzeltme sınırı |
|---|---|---|---|---|
| bcprov-jdk18on | 1.80.2 | [GHSA-9pwp-9qqc-pr26](https://osv.dev/vulnerability/GHSA-9pwp-9qqc-pr26) | Kritik | 1.85 |
| bcprov-jdk18on | 1.80.2 | [GHSA-qp49-qgx5-5m26](https://osv.dev/vulnerability/GHSA-qp49-qgx5-5m26) | Yüksek | 1.85 |
| bcpkix-jdk18on | 1.80.2 | [GHSA-wg6q-6289-32hp](https://osv.dev/vulnerability/GHSA-wg6q-6289-32hp) | Orta | 1.84 |
| jdom2 | 2.0.6 | [GHSA-2363-cqg2-863c](https://osv.dev/vulnerability/GHSA-2363-cqg2-863c) | Yüksek | 2.0.6.1 |
| jose4j | 0.9.5 | [GHSA-3677-xxcr-wjqv](https://osv.dev/vulnerability/GHSA-3677-xxcr-wjqv) | Yüksek | 0.9.6 |
| commons-lang3 | 3.16.0 | [GHSA-j288-q9x7-2f5v](https://osv.dev/vulnerability/GHSA-j288-q9x7-2f5v) | Orta | 3.18.0 |
| guava | 33.4.0-jre | [GHSA-xxph-c9ww-hj94](https://osv.dev/vulnerability/GHSA-xxph-c9ww-hj94) | Yüksek | 33.7.2-android* |

* Guava için tarihsel kayıt Android varyantını düzeltme sınırı olarak vermiştir. Güncel doğrulamada Gradle JRE varyantı `33.7.2-jre` olarak seçilmiş ve OSV taramasına dahil edilmiştir.

İlk taramada bu yedi bildirim AGP 9.5.3 derleme bağımlılık ağında görülmüştür. Düzeltme sonrasındaki nihai taramada güncel bağımlılıklarda bu bildirimlere rastlanmamıştır. Ayrıntılı sömürülebilirlik analizi yapılmış sayılmaz.

## 5. Derleme güvenlik iyileştirmesi

AGP 9.5.3 korunmuş ve kök `build.gradle.kts` içindeki derleme sınıf yolu için geçici sürüm sabitlemeleri eklenmiştir:

| Bağımlılık | Seçilen sürüm |
|---|---|
| bcprov-jdk18on | 1.85 |
| bcpkix-jdk18on | 1.85 |
| bcutil-jdk18on | 1.85 |
| jdom2 | 2.0.6.1 |
| jose4j | 0.9.6 |
| commons-lang3 | 3.18.0 |
| guava | 33.7.2-jre |

Derleme bağımlılıkları yeniden envanterlendi ve OSV taraması, 200 birim testi, ilgili derlemeler ve Lint tamamlandı. İki emülatörde seçili cihaz testleri ve ayrı ayrı 21 manuel kontrol başarılıdır. Debug ve AndroidTest APK'ları doğrulanan deneme derlemesiyle birebir eşleşti; release APK'nın 116 arşiv girdisinden yalnızca Git sürüm bilgisi metadatası değişti.

Sürüm sabitlemeleri kalıcı bir AGP güncellemesinin yerine geçmez. Uyumlu bir AGP sürümü düzeltmeleri içerdiğinde sabitlemeler kaldırılabilir; sonrasında bağımlılık, derleme, test ve APK kontrolleri tekrarlanmalıdır. Güvenilmeyen derleme girdilerinden kaçınılmalı ve gerektikçe `--no-build-cache` kullanılmalıdır.

## 6. Git gizli bilgi kontrolü

16–17.12.2026 tarihlerinde yerel Git veritabanındaki 39 commit, 185 blob (iki erişilemeyen nesne dahil), 507 tree ve 125 reflog kaydı otomatik tarama kapsamında incelendi. Güncel iş ağacı ve geçmiş/index kapsamındaki 23 ikili dosya oluşumu (12 benzersiz içerik) ayrıca incelendi; Gradle Wrapper JAR sürümleri resmî SHA-256 değerleriyle, takipli görseller manuel incelemeyle doğrulandı.

Standart Git yazar ve kaydedici bilgileri dışında hassas kişisel bilgi veya erişim anahtarlarına ilişkin ek desen eşleşmesi tespit edilmedi. Yerel Gradle/IDE ayarları, önbellekler ve derleme çıktıları Git tarafından izlenmez ve yayımlama kapsamına alınmaz. Yerel ve arşiv içerikleri ham bayt taramasına tabi tutuldu; ancak özel ikili önbellek formatlarının tüm semantik içeriğinin çözümlendiği iddia edilmez. Otomatik tarama bilinmeyen veri saklama yöntemlerinin ve tüm olası gizli bilgilerin bulunmasının garantisi değildir.

17.12.2026 tarihinde nihai yayımlama öncesinde değişen içerikler ve uzak depo erişimi kontrol edilmiş, depo herkese açık hale getirilmiştir. Daha sonraki değişikliklerde paylaşılacak yeni içerik ayrıca incelenmelidir.

29.12.2026 tarihli belge güncellemesinde README için kullanılan üç gerçek uygulama ekran görüntüsü görsel olarak incelenmiş; görüntülerde kişisel hesap bilgisi, öğrenci numarası, kişisel klasör yolu veya erişim anahtarı görünmemiştir. Görseller yalnızca emülatör penceresini ve uygulamanın arayüzünü gösterir. Bu kontrol yeni bir bütün Git geçmişi taraması, cihaz testi veya bağımlılık taraması değildir.

## 7. Nihai APK kontrolleri

| Paket | SHA-256 |
|---|---|
| Debug | `bebb8f957599e56385769cf7baa856ce9a33a7d58374a57cbf82901147b2cfc2` |
| AndroidTest | `6487f166f0c0e02cb2a1e9709812f513f0c4c16d331a7c1a106bc8290234f541` |
| Release (imzasız) | `720dd6de55d1bb275146d7d8069f3c0a1766ae67d935d467bd707d9d4435a5f` |

- Üç paket için ZIP 16 KB hizalama doğrulaması başarılı.
- Sekiz native ELF kütüphane girdisi ve 24 PT_LOAD segmenti kontrol edildi; 16 KB hizalama hatası 0.
- Debug ve AndroidTest APK v2 imzaları doğrulandı. Release bilerek imzasızdır; imzalanıp dağıtıma hazır olduğu iddia edilmez.
- 4 KB ve 16 KB emülatörlerde seçili cihaz, manuel görsel/işlevsel ve çevrimdışı geçmiş kontrolleri başarılı. Fiziksel ARM64 çalışma testi yapılmış sayılmaz.

APK hash'leri `a198fb6` referansındaki doğrulanmış yerel derlemelere aittir; farklı commit veya ortamda yeniden derlenen APK'nın birebir hash eşitliği garanti edilmez. APK'lar kaynak kodu tesliminin parçası olarak depoya eklenmez.

## 8. Veri sağlayıcısı ve yayımlama

[biquote kullanım koşulları](https://api.biquote.io/terms.html) 16.12.2026 tarihinde incelendi. Uygulama içinde fiyat/geçmiş gösterimi ve ürün içi önbellek koşullu olarak izin verilen kullanım kapsamındadır. Ham veri akışını veya kayıtlı fiyat verisini ayrı bir veri ürünü veya herkese açık API olarak dağıtmamak gerekir. Üçüncü taraf veri kaynaklarının hakları ve koşulları ayrıca geçerli olabilir. Fiyatların kesin işlem fiyatı olduğu iddia edilmez; ücretsiz servis için kesintisiz erişim garantisi yoktur.

Kaynak kodu deposuna kişisel SDK ayarı, özel anahtar, erişim belirteci, cihaz önbelleği veya ham fiyat arşivi eklenmez. Tarama ve doğrulama logları, öğrenci numaraları içeren akademik rapor ve kişisel hesap ekran görüntüleri repo dışında saklanır. README görselleri arayüz gösterimidir; üzerlerindeki tarihli fiyatlar ham veri akışı veya ayrı bir veri ürünü olarak sunulmaz.

## 9. Kontrol listesi

- [x] Güncel OSV paket taraması.
- [x] Nihai kaynak kapsamının kalıp tabanlı Git gizli bilgi kontrolü.
- [x] Gradle Wrapper bütünlük kontrolü.
- [x] Release manifesti, APK imza durumu, ZIP ve ELF hizalama.
- [x] Çevrimdışı fiyat/geçmiş testi.
- [x] Önceki derleme güvenlik bildirimleri için sürüm sabitlemeleri ve güncel OSV doğrulaması.
- [x] 17.12.2026 tarihli nihai yayımlama öncesi Git geçmişi, hassas bilgi ve erişim kontrolü.
- [x] 29.12.2026 belge güncellemesi kapsamındaki üç README görselinin görsel gizlilik kontrolü.

Bu liste tarihli kanıtları özetler; 29.12.2026 itibarıyla yeni OSV sorgusu, APK üretimi veya uygulama güvenlik denetimi yapıldığı anlamına gelmez.
