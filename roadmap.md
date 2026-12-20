# Binary Brains · Üç kişilik teslim planı

**Hedef** — [Ürün gereksinimlerini](prd.md) önce tek bir akışta çalıştırmak, ardından kapsamı ve dayanıklılığı tamamlamak. [Agent.md](Agent.md) dal, inceleme, sözleşme ve kayıt kurallarını tanımlar.

## 1. Çalışma düzeni

Üç geliştirici birer alan alır. A, B ve C paralel çalışır. **X ayrı bir kişi değildir.** Faz sonundaki birleştirme ve doğrulama görevi sırayla üç geliştiriciden birine geçer. X görevi için de ayrı dal açılır.

| Alan | Tek yazıcı olduğu yollar | Tükettiği sözleşme | İkinci göz |
| --- | --- | --- | --- |
| A · Android | `apps/android/`, `tests/android/` | HTTP ve saat mesajları | C |
| B · Backend | `backend/`, `contracts/http/`, `tests/api/`, `infra/api/` | İş kuralları ve örnek olaylar | A |
| C · Saat | `apps/watch/`, `contracts/watch/`, `tests/watch/`, `tools/watch-sim/` | Aktivite ve teslim kuralları | B |
| X · Dönüşümlü | Kök dosyalar, `.github/`, ortak araçlar, `tests/e2e/`, `docs/adr/` | Üç alanın sonuçları | X görevini üstlenmeyen bir geliştirici |

- Her alan kendi testlerini, bağımlılık kilitlerini ve üretilen istemcilerini kendi dizininde tutar. Android ve saat için tek bir ortak kök derleme dosyası açılmaz.
- Tek geliştirici tek görevi sahiplenir. Yeni iş için `develop` üzerinden kısa dal açılır. Başkasının görev dalı taban alınmaz.
- Herkes kendi görev kaydını yazar. Üç ana belgenin A, B, C ve X güncelleme bölümlerini araç ayrı ayrı üretir. Herkesin düzenlediği tek bir ilerleme sayacı, tarih satırı veya ortak onay kutusu yoktur.
- Aynı elle yazılmış paragrafı etkileyen iki değişiklik çıkarsa faz sorumlusu önce ortak kuralı ayrı bir X değişikliğiyle birleştirir. Diğer dallar güncel `develop` ile devam eder.

## 2. Paralel çalışmayı başlatan sözleşmeler

İlk fazın ilk saatinde üç geliştirici aşağıdaki örneği kullanır. Bu bir tasarım girdisidir. Henüz üretilmemiş dosyalar aşağıda teslim olarak tarif edilir.

| Sözleşme | Yayınlayan | İlk teslim | Bağımlı kişi nasıl ilerler? |
| --- | --- | --- | --- |
| HTTP v1 | B | `contracts/http/openapi.yaml`, başarılı ve hatalı istek örnekleri | A kendi dizinindeki sahte sunucuyu aynı örneklerle çalıştırır |
| Saat v1 | C | `contracts/watch/activity-v1.schema.json`, kayıt ve alındı örnekleri | A bağımsız sahte saat kaynağıyla test eder |
| Jüri senaryosu | P0-X | `tests/e2e/` altında beklenen sonuçlar ve veri sıfırlama yöntemi | B sunucu verisini, A görünümü, C mesajları ayrı üretir |

**Ortak test girdisi** — Katılımcı `event-a` etkinliğine koşudan önce katılmıştır. Etkinliğin STK'sı `ngo-a`, kişi başı hedefi 5.000 m, başlangıçtaki serbest bakiye 20 puandır. Koşu boyunca etkinlik aktiftir. Aşağıdaki değerler test girdisidir. Alan adlarını B ve C kendi şemalarında tanımlar.

| Bilgi | Sabit değer |
| --- | --- |
| Kaynak, spor, oturum, revizyon | `demo`, `running`, `session-037`, `1` |
| Başlangıç ve bitiş | `2026-12-01T09:00:00Z` ve `2026-12-01T09:20:00Z` |
| Mesafe ve aktif süre | 3.000 metre, duraklamasız 1.200 saniye |

C aynı özeti iki kez yollar. A ilk kalıcı yazımdan sonra ACK döner. İlk ACK kaybolursa aynı oturum ve revizyonu tekrar onaylar. P0'da telefonda tek bekleyen kayıt kalır. P1'de gerçek API tek aktivite için `ngo-a`'ya ayrılmış 30 puan hesaplar. Serbest bakiye 20 puan kalır. Üretimde istemcinin beyanı yetki kanıtı olamaz.

Bir sözleşmede alan değişikliği önce sahibi tarafından küçük bir PR ile yayımlanır. Tüketici incelemesi ve geriye uyumluluk testi gerekir. Önce isteğe bağlı alan eklenir, okuyucular geçirilir, eski alan sonraki sürümde kaldırılır. Kırıcı değişiklik yeni sürüm alır.

## 3. Fazlar ve teslim koşulları

Her tabloda görev kimliği, bağımlılık, teslim ve doğrulama vardır. Kayıt yoksa durum **planlandı**. Her fazda ilk üç satır paraleldir. X önceki üç teslimi birlikte sınar. Bir sonraki fazın bağımsız tasarım ve testleri önceden hazırlanabilir. Önceki geçiş kanıtlanmadan sonraki faz tamamlandı sayılmaz.

### P0 · Entegrasyon riskini kaldır

| Görev | Önkoşul | Teslim ve kabul |
| --- | --- | --- |
| P0-A | Yok | Android uygulama kabuğu, yerel kayıt kuyruğu ve iki sahte kaynak. Aynı örnek iki kez okutulunca tek bekleyen satır kalır. AC-07, AC-15 |
| P0-B | Yok | API iskeleti, yerel PostgreSQL, ilk migration, HTTP v1, demo hesapları ve iki STK. Boş veritabanından kurulumu ve kullanıcı/kurum ayrımını göster. AC-14 |
| P0-C | Yok | Model, işletim sistemi, imza, sensör ve Wear Engine izin matrisi. Saat v1, tek özet ve alındı mesajı, çalışan simülatör. Gerçek cihaz kanıtı ayrıca tutulur. AC-15 |
| P0-X | P0-A, P0-B, P0-C | **B** ortak örneğin iki sözleşmede aynı anlamı taşıdığını ve temiz kurulum adımlarını doğrular. Cihaz engeli varsa demo yolunu işaretler. |

#### P0 doğrulama adımları

[Sürüm tablosu](prd.md#p0-teknoloji-matrisi) kurulum girdisidir. Aşağıdaki kontroller ilgili proje, kilit dosyaları ve testler oluşturulduğunda çalışır. Eksik aracı veya projeyi görev kaydına `denenmedi` gerekçesiyle yaz.

**A · Telefon** — `apps/android/` içinde çalış. Windows'ta `./gradlew` yerine `.\gradlew.bat` kullan.

1. `./gradlew --version` ile Gradle ve JVM'i doğrula. Bu çıktıda Kotlin satırı Gradle'ın kendi derleyicisini gösterir. Projenin Kotlin eklentisini `./gradlew buildEnvironment :app:buildEnvironment` ile, AndroidX sürümlerini `./gradlew :app:dependencies --configuration debugRuntimeClasspath` ile karşılaştır.
2. `./gradlew :app:checkDebugAarMetadata :app:assembleDebug :app:lintDebug :app:testDebugUnitTest` komutuyla SDK uyumunu, derlemeyi, Lint ve birim testlerini doğrula.
3. En düşük ve hedef API'de sunucu bağlantısını kes, aynı özeti iki kez ver ve uygulamayı yeniden başlat. Tek bekleyen kayıt korunmalı.

**B · API** — `backend/` içinden çalış. Çözümde `tests/api/` projelerinin de yer aldığını kontrol et.

1. `dotnet --version` ve `dotnet --list-runtimes` ile SDK'yı ve kurulu çalışma zamanlarını kontrol et. `dotnet tool restore` ardından `dotnet ef --version` çalıştır.
2. `dotnet restore --locked-mode` ardından `dotnet package list --include-transitive --no-restore` ile çözümlenen sürümleri kontrol et. `dotnet build --no-restore` ile derle.
3. Test sunucusunda `SHOW server_version` çalıştır. Boş test veritabanına ilk göçü uygula, demo hesaplarını yükle ve `dotnet test --no-build` çalıştır. Başka kurumun kaydına erişim reddedilmeli. HTTP örnekleri sözleşmeye uymalı.

**C · Saat** — `tools/watch-sim/` ortamında çalış.

1. `python --version` ve `python -m pip show jsonschema` ile sürümleri denetle. `Draft202012Validator.check_schema` ile şemayı, sonra doğrulayıcının `validate` yöntemiyle kayıt ve ACK örneklerini sına. Revizyonsuz girdi reddedilmeli.
2. İlk ACK'yi düşür. Aynı kayıt yeniden gönderilmeli. Eski ACK yeni revizyonu silmemeli. Simülatör komutunu ve sonucunu kaydet.
3. Fiziksel cihaz için model, OS, SDK, imza uygunluğu, izinler, sensör ve çift yönlü mesaj sonuçlarını ayrı yaz. Bilinmeyenleri açık bırak.

**X · Entegrasyon** — Temiz kurulumda alanların komutlarını tekrarla. `session-037` için iki sözleşmedeki birimleri, UTC aralığını ve kaynağı karşılaştır. İki teslim tek kalıcı kayıt üretmeli. Gerçek API'de puan kazanımı P1-X'te sınanır.

**Geçiş** — A, B ve C ortak bir kimlik ve birimle çalışır. Fiziksel cihaz izni bekleniyorsa simülasyonla P1 açılır. Donanım kontrolü açık kalır.

### P1 · İlk uçtan uca bağış

| Görev | Önkoşul | Teslim ve kabul |
| --- | --- | --- |
| P1-A | P0-X | Hazır A etkinliği, özet, serbest/ayrılmış bakiye, puan onayı, kurum ve sonuç görünümü. Sahte API ile önce ekran akışını doğrula. AC-05, AC-10, AC-13 |
| P1-B | P0-X | Aktivite kabulü, tek ödül, puan defteri, bağış, dönem, şirket bildirimi, STK teyidi ve tek sonuç gönderisi. 970 + 30 → 1.000 puan → örnek 100 TL. AC-10, AC-12–14 |
| P1-C | P0-X | Başlat, duraklat, sürdür, bitir ve telefona gönder. Alındı cevabı kaybolduğunda aynı kimlikle tekrar ilet. AC-07, AC-15 |
| P1-X | P1-A, P1-B, P1-C | **A** temiz demo verisiyle [jüri provasını](prd.md) baştan sona yürütür. Her adımda aynı kayıt izlenebilir. |

**Geçiş** — Tekrarlı aktivite toplamı değiştirmez. STK onayından önce gönderi görünmez. Üç rolün ekranları ortak veriye dayanır.

### P2 · Gerçek ürün kuralları

| Görev | Önkoşul | Teslim ve kabul |
| --- | --- | --- |
| P2-A | P1-X | Etkinlik oluşturma, katılma, ayrılma, günlük hedef ve seri. Elle giriş yalnız kişisel ve topluluk etkinliklerinde açılır. Çevrimdışı durum görünür. AC-01–06, AC-09, AC-11 |
| P2-B | P1-X | Üç sporun puanlaması, günlük sınır, etkinlik zaman aralığı, kısmi hedef, otomatik/elle kayıt eşleştirmesi, gecikmiş kayıt ve STK kısıtı. AC-01–11 |
| P2-C | P1-X | Üç sporun kaynağını ayırt eden mesajlar, kesinti, ekran kapanması, geç teslim ve iki ayrı koşu örnekleri. Desteklenmeyen sensörler açıkça belirtilir. AC-03, AC-06–08, AC-15 |
| P2-X | P2-A, P2-B, P2-C | **C** elle girilen 3 km'nin saatten tekrar gelmesini ve A için 80 km'de ayrılmayı sınar. AC-06, AC-09 |

**Geçiş** — Etkinlikten ayrılan kişinin ayrılmış puanı korunur. Günlük hedefte elle veri üretilemez. Aynı koşu iki defa ödüllendirilmez.

### P3 · Kurumlar, mahremiyet ve güvenilirlik

| Görev | Önkoşul | Teslim ve kabul |
| --- | --- | --- |
| P3-A | P2-X | Araştırma tercihi, örnek rapor, ödeme uyuşmazlığı, bildirim kutusu, statik reklam alanı, hesap değişimi ve erişilebilirlik. AC-11–16 |
| P3-B | P2-X | Nesne bazlı yetki testleri, dönem kilidi, outbox, mutabakat, 40 sentetik kayıt ve izinli payda. Canlı veriden rapora geçiş testi. AC-10–14, AC-16 |
| P3-C | P2-X | Cihaz veya simülatör test raporu, tekrar gönderim ve bağlantı kopma örnekleri, izin reddi, hassas veri içermeyen hata ayıklama. AC-07, AC-15, AC-16 |
| P3-X | P3-A, P3-B, P3-C | **B** yanlış dönem, 90/100 TL uyuşmazlığı, çift harcama ve veri ayrımını birlikte sınar. Hata açıkken sürüm çıkmaz. |

### P4 · Sunum ve aday sürüm

| Görev | Önkoşul | Teslim ve kabul |
| --- | --- | --- |
| P4-A | P3-X | Telefon paketini temiz cihazda kur. Kapanma, boş durumlar, hesaplar ve çevrimdışı akışı doğrula. |
| P4-B | P3-X | Tekrarlanabilir kurulum, demo sıfırlama, veritabanı geri yükleme, eşzamanlı 40 örnek kullanıcı ve mutabakat sonucu. |
| P4-C | P3-X | Saat paketi, model/sürüm kanıtı, yedek simülatör ve çevrimdışı prova. Gerçek cihaz ve demo sonuçları ayrı raporlanır. |
| P4-X | P4-A, P4-B, P4-C | **A** AC-01–AC-16 kanıtlarını tek tek ilişkilendirir, üç dakikalık prova yapar ve bilinen sınırlamaları sürüm notuna yazar. |

**Geçiş** — Para hareketi ve veri kaynağı etiketi görünür. Başarısız veya denenmeyen kabul maddesi açıkça kaydedilir. Simülasyon başarısı gerçek saat desteğini kapatmaz. Sürüm ve yayın ayrıca yetkilendirilir.

## 4. Engeller ve kapsam kesintisi

- İzin gecikirse C aynı sözleşmeyi kullanan simülatörü teslim eder. A ve B fiziksel cihaz beklemez.
- API gecikirse A örnek yanıtları kullanır. B gerçek servis ile sözleşme testini geçirir. P1-X için sahte HTTP yanıtı yeterli değildir.
- Zaman daralırsa önce özel davet, kontenjan, ek filtreler ve görsel süslemeler ertelenir. Doğru STK, tek ödül, yetki, veri ayrımı ve ödeme teyidi korunur.
- MVP sonrasında yarış, arkadaş ekleme, takım sıralaması ve rozetler tekrar değerlendirilir. Gerçek ticari kullanım öncesi izin, sözleşme, ödeme kanıtı ve verinin işleme koşulları doğrulanır.

## 5. Takip

`P0-A` gibi görevler için her değişiklikte ayrı bir kayıt açılır. Örneğin `docs/changes/P0-A/001.md`. En son sıra numarası güncel durumu verir. Sıra numarası tamamlanmış iş sayısı değildir. Tamamlanan işlerin test kanıtı kayıttadır. Hazırlık belgeleri `P0-X` görevinin ilk kaydında belirtilir, uygulama geliştirmesi teslim edilmiş sayılmaz.

## Güncel görev durumu

Bu bölüm görev kayıtlarından üretilir. Kaydı olmayan işler henüz doğrulanmamıştır.

### A · Android

<!-- sync:A -->
Henüz kayıt yok.
<!-- /sync:A -->

### B · Backend

<!-- sync:B -->
Henüz kayıt yok.
<!-- /sync:B -->

### C · Saat

<!-- sync:C -->
Henüz kayıt yok.
<!-- /sync:C -->

### X · Entegrasyon

<!-- sync:X -->
- [P0-X](docs/changes/P0-X/003.md) · **planlandı** — P0-A/B/C için kurulum ve doğrulama adımları tanımlandı. P0-X geçişi alan teslimlerini bekliyor. Ortak örnekte P0 tek kaydı, P1 tek kazanımı sınar.
<!-- /sync:X -->
