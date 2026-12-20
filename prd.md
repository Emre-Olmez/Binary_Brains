# Binary Brains · Ürün gereksinimleri

**KODROTA | Hackathon MVP** · [Teslim planı](roadmap.md) · [Geliştirme kuralları](Agent.md)

Kullanıcı yürüyüş, koşu veya bisikletle puan biriktirir. Puanını seçtiği amaca yönlendirir. Şirketin STK'ya yaptığı ödemenin sonucunu aynı uygulamada görür.

**Başarı ölçütü** — Saatte başlayan bir örnek koşuyu katılımcının doğru bakiyesine, oradan tek bir bağışa, doğrulanmış bir dönem ödemesine ve yalnız katkı sahiplerinin görebildiği bir gönderiye kadar izleyebilmek.

## 1. Belgenin sınırı

- **Karar** ekibin belirlediği ürün kuralıdır. Değişikliği ürün sahibi ile karara bağlanır.
- **MVP varsayımı** geliştirmeyi başlatan öneridir. Sayısal değerler, ekran tercihleri, süre ve limitler bu sınıftadır. Sözleşme veya saha verisi sayılmaz.
- **Simülasyon** görünür biçimde etiketlenen kurgu hesap, ölçüm, rapor veya ödemedir. Gerçek banka transferi ve ticari veri paylaşımı yapılmaz.
- Gereksinim kimlikleri kalıcıdır. Görevler ve doğrulama kanıtları [yol haritasında](roadmap.md) izlenir. Bir gereksinimin burada yazması özelliğin teslim edildiği anlamına gelmez.

## 2. Aktörler ve sınırlar

| Aktör | Yapabildiği işlem | Yetki sınırı |
| --- | --- | --- |
| Katılımcı | Kendi aktivitesini kaydeder, etkinlik açar, katılır ve puan bağışlar | Başkasının hareketini, bakiyesini veya bağışını okuyamaz |
| Düzenleyici | Katılımcı olarak etkinlik şartlarını belirler ve iptal eder | Katılımcı adına puan üretemez, özel sağlık kayıtlarını göremez |
| Şirket | Kendi örnek araştırma özetini ve sözleşme dönemini görür, ödeme bildirir | Tahsilatı onaylayamaz, bireysel hareketlere erişemez |
| STK | Kendi hesabına gelen tutarı doğrular ve sonuç gönderisi yayımlar | Şirket adına ödeme bildiremez, başka STK'nın dönemini değiştiremez |

Şirket haftalık, aylık veya yıllık anlaşma uyarınca puana karşılık gelen tutarın tamamını doğrudan STK'ya öder. Platform bağıştan pay almaz. Gelir hedefi uygulamaya uyumlu kişiselleştirilmiş reklamlardır. İlk sürümde yalnız etiketli, statik örnek reklam kullanılır.

## 3. İşlevsel gereksinimler

| Kimlik | Karar veya çalışma varsayımı | Doğrulama |
| --- | --- | --- |
| FR-01 | **Karar.** Telefon ve Huawei saat deneyimi. Yürüyüş, koşu ve bisiklet. Başlat, duraklat, sürdür, bitir ve kaynağı belli özet. MoveFor, hazır hedef haritasını çevrimdışı gösterir. Yaklaşık uzaklık için konum izni isteğe bağlıdır. | AC-03, AC-07, AC-15 |
| FR-02 | **Karar.** Günlük kişisel hedefe elle adım, mesafe veya aktivite girilemez. Arayüz giriş sunmaz, sunucu da reddeder. | AC-04, AC-11 |
| FR-03 | **Karar.** Her kullanıcı kişisel veya topluluk etkinliği açabilir. İki türde de elle kaydedilen uygun hareket puan kazandırır. Katılım tek başına puan getirmez. | AC-01, AC-05, AC-06 |
| FR-04 | **Karar.** Hedef kişi başına. Tamamlanmayan hedefte gerçekleşen mesafe korunur. Günlük ve haftalık adım hedefleri etkinlikten bağımsızdır. Bir hareket yalnız bir kez puan kazandırır. | AC-02, AC-06–09 |
| FR-05 | **Varsayım.** Tek aktif etkinlik. Yerinde tek oturum veya uzaktan birikimli hedef. Örnek 30 günde 100 km. İleri tarihli kayıt günlük hedefi durdurmaz. | AC-01, AC-02 |
| FR-06 | **Karar.** Serbest puanlar herhangi bir anlaşmalı STK'ya, etkinlik puanları yalnızca etkinliğin STK'sına gider. Birikim ve bağış zamanı kullanıcının kontrolündedir. | AC-05, AC-09, AC-10 |
| FR-07 | **Karar.** Şirket ödemeyi bildirir. STK tahsilatı doğrular. Teyit edilen tutar, dönem ve toplam puan katkı sahiplerine yayımlanır. | AC-12–14 |
| FR-08 | **Varsayım.** Takip ve araştırma amacı ayrı seçimlerdir. Araştırma reddi puan hakkını etkilemez. Elle beyan, sensör ölçümü olarak raporlanmaz. | AC-11, AC-16 |
| FR-09 | **Simülasyon.** Aynı parkurda 40 kurgusal katılımcı, izinli örnekler üzerinden medyan tempo ve tamamlama oranı. Gerçek kişi satırı, ham rota veya sağlık verisi dışarı çıkmaz. | AC-16 |
| FR-10 | **Varsayım.** Bugün ekranında günlük 10.000 adım, pazartesiden pazara toplam 70.000 adım, seri ve aktif etkinlik ayrı görünür. Geçmişte puanın kaynağı, bekleyen bağış ve yayımlanan sonuç ayrılır. | AC-02, AC-13, AC-15 |
| FR-11 | **Simülasyon.** Listeye tek örnek reklam kartı yerleştirilir. Aktivite, ödeme ve bağış onayı reklamsız kalır. | AC-16 |

### Etkinlik ve hareket

Oluşturan kişi başlık, anlaşmalı STK, spor, kişi başı mesafe, başlangıç, bitiş ve katılım biçimini seçer. Yerinde etkinlikte buluşma noktası gerekir. İlk katılımdan sonra STK, hedef ve spor sabitlenir. Kişisel/topluluk katılımcı kapsamını, yerinde/uzaktan hareketin biçimini ifade eder.

- Süre içinde ve katıldıktan sonra yapılan uygun spor sayılır. Elle kayıt etkinlik ekranında kaynağıyla gösterilir. Farklı spor geçmişte tutulabilir, aktif etkinlik boyunca serbest puan oluşturmaz.
- Duraklatma etkinlikten ayrılma sayılmaz. Birikimli hedefte bir koşuyu bitirmek etkinliği bitirmez. Etkinliğe giriş ve çıkış adım hedeflerini değiştirmez.
- Seri, yerel takvimde art arda 10.000 adıma ulaşılan günleri sayar. Fazla adımlar haftaya dahil edilir. Telefon sayacı izinle çalışır. Sensör yoksa örnek ölçümler açıkça etiketlenir ve gerçek toplamlara eklenmez.
- Geç gelen saat kaydı, hareket zamanına göre işlenir. Aynı kişinin aynı koşusu iki kaynaktan gelirse tek aktivite altında tutulur. Belirsiz çakışmada ikinci kazanım incelemede görünür.

### Puan hesabı ve bakiye

| Parametre | Demo varsayımı |
| --- | --- |
| Yürüyüş veya koşu | 1 km → 10 puan |
| Bisiklet | 1 km → 5 puan |
| Yalnız bireysel adım ölçümü | 100 adım → 1 puan. Aynı sürede mesafeden tekrar kazanım yok |
| Bireysel puan üst sınırı | Günlük 100 puan. Adım hedeflerinin ilerlemesi ve hareket geçmişi devam eder. Arka plan sayacı ayrıca puan üretmez |
| Etkinlik | Günlük sınıra girmez. Üst sınır kişi başına hedef mesafesidir |
| Bağış oranı | Örnek sözleşmede 1 puan → 10 kuruş. Canlı oran sözleşmeye bağlıdır |

Mesafe metre, puan binde birim, para kuruş cinsinden tutulur. Kesirler birikir. Tam puan bağışlanabilir. Kullanıcı açıkça onaylarsa STK'ya bağlı puanlarına serbest puan ekler. Süre sonu, nakit çekme, kullanıcıya transfer ve otomatik bağış yoktur.

### Ödeme yaşam döngüsü

| Geçiş | Gerekli işlem | Geçişi engelleyen durum |
| --- | --- | --- |
| Kullanılabilir → Ödeme bekleniyor | Kullanıcı çevrimiçi miktarı ve STK'yı onaylar. Bakiye, tahsis ve dönem birlikte kaydedilir. | Yetersiz veya başka STK'ya ayrılmış bakiye |
| Ödeme bekleniyor → Teyit bekleniyor | Şirket dönem toplamını kapatır ve ödeme referansını bildirir. Yeni bağış yeni döneme gider. | Yetkisiz kurum, tekrar bildirim |
| Teyit bekleniyor → İncelemede / Tahsil edildi | STK tutarı, dönemi ve referansı kontrol eder. Eksik tutarda düzeltme gerekir. | Şirketin kendisini onaylaması |
| Tahsil edildi → Yayımlandı | STK toplam puanı, tutarı ve dönemi tek gönderide yayımlar. Her katkı sahibine bir bildirim gider. | Teyitsiz işlem, ikinci yayın veya ilgisiz kullanıcı |

## 4. Sürüm sınırı ve kalite

**MVP** — Hazır roller, telefon ve tek saat profili, iki örnek STK, tek şirket, çevrimdışı kayıt, kaynak eşleştirme, puan, bağış, kurum teyidi, sonuç ve uygulama içi bildirim. Donanım desteği gerçek cihazda ayrıca kanıtlanır. Bağlantı yoksa simülatör açıkça etiketlenir.

**Zaman kalırsa** — Özel davet, kontenjan, ikinci bildirim kanalı ve ek filtreler.

**Sonraki sürümler** — Yarış, arkadaşlık, takımlar, sıralama, rozetler, canlı harita, mesajlaşma, antrenman koçu, gerçek kişiye para transferi, Apple HealthKit, Health Connect, kurumsal yönetim paneli ve reklam ağı. Animasyonlu oyunlaştırma frontend tasarımında değerlendirilecek.

**Canlı kullanıma çıkış** — Şirketlere izinli anonim veri sunma iş fikri ayrı doğrulama gerektirir. Kullanıcı izni tek başına ticari kullanım hakkı sağlamaz. [Huawei Health Kit koşulları](https://developer.huawei.com/consumer/en/doc/app/70941808/), veri işleme amacı, aktarım, saklama, yeniden kimliklendirme riski, tahsilat kanıtı ve sözleşme doğrulanmadan gerçek araştırma, sponsor hesabı ve reklam hedefleme açılmaz. Demo verisi sağlık deposuna yazılmaz.

### P0 teknoloji matrisi

**Seçim tarihi 20 Aralık 2026.** İlk kurulumu yapan geliştirici veya ajan aşağıdaki sürümleri kullanır. Sürüm değişiklikleri bu tabloda yönetilir. [Karar kaydı](docs/adr/P0-X-teknoloji-surumleri.md) kaynakları ve uyumluluk gerekçelerini, [çalışma sözleşmesi](Agent.md#sürüm-yönetimi) kilitleme adımlarını, [P0 planı](roadmap.md#p0-doğrulama-adımları) kabul kanıtlarını gösterir.

- **Seçildi** ifadesi ilk kurulum hedefini belirtir. Derleme, bağımlılık çözümleme ve cihaz sonuçları ilgili görev kaydında ayrıca kanıtlanır.
- **Koşullu** satırlar yalnız belirtilen fiziksel profil doğrulanırsa uygulanır. Model veya izin bilgisi eksikse P0-C simülatörle ilerler. FR-01 ve AC-15 için fiziksel destek açık kalır.

#### A · Android telefon

| Bileşen | Seçildi | Uygulama sınırı |
| --- | --- | --- |
| Android SDK | `minSdk = 24`, `compileSdk = 37`, `targetSdk = 37` | En düşük telefon sürümünü WorkManager belirler. API 24 ve 37 üzerinde çevrimdışı kuyruğu sına. |
| Derleme | Android Gradle Plugin `9.2.1`, Gradle Wrapper `9.7.0`, JDK `17`, SDK Build Tools `36.0.0` | AGP'nin varsayılan Build Tools sürümünü kullan. Java ve Kotlin JVM hedeflerini `17` yap. |
| Android birim testleri | Robolectric `4.18.1`, test JVM'i `21` | Android 17 desteği için ayrı test süreci kullan. API 24 ve 37 sonuçlarını, fiziksel cihaz ve emülatör kanıtlarından ayrı raporla. |
| Kotlin ve Compose derleyicisi | Kotlin `2.4.21`, `org.jetbrains.kotlin.plugin.compose` `2.4.21`, `com.google.devtools.ksp` `2.3.16` | AGP'nin yerleşik Kotlin desteğini kullan. Compose eklentisini `apps/android/build.gradle.kts` içindeki `plugins` bloğunda sürüm kataloğundan al. `org.jetbrains.kotlin.android` veya kapt ekleme. |
| Arayüz | `androidx.compose:compose-bom` `2026.09.00`, `activity-compose` `1.13.1`, `lifecycle-runtime-compose` ve `lifecycle-viewmodel-compose` `2.11.1` | Compose UI ve Material 3 sürümlerini BOM yönetir. Activity ve Lifecycle ayrı sabitlenir. |
| Kalıcı kuyruk | Room `2.8.5`, WorkManager `2.12.0` | `room-runtime` ve KSP ile `room-compiler` aynı sürümde kalır. `work-runtime` bekleyen kaydı yeniden gönderir. Alındı yanıtı (ACK) kalıcı yazımdan sonra döner. AC-07, AC-15 |

#### B · Sunucu ve HTTP

| Bileşen | Seçildi | Uygulama sınırı |
| --- | --- | --- |
| Modüler monolit | .NET `10` LTS, SDK `10.0.405`, `net10.0`, C# `14.0`, .NET ve ASP.NET Core Runtime `10.0.16` | Tek API süreci iş kurallarını ve yetki denetimini yürütür. SDK ve çalışma zamanı sürümlerini ayrı doğrula. |
| Veri erişimi ve göç | EF Core, Relational, Design ve yerel `dotnet-ef` `10.0.16` | `Microsoft.EntityFrameworkCore` ailesini aynı yamada tut. Design ve göç aracı geliştirme içindir. |
| Veritabanı | PostgreSQL `18.7`, `Npgsql.EntityFrameworkCore.PostgreSQL` ve `Npgsql` `10.0.4` | Tek kalıcı sunucu veritabanı. İşlem, tekillik ve eşzamanlılık testlerini gerçek PostgreSQL üzerinde yap. AC-10, AC-12–14 |
| HTTP sözleşmesi | API `v1`, OpenAPI `3.1.2`, `info.version` başlangıcı `1.0.0` | `contracts/http/openapi.yaml` B'ye aittir. A aynı örnekleri tüketir. OpenAPI biçim sürümü ile ürün API sürümü bağımsızdır. |

#### C · Saat ve telefon bağlantısı

| Bileşen | Durum ve sürüm | Uygulama sınırı |
| --- | --- | --- |
| Saat mesajları | **Seçildi** · Saat `v1`, JSON Schema Draft `2020-12` | `contracts/watch/activity-v1.schema.json` için `$schema` değeri `https://json-schema.org/draft/2020-12/schema`. Şema sürümü, oturum kimliği ve kayıt revizyonu ayrı alanlardır. |
| Simülatör | **Seçildi** · CPython `3.12`, `jsonschema==4.26.0` | `tools/watch-sim/` içinde çalışır. Kaynak `demo` olur. Telefonla aynı kayıt ve ACK örneklerini kullanır. Huawei hesabı veya SDK gerekmez. |
| Fiziksel saat | **Koşullu** · HUAWEI WATCH 5, HarmonyOS `5.1.0` (API `18`), DevEco Studio `5.1.0.849`, HarmonyOS SDK `5.1.0` (`Ohos_sdk_public 5.1.0.110`) | Bu referans profilde ArkTS, ArkUI ve Stage modeli kullanılır. Lite Wearable çıkarsa C, JS ve uyumlu SDK sürümlerini model kanıtıyla yeniden seçer. |
| Android bağlantısı | **Koşullu** · Android `14` (API `34`) prova telefonu, `com.huawei.hms:wearengine:5.0.3.304`, Huawei Health en az `14.0.12.310` | A telefon adaptörünü, C saat yeteneklerini doğrular. Bu SDK sürümü yalnız telefona aittir. Diğer Android sürümlerinde saat bağlantısı ayrıca sınanır. |

#### X · Docker ve merkezi log

**Karar** — Geliştirme ve test bağımlılıkları Docker içinde çalışır. Ana makineye PostgreSQL, SDK, Python veya log servisi kurulmaz. Gerçek cihaz ve imza testleri ayrı ortam kanıtı taşır. Android, saat ve API imajlarını ilgili alanlar P0'da sağlar. Mevcut [Compose dosyası](compose.yaml) ortak altyapıyı ve test araçlarını çalıştırır.

| Bileşen | Seçim | Sınır |
| --- | --- | --- |
| Docker | Linux konteynerleri. Doğrulanan ortam Engine `29.10.2`, Compose `5.8.1` | Test edilen sürümler referanstır. `up --wait`, sağlık kontrolleri ve servis profilleri çalışmalıdır. |
| Kalıcı veri | B tablosundaki PostgreSQL, Alpine imajı | `db` yalnız veri ağında. İş kayıtları ve loglar ayrı birimlerde tutulur. |
| Merkezi log | VictoriaLogs `1.56.0` ve Nginx `1.30.9` | Geliştirme ortamında 7 gün, eski günlük bölümleri temizlemek için 1 GiB eşik. Yerel arayüz yalnız sorgu içindir. |
| Geçit ve araçlar | CPython `3.12.16`, Git `2.56.1`, PostgreSQL istemcisi `18.7` | `log-gateway` standart Python kütüphanesiyle çalışır. Git ve SQL istemcisi yalnız araç imajındadır. |

**Doğrulama** — [P0-X hazırlığında](roadmap.md#docker-hazırlığı) yapay bir olayın iz kimliğiyle bulunmasını ve fazladan alanların reddini göster. P0-B'de gerçek API olayını ayrıca sına. AC-10, AC-14 ve AC-16 için log kesintisi bakiyeyi veya yetki kararını değiştirmemeli. Ham kimlik, konum, sağlık ölçümü, erişim bilgisi ve ödeme referansı loga girmez. Puan ve ödeme mutabakatının kaynağı PostgreSQL iş kayıtlarıdır.

Sürüm yenilerken JDK ve CPython'ın ilgili serideki güvenlik yamalarını değerlendir, imaj özetini ve doğrulama kanıtını birlikte güncelle. [Altyapı kararı](docs/adr/P0-X-docker-log.md) saklama, izleme ve geri alma koşullarını tanımlar.

## 5. Kabul senaryoları

Aşağıdaki örnekler test şartıdır. Sonuçlar ilgili görev kaydında kanıtlanır.

| Kimlik | Girdi ve beklenen gözlem |
| --- | --- |
| AC-01 | İki katılımcı 5'er km koşar. İkisinin de kişisel ilerlemesi 5 km kalır. |
| AC-02 | Planlı ve aktif etkinlikler hedefleri ve seriyi durdurmaz. Günlük sayaç gece yarısında, haftalık sayaç pazartesi başında yenilenir. Birikimli hedefte tek koşudan sonra kalan mesafe korunur. |
| AC-03 | Farklı günlerde 5 km yürüyüş ve koşu 50'şer, 5 km bisiklet 25 puan getirir. Konum reddi aktiviteyi ve puanı engellemez. İşaretli hedef izinsiz de görünür. Cihaz konumu saklanmaz. |
| AC-04 | Günlük ekranda 5.000 adım yazma alanı yoktur. Elle giriş isteği reddedilir. Cihazın 5.000 adımı 50 puandır. |
| AC-05 | Kişisel etkinlikte elle 3 km koşu, yalnız ilgili STK'ya bağlı 30 puan verir. Serbest bakiye sabit kalır. |
| AC-06 | Topluluk etkinliğinde elle 3 km koşu 30 puandır. Aynı koşu saatten gelince toplam yine 30'dur. |
| AC-07 | Telefon ve saat aynı 5 km'yi gönderir. Tekrarlar dahil toplam 50 puandır. |
| AC-08 | 12 km bireysel koşu 100 puandır. 100 km hedefli etkinlikte 12 km koşu 120 puandır. |
| AC-09 | A etkinliğinden 80 km'de çıkınca 800 puan A'da kalır. B bunları alamaz. Günlük ve haftalık toplamlar ile seri değişmez. |
| AC-10 | Aynı bağışa iki kez basmak tek kayıt üretir. İki cihaz aynı bakiyeyi aşamaz. Yeniden başlatma bakiyeyi değiştirmez. |
| AC-11 | Araştırma reddi puanı etkilemez. Cihaz yoksa günlük puan çıkmaz, iki etkinlik türünde de elle kayıt çalışır. |
| AC-12 | Şirket 100 TL bildirir, STK 90 TL alırsa yayın engellenir. Doğru tutar teyit edilene kadar inceleme sürer. |
| AC-13 | Yalnız aynı STK ve dönemde katkı sunanlar gönderiyi görür. Tekrar yayın ikinci bildirim üretmez. |
| AC-14 | Kullanıcı kurum adına, şirket STK adına ve başka kurum başka dönem adına işlem yapamaz. |
| AC-15 | Telefon bağlantısı kesilir. Özet korunur, tekrar teslimde tek kayıt kalır. Simülatör ile fiziksel cihaz ayrı raporlanır. |
| AC-16 | Sentetik raporda reddedenler ve elle kayıtlar ölçüm hesabına girmez. Canlı kişisel kayıtlar rapora, reklama veya sponsor hesabına geçmez. |

## 6. Jüri provası

A için 5 km etkinliğe katıl → 3 km'de bitir → A'ya ayrılmış 30 puanı gör → 20 serbest puanı koru → 30 puanı bağışla → şirket ekranında önceki 970 ile 1.000 puanı kapat → örnek 100 TL ödemeyi STK onaylasın → katılımcı kendi 30 puanını ve toplam 100 TL'yi ayrı görsün.

## Ürün değişiklikleri

Bu bölüm görev kayıtlarından üretilir. Kaydı olmayan işler henüz doğrulanmamıştır.

### A · Android

<!-- sync:A -->
- [P0-A](docs/changes/P0-A/001.md) · **sürüyor** — FR-01, FR-10, AC-07 ve AC-15 için Android kabuğu ve kalıcı kuyruk. Aynı özet tek kayıt kalır, kayıt kesinleşmeden ACK dönmez. P0 puan üretmez.
- [P1-A](docs/changes/P1-A/002.md) · **sürüyor** — FR-01, FR-06, FR-10 ve AC-10 için katılımcı ana ekranı, keşif, etkinlik ayrıntısı, mesafe, bağış onayı ve geçmiş yerel örneklerle yenilendi.
- [P2-A](docs/changes/P2-A/005.md) · **sürüyor** — FR-04, FR-10 ve AC-02 için etkinlikten bağımsız günlük 10.000 ve pazartesi–pazar toplam 70.000 adım hedefleri ayrıldı. Sensör ayrıca puan üretmez.
<!-- /sync:A -->

### B · Backend

<!-- sync:B -->
- [P0-B](docs/changes/P0-B/001.md) · **tamamlandı** — AC-14 ve AC-16 için Demo ortamında eksik oturum 401, yanlış kurum 403, yetkili kurum 200 alır. API puan üretmez. Log kesintisi erişimi değiştirmez.
<!-- /sync:B -->

### C · Saat

<!-- sync:C -->
- [P0-C](docs/changes/P0-C/001.md) · **tamamlandı** — FR-01 ve AC-15 için saat v1 demo kaydı ve ACK doğrulandı. Gerçek saat, imza ve izinler denenmedi. Telefon kuyruğu ve uygulama entegrasyonu A ve X kanıtı gerektirir.
- [P1-C](docs/changes/P1-C/002.md) · **sürüyor** — FR-01, AC-07 ve AC-15 için oturum akışının telefon provasında enqueue yerine kullanılabildiği gösterildi. P0-X açık. Gerçek telefon kuyruğu, API ve fiziksel saat ile P1-C.02 provası denenmedi.
<!-- /sync:C -->

### X · Entegrasyon

<!-- sync:X -->
- [P0-X](docs/changes/P0-X/009.md) · **sürüyor** — AC-07 ve AC-15 için simülatörün iki teslimi telefonda tek kayıt olur. Telefonun ACK'si yeniden gönderimi durdurur. Sonuç Robolectric ve simülatör kanıtıdır.
- [P1-X](docs/changes/P1-X/001.md) · **sürüyor** — FR-01, FR-06, FR-07 ve FR-10 için yerel veriyle katılımcı, STK ve firma ekranları yenilendi. Ödeme, kalıcı defter ve API doğrulaması açık.
- [P2-X](docs/changes/P2-X/004.md) · **sürüyor** — FR-01, FR-06 ve FR-07 için README, Burdur Gölü örneğinde hareketten bağışa ve ödeme teyidine giden adımları gösterir. Ürün kuralları değişmedi.
<!-- /sync:X -->
