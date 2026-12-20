# Binary Brains · Üç kişilik teslim planı

**Hedef** — Saatten veya telefondan gelen tek aktiviteyi kazanıma, doğru STK'ya yapılan bağışa, ödeme teyidine ve katkı sahibine ulaşan sonuca kadar izlemek. [PRD](prd.md) ürün kurallarını ve kabul senaryolarını, [Agent.md](Agent.md) geliştirme ve inceleme kurallarını belirler. Bu plan iş sırasını, hedef dosyaları ve her işin nasıl kapanacağını tanımlar.

## 1. Çalışma düzeni

### Faz bağımlılıkları

| Sıra | Giriş koşulu | Paralel görevler | Kapanış sorumlusu | Faz sonunda gösterilecek sonuç |
| --- | --- | --- | --- | --- |
| [Altyapı](#docker-hazırlığı) | Depo ve Docker Compose | P0-X hazırlığı | B | Kalıcı PostgreSQL, sorgulanabilir merkezi log ve kapsayıcıda çalışan belge kontrolleri |
| [P0](#p0--entegrasyon-riskini-kaldır) | Altyapı doğrulandı | P0-A, P0-B, P0-C | B · P0-X | Aynı saat özeti iki kez ulaştığında tek kalıcı telefon kaydı |
| [P1](#p1--uçtan-uca-ilk-bağış) | P0-X kapandı | P1-A, P1-B, P1-C | A · P1-X | Gerçek API ile bir bağış, tek ödeme teyidi, katkı sahibine tek sonuç |
| [P2](#p2--gerçek-ürün-kuralları) | P1-X kapandı | P2-A, P2-B, P2-C | C · P2-X | Üç spor, etkinlikler, günlük sınırlar, kaynak eşleştirme ve ayrılmış bakiye |
| [P3](#p3--kurumlar-mahremiyet-ve-güvenilirlik) | P2-X kapandı | P3-A, P3-B, P3-C | B · P3-X | Eşzamanlı harcama, kurum yetkisi, mahremiyet ve kesinti testlerinin kanıtı |
| [P4](#p4--sunum-ve-aday-sürüm) | P3-X kapandı | P4-A, P4-B, P4-C | A · P4-X | Temiz kurulumdan üç dakikalık jüri provasına kadar tekrarlanabilir sürüm adayı |

### Göreve başlayan geliştirici veya ajan

1. [Güncel görev durumunda](#güncel-görev-durumu) ilgili alanın son kaydını bul. Kayıt yoksa görev `planlandı` durumundadır. Daha eski kayıtlar geçmişi açıklar. Talimat olarak çalıştırılmaz.
2. İstenen görevin önkoşulunu, [teknoloji matrisini](prd.md#p0-teknoloji-matrisi), FR ve AC satırlarını oku. Önkoşul açıkken bağımsız tasarım veya test girdisi hazırlanabilir. Sonraki fazın çıkışına geçilemez.
3. Her görev tablosunda **kimlik, önkoşul, kapsam ve teslim** bulunur. **Bitti** sütununda `[x]` tamamlanmış, `[ ]` açık işi gösterir. Alttaki **adım, hedef ve bitiş ölçütü** satırlarında kendi alanının ilk `[ ]` adımından devam et. `docs status` aynı adımı `next_step` olarak verir. Örneğin `P2-B.03` için dal ve görev kaydı `P2-B` kimliğini kullanır. Alt adım ayrı görev açmaz.
4. Önce beklenen sonucu gösteren testi yaz. Kendi yollarındaki en küçük teslimi yap. Bir adım birden çok değişikliğe yayılırsa her değişiklik için yeni kayıt aç, tamamlanan ve bekleyen adım kimliklerini yaz.
5. [Kapanış kurallarını](#kapanış-ve-kanıt) uygula. Bağımlı bir alan engellendiyse hangi örnekle devam edebileceğini ve hangi gerçek testin eksik kaldığını belirt. İkinci göz ve X doğrulaması öncesinde birleştirme veya yayına çıkma varsayma.

### Alanlar ve inceleme

Üç geliştirici birer alan alır. A, B ve C paralel çalışır. **X ayrı bir kişi değildir.** X işini üstlenen geliştirici bu iş için ayrı dal açar.

| Alan | Tek yazıcı olduğu yollar | Tükettiği sözleşme | İkinci göz |
| --- | --- | --- | --- |
| A · Android | `apps/android/`, `tests/android/` | HTTP ve saat mesajları | C |
| B · Backend | `backend/`, `contracts/http/`, `tests/api/`, `infra/api/` | İş kuralları ve örnek olaylar | A |
| C · Saat | `apps/watch/`, `contracts/watch/`, `tests/watch/`, `tools/watch-sim/` | Aktivite ve teslim kuralları | B |
| X · Dönüşümlü | Kök dosyalar, `.github/`, ortak araçlar, `docker/`, `tools/log-gateway/`, `tools/smoke/`, `tests/e2e/`, `docs/adr/` | Üç alanın teslimleri ve ortak ortam | X görevini üstlenmeyen geliştirici |

- Her alan kendi bağımlılık kilitlerini, testlerini ve üretilen istemcilerini kendi dizininde tutar. Android ve saat için ortak kök derleme dosyası açılmaz.
- Tek geliştirici tek görevi sahiplenir. Güncel `develop` üzerinden kısa dal açılır. Başkasının görev dalı taban alınmaz. Ortak bir kural veya aynı paragraf değişecekse X değişikliği önce birleştirilir.
- A için `bb-android`, HTTP için `bb-api`, kazanım ve mutabakat için `bb-ledger`, C için `bb-watch`, kişisel veri ve yetki için `bb-privacy`, faz kapanışı için `bb-verify`, dal, commit, PR ve birleştirme için `bb-github` kullanılır. Ortak sözleşmeyi tüketen alan değişikliği inceler.

### Kapanış ve kanıt

Bir görev kaydının `Durum` alanı `planlandı`, `sürüyor`, `engelli` veya `tamamlandı` değerini alır. **Test sonucu** ayrı tutulur. Her senaryo için `geçti`, `kaldı` veya `denenmedi` ve gerekçesi yazılır.

**Ajanın durum sorgusu** — `docker compose run --rm docs status` JSON döndürür. `phases.P0.tasks` altında her görevin son durumu (`state`), kayıt yolu (`record`), sıralı adımları (`steps`), `[x]` işaretli adımları (`done_steps`) ve ilk açık adımı (`next_step`) yer alır. Tamamlanan alt adımlar için kaydı ve kanıtını oku. `open_tasks` mevcut fazdaki açık görevleri, `x_blockers` önceki fazlardaki açık görevlerle aynı fazın bekleyen A/B/C işlerini listeler.

**Faz kapatma** — Alan sahibi kanıtı inceletip yeni kaydı ve özetleri günceller. X sorumlusu provayı tekrarlar ve sonucunu kendi kaydına işler. `docker compose run --rm docs gate P0` komutunda `P0` yerine incelenen fazı yaz. JSON'da `complete=true` ve çıkış kodu `0` ancak bu fazın ve önceki fazların tüm görevleri `tamamlandı` ise gelir. Açık işte `complete=false` ve çıkış kodu `1` beklenir. Geçersiz girdide hata mesajını çöz. Bu kontrol beyan edilen durumları okur, testleri veya insan incelemesini kendi başına doğrulayamaz.

**Bitti işareti** — Görev satırındaki işaret son kayıttan üretilir. Son kayıt `tamamlandı` ise `[x]`, değilse `[ ]` olur. Elle değiştirme, `docs sync` günceller. Adım satırını, bitiş ölçütünü karşılayan kanıtın kaydıyla aynı PR'da `[ ]` → `[x]` yap. Kaydı olmayan görevin adımı işaretlenemez. `docs check` yalnız `[ ]` ve `[x]` değerlerini kabul eder. GitHub tablo hücresindeki işareti tıklanabilir kutu olarak değil metin olarak gösterir.

| Karar | Uygulanacak kural |
| --- | --- |
| Adımı bitir | Hedef dosya ve test mevcut. Beklenen sonuç ilgili ortamda gözlendi. Başarısız örnekte yasaklanan yan etki de kontrol edildi. |
| A, B veya C görevini kapat | Alana ait tüm zorunlu adımlar geçti. Kurulum ve test komutları kaydedildi. Değişen sözleşme tüketicide sınandı. Görev kaydı, belgeler ve inceleme tamam. |
| X görevini ve fazı kapat | Önceki faz kapalı. Aynı fazdaki A, B ve C'nin güncel kayıtları tamamlandı. X, bu üç teslimi içeren aynı sürümde faz provasını ve önceki fazların etkilenen testlerini yeniden çalıştırdı. Tüm zorunlu sonuçlar geçti. |
| Açık bırak | Zorunlu kontrolde hata, eksik kanıt veya çalıştırılamayan test varsa sorumlu alanı, engeli, sonraki adımı ve tekrarlanacak testi yaz. X görevi `engelli` veya `sürüyor` kalır. |
| Yeniden doğrula | Sonraki değişiklik eski bir kanıtı geçersiz kılarsa etkilenen adımı `[ ]` yap ve göreve yeni kayıt ekle. Regresyon testi, alan ve ilgili X provası geçene kadar yeni adayı ilerletme. Eski kaydı koru. |

**Donanım istisnası** — Hedef saat, imza veya izin hazır değilse aynı v1 sözleşmesiyle çalışan açıkça etiketli simülatör demo yolunu açar. Fiziksel testin sonucu ayrı satırda `denenmedi` ve gerekçesiyle kalır. Simülatör sonucu donanım desteği sağlamaz. P1'den itibaren gerçek API, PostgreSQL ve çalışan telefon akışının yerini sahte yanıt alamaz.

**Kanıt biçimi** — Alan testlerini ilgili test klasöründe tut. X, fazın sonuçlarını `tests/e2e/<faz>/` altında veya aynı sürüme bağlı CI raporunda toplar. Uzun raporu `docs/changes/<görev>/<sıra>.md` içine kopyalama. `Kanıt` satırına kısa komut, sonuç ve rapor yolunu yaz.

~~~text
Görev ve adım | FR / AC | incelenen commit | ortam ve sürümler
Komut veya eylem | beklenen gözlem | gerçek gözlem | geçti / kaldı / denenmedi
Kanıt yolu | engel ve sorumlu | tekrar testi | geri alma yöntemi
~~~

Kimlik bilgisi, sağlık ölçümü, ham HTTP içeriği veya kişisel veri ekleme. Kanıtta sentetik test kümesinin adını kullan. Operasyon logları incelemeyi kolaylaştırır. Bakiye, yetki ve ödeme doğrulamasının kaynağı API yanıtları ile kalıcı iş kayıtlarıdır.

## 2. Paralel çalışmayı başlatan sözleşmeler

### Docker hazırlığı

**P0-X hazırlığı** ürün teslimlerinden önce bağımsız sınanır. `docs/changes/P0-X/004.md` bu altyapı adımlarını izler. P0-X'in tamamlanması için aşağıdaki P0-A, P0-B, P0-C ve entegrasyon adımları ayrıca gerekir.

| Adım | Bitti | Hedef ve işlem | Bitiş ölçütü |
| --- | --- | --- | --- |
| P0-X.01 | [x] | Depo kökünde `docker compose config --quiet` ve `docker compose up -d --wait` | Yapılandırma geçerli. `db`, `logs`, `log-gateway` ve `log-ui` hazır. Ürün projesi veya yerel SDK gerekmiyor. |
| P0-X.02 | [x] | `docker compose run --rm smoke` | PostgreSQL sürümü ve sınırlı `bb_app` rolü doğrulanır. `service=infra`, `event=smoke` olayı `trace_id` ile bir kez bulunur. Fazladan alan ve sorgu ekranından yazma denemesi reddedilir. |
| P0-X.03 | [x] | Yalnız izole deneme ortamında `docker compose down` ardından aynı proje adıyla tekrar `docker compose up -d --wait` | Önceki sentetik kayıtlar korunur. Hazırlık testi tekrar geçer. Kalıcı birimler silinmez. |
| P0-X.04 | [x] | `docker compose run --rm docs test` ve sahneleme sonrası `docker compose run --rm docs check --base develop` | Belge ve log geçidi testleri ile değişiklik denetimi sıfır çıkış koduyla biter. Üç belgedeki özetler yeni kaydı gösterir. |

**Geçiş** — Hazırlık testleri geçerse aynı Docker ortamı üzerinde P0-A, B ve C birlikte yürüyebilir. Hata varsa başarısız servisi ve eksik kanıtı kaydet, en son çalışan Compose tanımına dön. Uygulama şeması, API, Android ve saat testleri ayrı teslimlerdir.

**Merkezi log sınırı** — Uygulama servisi konteyner ağındaki `http://log-gateway:8080/events` adresine `POST` ile yalnız aşağıdaki alanları gönderir. Telefon ve saat doğrudan log servisine bağlanmaz. Varsayılan [VictoriaLogs sorgu ekranı](http://127.0.0.1:9428/select/vmui/) yalnız yerel makinede okunur. `BB_LOG_PORT` ayarlıysa o bağlantı noktasını kullan. Yalnız beklenen olayın varlığını ve yasak alanların yokluğunu kanıtla.

| Alan | Kabul edilen değer |
| --- | --- |
| `service` | `api`, `android`, `watch`, `simulator`, `infra` |
| `level` | `info`, `warn`, `error` |
| `event` | `startup`, `sync`, `ack`, `donation`, `authorization`, `payment`, `smoke` |
| `outcome` | `ok`, `retry`, `rejected`, `failed` |
| `trace_id` | Rastgele 32 karakter, yalnız `0–9` ve `a–f`. Tümü sıfır olamaz. Kullanıcı, oturum veya cihaz kimliğinden türetilmez. |

### Ortak senaryo

İlk fazda aşağıdaki sözleşmeleri sahipleri üretir. Yollar, planlanan dosyaları da içerir. Dosyanın veya çalıştırılabilir bir servisin varlığını görev kaydından ve depodan doğrula.

| Sözleşme | Yayınlayan | İlk teslim | Bağımlı kişi nasıl ilerler? |
| --- | --- | --- | --- |
| HTTP v1 | B | `contracts/http/openapi.yaml`, başarılı ve hatalı istek örnekleri | A kendi dizinindeki sahte sunucuyu aynı örneklerle çalıştırır |
| Saat v1 | C | `contracts/watch/activity-v1.schema.json`, kayıt ve alındı örnekleri | A bağımsız sahte saat kaynağıyla test eder |
| Jüri senaryosu | P0-X | `tests/e2e/` altında beklenen sonuçlar ve veri sıfırlama yöntemi | B sunucu verisini, A görünümü, C mesajları ayrı üretir |
| Merkezi log | X | `log-gateway` tarafından kabul edilen olaylar ve alanlar | B yalnız izinli olayları gönderir. A ve C ham cihaz veya etkinlik verisini log servisine taşımaz. |

Katılımcı `event-a` etkinliğine koşudan önce katılmıştır. Etkinliğin STK'sı `ngo-a`, kişi başı hedefi 5.000 m, başlangıçtaki serbest bakiye 20 puandır. Koşu boyunca etkinlik aktiftir. Alan adlarını B ve C kendi şemalarında tanımlar.

| Bilgi | Sabit test değeri |
| --- | --- |
| Kaynak, spor, oturum, revizyon | `demo`, `running`, `session-037`, `1` |
| Başlangıç ve bitiş | `2026-12-01T09:00:00Z` ve `2026-12-01T09:20:00Z` |
| Mesafe ve aktif süre | 3.000 metre, duraklamasız 1.200 saniye |

C aynı özeti iki kez yollar. A ilk kalıcı yazımdan sonra alındı yanıtı (ACK) döner. İlk ACK kaybolursa aynı oturum ve revizyonu tekrar onaylar. P0'da telefonda tek bekleyen kayıt kalır. P1'de gerçek API tek aktivite için `ngo-a`'ya ayrılmış 30 puan hesaplar. Serbest bakiye 20 puan kalır. Üretimde istemcinin beyanı yetki kanıtı olamaz.

Bir sözleşme değişikliğini önce sahibi küçük bir PR ile yayımlar. Tüketici incelemesi ve geriye uyumluluk testi gerekir. Önce isteğe bağlı alan eklenir, okuyucular geçirilir, eski alan sonraki sürümde kaldırılır. Kırıcı değişiklik yeni sürüm alır.

## 3. Fazlar ve teslim koşulları

Her fazın ilk üç görevi paraleldir. **Hedef ve işlem** sütunundaki yollar depo köküne göredir. Alan sahibi testleri kendi test yollarında tutar. Komutlar, henüz oluşturulmamış projelerde ileride sağlanacak kapsayıcılarda çalıştırılacak adımlardır. Hazır olmayan bir komutu başarılı sayma.

### P0 · Entegrasyon riskini kaldır

**Amaç** — Bağımsız üç kurulum aynı örneği kayıpsız ve tekrarlanabilir biçimde işleyebilsin. Bu faz bakiye üretmez.

| Görev | Bitti | Önkoşul | Kapsam | Teslim |
| --- | --- | --- | --- | --- |
| P0-A | [ ] | Docker hazırlığı | FR-01, FR-10 · AC-07, AC-15 | Android kabuğu, sahte saat ve API, kalıcı kuyruk |
| P0-B | [x] | Docker hazırlığı | FR-07, FR-08 · AC-14, AC-16 | API iskeleti, ilk göç, demo rolleri, HTTP v1, güvenli log gönderimi |
| P0-C | [x] | Docker hazırlığı | FR-01 · AC-15 | Model ve izin matrisi, saat v1, simülatör |
| P0-X | [ ] | Hazırlık bağımsız. Kapanış için P0-A, P0-B, P0-C | FR-01, FR-08 · AC-07, AC-14–16 için temel kontroller | B, temiz kurulum ve ortak örnek doğrulaması |

#### P0 doğrulama adımları

İlk kurulumda alan sahipleri kapsayıcı içindeki çalışma dizinlerini, sürüm kilitlerini ve Docker ile çağrılacak komutları kendi dizinlerinde belirtir. Ortak Compose tanımı gerekiyorsa X birleştirir. Aşağıdaki Gradle, .NET ve Python komutları **ilgili geliştirme kapsayıcısının içindir**. Ana makineye SDK, veritabanı, log aracı veya dil çalışma zamanı kurulmaz.

| Adım | Bitti | Hedef ve işlem | Bitiş ölçütü |
| --- | --- | --- | --- |
| P0-A.01 | [x] | `apps/android/` altında Wrapper, sürüm kataloğu, kilitler ve uygulama modülü. `./gradlew --version`, `./gradlew buildEnvironment :app:buildEnvironment` ve `./gradlew :app:dependencies --configuration debugRuntimeClasspath` | JVM, Gradle, eklentiler ve AndroidX tabloya uyar. Projenin Kotlin sürümü eklenti raporundan okunur. |
| P0-A.02 | [x] | `apps/android/` içinde Room kuyruğu, sahte saat ve HTTP kaynakları. `tests/android/` içinde kalıcı yazımdan önce çökme, yeniden başlatma ve kayıp ACK | Yazım bitmeden ACK yok. Aynı hesap, oturum ve revizyon için tek bekleyen satır kalır. Yeni revizyon eski ACK ile kaybolmaz. |
| P0-A.03 | [ ] | `./gradlew :app:checkDebugAarMetadata :app:assembleDebug :app:lintDebug :app:testDebugUnitTest`. En düşük ve hedef API'de sunucu bağlantısını kesip tekrarla. | Derleme, Lint ve birim testleri geçer. Bekleyen kayıt uygulama kapanıp açılınca korunur. Derleme ile cihaz sonuçları ayrı raporlanır. |
| P0-B.01 | [x] | `backend/` çözümü, `tests/api/` projeleri ve `infra/api/` başlangıç ayarları. `dotnet --version`, `dotnet --list-runtimes`, `dotnet tool restore`, `dotnet ef --version` | Sürümler matrise uyar. Uygulama Docker ağı üzerinden `db` servisine ulaşır. Erişim bilgisi depoya ve loga yazılmaz. |
| P0-B.02 | [x] | İlk kilitler üretildikten sonra `dotnet restore --locked-mode`, `dotnet package list --include-transitive --no-restore` ve `dotnet build --no-restore`. `SHOW server_version` ile test sunucusunu doğrula. | İlk göç boş veritabanına ayrı yetkiyle uygulanır. `bb_app` rolüne şema oluşturma izni verilmez. İkinci çalıştırma aynı örnekleri çoğaltmaz. Şema hatası varsa API hazır görünmez. |
| P0-B.03 | [x] | `contracts/http/` örnekleri, katılımcı, düzenleyici, tek şirket ve iki STK. `dotnet test --no-build` | Başarı ve hata gövdeleri şemaya uyar. Eksik oturum ile başka kurumun kaydına erişim ayrılır. Yetkisiz istek veri değiştirmez. |
| P0-B.04 | [x] | `backend/` içinde izinli olayları ağ geçidine ilet. `tests/api/` içinde log servisi kapalıyken yetki hatası ve başarılı isteği tekrarla. | İzinli bir olay aramayla bulunur. Log kesintisi API sonucunu değiştirmez. Ham istek, yanıt, kimlik ve sağlık alanları taşınmaz. |
| P0-C.01 | [x] | `apps/watch/` içinde model, OS, SDK, imza uygunluğu, izinler, sensör ve çift yönlü mesaj tablosu | Her satırda üretici kaynağı veya gözlem ve `doğrulandı`, `desteklenmiyor` ya da `bilinmiyor` sonucu var. Koşullu profil kararı gösterilir. |
| P0-C.02 | [x] | `contracts/watch/` altında kayıt ve ACK örnekleri. `tools/watch-sim/` içinde `python --version`, `python -m pip show jsonschema`, `Draft202012Validator.check_schema` ve `validate` | Şemalar ve örnekler geçer. Eksik revizyon, yanlış birim ve ters zaman aralığı reddedilir. |
| P0-C.03 | [x] | `tools/watch-sim/` ve `tests/watch/` içinde aynı özeti gönder, ilk ACK'yi düşür, yeniden başlat. | Kayıt aynı oturum ve revizyonla gider. Doğru ACK yeniden gönderimi durdurur. Sahte ölçüm gerçek sağlık deposuna yazılmaz. |
| P0-X.05 | [x] | `tests/e2e/P0/` içinde [ortak senaryoyu](#ortak-senaryo) ve yalnız test verisini yeniden kurma yöntemini kaydet. | İki şema aynı süre, mesafe, UTC aralığı ve kaynağı ifade eder. Simülatör iki kez gönderir, telefon bir kez saklar. |
| P0-X.06 | [x] | Boş deneme ortamında kurulum, şema, erişim ve log testlerini birleştir. | Temiz kurulum tekrarlanır. API'den gelen güvenli olay ile altyapı deneme olayı ayrı kanıtlanır. |

**Bekleyen indirme · P0-A.03** — 20 Aralık 2026'da internet yavaş olduğu için emülatör indirmeleri ürün sahibinin kararıyla ertelendi. Bağlantı düzelince buradan devam edilir. Derleme, Lint ve birim testleri geçti. Cihaz provası `denenmedi`.

1. Bağlantı düzelince emülatör (334 MB), Android 7 / API 24 (400 MB) ve Android 17 / API 37 (866 MB) paketlerini indir. Toplam yaklaşık 1,6 GB.
2. Prova taslağı `bb-p0-a` çalışma dizininde `tests/android/device/` altındadır. Çalıştırılmadığı için commit'lenmedi. Dizini silme.
3. Docker Desktop yeniden başladıysa makine sahibinin onayıyla KVM modülünü yeniden yükle. Komut taslağın `README.md` dosyasında.
4. API 24 ve API 37 provasını sırayla çalıştır. İkisi de geçerse P0-A.03'ü ve P0-A'yı kapat, ardından P0-X faz provasını tekrarla.

**Kapanış** — Yeniden başlatma sonrasında tek bekleyen kayıt, gerçek PostgreSQL üzerinde kurum ayrımı ve uygulamadan sorgulanabilen güvenli olay birlikte gösterilirse P1 açılır. Birim farkı, kayıp kayıt veya veri sızıntısı varsa ilgili sözleşmeye dön, bozuk örneği regresyon testine ekle ve P0-X'i yeniden çalıştır.

### P1 · Uçtan uca ilk bağış

**Amaç** — Hazır bir etkinlikte üç rolün aynı para ve puan hareketini gördüğünü kanıtlamak. Bu fazın örneği kurgusaldır. Hesap ve teyit gerçek API üzerinden yapılır.

| Görev | Bitti | Önkoşul | Kapsam | Teslim |
| --- | --- | --- | --- | --- |
| P1-A | [ ] | P0-X | FR-01, FR-06, FR-07, FR-10 · AC-10, AC-13, AC-15 | Katılım, özet, cüzdan, bağış ve kurum ekranları |
| P1-B | [ ] | P0-X | FR-04, FR-06, FR-07 · AC-07, AC-10, AC-12–14 | Tek kazanım, puan defteri, bağış, dönem, teyit ve gönderi |
| P1-C | [ ] | P0-X | FR-01 · AC-07, AC-15 | Koşu oturumu, kalıcı özet, ACK ile teslim |
| P1-X | [ ] | P1-A, P1-B, P1-C | FR-01, FR-06, FR-07, FR-10 · AC-07, AC-10, AC-12–15 | A, jüri akışının ilk bütünleşik provası |

| Adım | Bitti | Hedef ve işlem | Bitiş ölçütü |
| --- | --- | --- | --- |
| P1-A.01 | [ ] | `apps/android/` içinde hazır etkinliğe katıl, özeti çevrimdışı al ve gerçek API ile eşitle. | Katılım tek başına puan getirmez. Bekleyen durum görünür. Sunucu onayından sonra 30 ayrılmış ve 20 serbest puan ayrı gösterilir. |
| P1-A.02 | [ ] | Cüzdan ve bağış onayında STK, miktar ve kaynak göster. Bağlantıyı kes, sonra çift dokun. | Çevrimdışıyken başarı gösterilmez. Yeniden deneme tek bağış üretir. Serbest 20 puan kullanıcı seçmeden harcanmaz. |
| P1-A.03 | [ ] | Şirket bildirimi, STK teyidi ve katılımcının sonucunu aynı dönem için aç. | Teyit öncesi gönderi görünmez. Katkı sahibi kendi 30 puanını ve toplam 100 TL'yi ayırt eder. |
| P1-B.01 | [ ] | `backend/` aktivite kabulü ve tekil defter kaydı. `contracts/http/` içinde başarılı tekrar ile aynı anahtar ve farklı içerik örneklerini yayımla. | Tekrar ilk sonucu döndürür. Farklı içerik 409 verir. Tek koşu bir kez 30 puan yazar. |
| P1-B.02 | [ ] | Tahsis, bakiye, dönem, komut sonucu ve ilgili outbox kaydını tek işlemde yaz. `tests/api/` içinde kesinleşme öncesi hatayı ve yanıt kaybını sına. | Hata kısmi bakiye bırakmaz. Yanıt kaybından sonra tekrar tek bağışı bulur. Başka STK'ya bağlı tutar kullanılamaz. |
| P1-B.03 | [ ] | Dönemi kapat, şirket referansını al, yalnız ilgili STK'ya teyit ve yayın izni ver. | 970 + 30 puan 10.000 kuruş eder. Eksik tahsilatta yayın engellenir. Tekrar yayın ikinci bildirim oluşturmaz. |
| P1-C.01 | [ ] | `apps/watch/` veya `tools/watch-sim/` içinde başlat, duraklat, sürdür ve bitir. | Duraklama aktif süreden ayrılır. Aynı oturumun özeti bağlantı kesildiğinde kalır. |
| P1-C.02 | [ ] | Telefon bağlantısı geri gelince özeti tekrar gönder. | Aynı revizyon ikinci kazanım üretmez. Alındı teyidinden sonra yeniden gönderim biter. |
| P1-X.01 | [ ] | `tests/e2e/P1/` içinde [jüri provasını](prd.md#6-jüri-provası) temiz demo verisiyle katılımcı, şirket ve STK olarak çalıştır. | Tek aktivite, tek tahsis, tek dönem ödemesi ve tek sonuç vardır. Katkısı olmayan hesap sonucu göremez. |
| P1-X.02 | [ ] | Aynı bağış sürerken yanıtı kes ve log yolunu erişilemez yap. Sonra hizmetleri geri getir. | Kullanıcı sonucu kalıcı kayıttan öğrenir. Bakiye ve bildirim sayısı değişmez. Yeni izinli olay sorgulanabilir. |

**Kapanış** — Aynı girdilerle temiz provada tutarlar ve kayıt sayıları eşleşirse P2 açılır. Sahte API, çift kazanım, teyitsiz yayın veya yanlış tutar geçişi durdurur. Son çalışan istemci ve API eşleşmesine dön. Kalıcı hareketleri silme, gerekiyorsa ters kayıtla düzeltip mutabakatı yeniden göster.

### P2 · Gerçek ürün kuralları

**Amaç** — Günlük hedef, kişisel etkinlik ve topluluk etkinliğinde aynı hareketin farklı kurallarla nasıl işleneceğini doğrulamak.

| Görev | Bitti | Önkoşul | Kapsam | Teslim |
| --- | --- | --- | --- | --- |
| P2-A | [ ] | P1-X | FR-01–06, FR-10 · AC-01–06, AC-09, AC-11 | Oluşturma, katılım, ayrılma, Bugün, elle kayıt ve geçmiş |
| P2-B | [ ] | P1-X | FR-01–06 · AC-01–11 | Zaman, mesafe, puan, birleştirme ve STK kısıtları |
| P2-C | [ ] | P1-X | FR-01, FR-04 · AC-03, AC-06–08, AC-15 | Üç spor, gecikmiş özetler, kaynak ve iki ayrı koşu |
| P2-X | [ ] | P2-A, P2-B, P2-C | FR-01–06, FR-10 · AC-01–10, AC-11'in giriş kuralları, AC-15 | C, kaynak eşleştirme ve etkinlik sınırları provası |

| Adım | Bitti | Hedef ve işlem | Bitiş ölçütü |
| --- | --- | --- | --- |
| P2-A.01 | [ ] | `apps/android/` içinde kişisel ve topluluk etkinliğini yerinde veya uzaktan oluştur. Katıl, ayrıl ve düzenleyiciyle iptal et. | Yerinde etkinlikte buluşma noktası istenir. İlk katılımdan sonra STK, hedef ve spor kilitlenir. |
| P2-A.02 | [ ] | Bugün ekranında planlı, aktif, tamamlanmış ve yarım kalmış etkinlikleri göster. | Yarınki kayıt bugünü etkilemez. Aktifken de günlük 10.000 ve pazartesi–pazar 70.000 adım hedefleri ile seri çalışır. Birikimli etkinlikte tek oturum bitince kalan hedef görünür. |
| P2-A.03 | [ ] | Her iki etkinlik türünde elle kayıt ve cihaz özeti ile çalış. Günlük ekranı cihaz bağlı ve bağlantısız aç. | Günlük hedefe elle giriş yoktur. Etkinlikte kaynak, bekleyen ve incelemedeki kayıtlar ayrılır. Cihaz yokken günlük kazanım gösterilmez. |
| P2-A.04 | [ ] | Telefon üzerinden yürüyüş, koşu ve bisiklet oturumu başlat, duraklat, sürdür, bitir. | Kaynak ve özet görünür. Telefon ve saat aynı koşuyu bildirdiğinde geçmiş ve bakiye tek aktiviteyi yansıtır. |
| P2-B.01 | [ ] | `backend/` ve `contracts/http/` içinde etkinlik türü, kişi hedefi, tek aktif etkinlik, ilk katılım ve zaman aralığını denetle. | İki kişi 5'er km koşunca her birinde 5 km görünür. Katılımdan önceki veya yanlış spordaki hareket etkinlik kazancı oluşturmaz. Aktif etkinlikte serbest puan çıkmaz. |
| P2-B.02 | [ ] | Hareket zamanını yerel günle eşleştir. Geç teslim, gün sınırı, kısmi hedef, iptal, ayrılma ve hedef dolumunu sına. | Süreyi teslim anı belirlemez. Etkinlik adım hedeflerini veya seriyi durdurmaz. Aynı hareket iki kez puan üretmez. |
| P2-B.03 | [ ] | Tam sayı metre, binde puan ve kuruşla hesapla. Yürüyüş, koşu, bisiklet, adım ve günlük üst sınırı ayrı test et. | Farklı günlerde 5 km için 50, 50, 25 puan çıkar. Cihazdan 5.000 adım 50 puandır. Aynı sürede mesafe ile tekrar ödül verilmez. Günlük elle giriş reddedilir. |
| P2-B.04 | [ ] | Aynı mesajın tekrarını, elle kayıt ile saat eşleşmesini ve iki farklı koşuyu ayrı testlere bağla. | Aynı koşunun ikinci kazanımı yoktur. Belirsiz ikinci kazanım incelemede kalır. İki gerçek koşu korunur. |
| P2-B.05 | [ ] | Kişi hedefini ve STK kısıtını bağışta da denetle. Kesirli kazanımları biriktir, yalnız tam puanı tahsis et. | 12 km günlük koşu 100, 100 km hedefli etkinlikte 120 puandır. Hedef aşılırsa yalnız kalan mesafe kazanım sağlar. Ayrılmış puan başka STK'ya geçmez. |
| P2-C.01 | [ ] | `contracts/watch/` ve `tests/watch/` altında üç spor ve desteklenmeyen sensör örnekleri hazırla. | Kaynak ve spor doğru aktarılır. Eksik sensör için sahte fiziksel ölçüm oluşturulmaz. |
| P2-C.02 | [ ] | Ekran kapanması, geç teslim, art arda iki koşu ve aynı oturumun yeniden iletimini çalıştır. | İki koşunun kimliği ayrıdır. Tekrar eski oturumun kimliğini korur. Hareket zamanı ve aktif süre sabit kalır. |
| P2-X.01 | [ ] | `tests/e2e/P2/` içinde önce elle 3 km koşu, sonra aynı saat özeti ve iki bağımsız koşuyu her iki etkinlik türünde dene. | İlk koşu toplam 30 puanda kalır. Ayrı koşular kaybolmaz. Günlük hedefe elle ekleme hem arayüzde hem gerçek API'de engellenir. |
| P2-X.02 | [ ] | 100 km hedefli A etkinliğinden 80 km'de ayrıl, farklı STK'lı B etkinliğine katıl. | 800 puan A'nın STK'sına bağlıdır. B bu tutarı alamaz. Etkinlik değişimi günlük ve haftalık adım toplamlarını veya seriyi etkilemez. |

**Kapanış** — P1 provası ve P2 örneklerinde kullanıcı, kaynak, zaman ve STK ayrımı korunursa P3 açılır. AC-11'in araştırma izni boyutu P3'te ayrıca sınanır. Kural hatasında son doğrulanmış hesaplama sürümüne dön, etkilenen kayıtları mutabakata al, geçmiş kazanımları geriye dönük yeniden yazma.

### P3 · Kurumlar, mahremiyet ve güvenilirlik

**Amaç** — Verinin yalnız yetkili kişiye ulaştığını ve aynı bakiye ya da dönemi hedefleyen eşzamanlı komutların tutarsızlık yaratmadığını kanıtlamak.

| Görev | Bitti | Önkoşul | Kapsam | Teslim |
| --- | --- | --- | --- | --- |
| P3-A | [ ] | P2-X | FR-07–11 · AC-11–16 | Tercihler, hesap geçişi, rapor, ödeme incelemesi, reklam ve bildirim kutusu |
| P3-B | [ ] | P2-X | FR-06–09, FR-11 · AC-10–14, AC-16 | Kurum izolasyonu, yarış testleri, mutabakat, izinli örnek hesaplama |
| P3-C | [ ] | P2-X | FR-01, FR-08 · AC-07, AC-15, AC-16 | İzin reddi, hesap değişimi, tekrar ve veri minimizasyonu |
| P3-X | [ ] | P3-A, P3-B, P3-C | FR-06–11 · AC-10–16 | B, yetki, ödeme, veri ve log denetimi |

| Adım | Bitti | Hedef ve işlem | Bitiş ölçütü |
| --- | --- | --- | --- |
| P3-A.01 | [ ] | `apps/android/` içinde takip ve araştırma tercihlerini ayır. Bekleyen kayıt varken hesap değiştir. | Araştırma reddi puanı etkilemez. Eski hesabın kuyruğu, bakiyesi ve bildirimi yeni hesaba görünmez veya gönderilmez. |
| P3-A.02 | [ ] | Ödeme inceleme ekranı, sonuç ve bildirim kutusunu büyük yazı ve ekran okuyucuyla sına. | 90/100 TL uyuşmazlığı anlaşılır. Katkısız kullanıcı doğrudan bağlantıyla sonucu açamaz. Tek bildirim görünür. |
| P3-A.03 | [ ] | Sentetik raporu ve etiketli tek statik reklamı göster. | Aktivite, ödeme ve bağış onayında reklam yoktur. Ham ölçüm veya kişisel hedefleme dışarı çıkmaz. |
| P3-B.01 | [ ] | `tests/api/` içinde kullanıcı, düzenleyici, şirket ve STK için kendi ve başka nesneye okuma/yazma denemeleri yap. | Liste ve tekil erişim aynı sınırlara uyar. Şirket kendi tahsilatını onaylayamaz. Düzenleyici katılımcı adına puan yazamaz. Redde bağlı yazım yoktur. |
| P3-B.02 | [ ] | İki bağımsız PostgreSQL bağlantısından son bakiyeyi hedefle. Aynı anahtarla tekrar ve farklı anahtarla yarış durumlarını ayır. | Kullanılabilir tutar aşılmaz. Tekrar ilk cevabı verir. Yeniden başlatınca hareket toplamı ile bakiye eşittir. |
| P3-B.03 | [ ] | Dönem kapanışı ile bağışı yarıştır. Bildirim gönderiminde kesinti oluşturup outbox kaydını yeniden işle. | Her bağış tek dönemdedir. Kapanmış döneme yeni tahsis yazılmaz. Katkı sahibi başına tek bildirim vardır. |
| P3-B.04 | [ ] | Şirket 100 TL bildirsin. Yanlış kurum, yanlış dönem, eksik tutar ve düzeltilmiş tahsilatı sırayla dene. | 90 TL teyidi incelemeye gider. Tutar, dönem ve referans doğrulanmadan yayın yoktur. Doğru teyit sonrası tek gönderi oluşur. |
| P3-B.05 | [ ] | Aynı parkurda 40 sentetik katılımcı ile medyan tempo ve tamamlanma oranını bağımsız hesapla. İzinli küme boşken tekrarla. | Pay ve payda raporla tutarlı. Reddedenler ve elle kayıtlar ölçüm hesabı dışında. Boş küme geçersiz oran üretmez. |
| P3-C.01 | [ ] | `tests/watch/` içinde izin reddi, cihaz ayrılması ve hesap değişiminde gecikmiş ACK'yi dene. | İzinsiz ölçüm veya yeni hesaba eski özet aktarımı yoktur. Uygun hesaba yeniden teslim tek kayıt bırakır. |
| P3-C.02 | [ ] | Hata çıktısını, simülatör ile fiziksel profilin destek tablosunu incele. | Ham veri ve cihaz kimliği bulunmaz. Kesinti ve tekrar sonucu ortam başına ayrı belirtilir. |
| P3-X.01 | [ ] | `tests/e2e/P3/` içinde çift harcama, dönem kapanışı, tutar uyuşmazlığı, katkısız erişim ve tekrar yayını birlikte çalıştır. | Kurumlar birbirinin dönemini değiştiremez. Eksik tutar yayımlanmaz. Defter, dönem ve bildirim sayıları mutabık kalır. |
| P3-X.02 | [ ] | Yapay bir yasak alanla giriş doğrulamasını ve güvenli olayla aramayı sına. Rapor, reklam, istemci çıktısı ve merkezi logu denetle. | İzinli olay bulunur. Beklenmeyen alan reddedilir. Deneme işareti logda yoktur. Üretim kaynağını temsil eden sentetik kayıt rapora, reklama ve sponsor hesabına geçmez. |

**Kapanış** — AC-10–16, önceki akışlar ve logda veri ayrımı geçerse P4 açılır. Yetki sızıntısında etkilenen çıkışı durdur. Defter farkında yeni ödeme yayınına geçme. Düzeltmeyi ayrı dalda uygula, olumsuz testleri ve mutabakatı yeniden çalıştır.

### P4 · Sunum ve aday sürüm

**Amaç** — Aynı sürümün temiz ortamda kurulabildiğini, kesintiden dönebildiğini ve doğrulanmış sonuçları üç dakika içinde gösterebildiğini kanıtlamak.

| Görev | Bitti | Önkoşul | Kapsam | Teslim |
| --- | --- | --- | --- | --- |
| P4-A | [ ] | P3-X | FR-01–11 · AC-01–16 için telefon akışları | Temiz kurulan telefon paketi ve rol provası |
| P4-B | [ ] | P3-X | FR-02–09 · AC-01–14, AC-16 | Temiz kurulum, geri yükleme, yük ve mutabakat raporu |
| P4-C | [ ] | P3-X | FR-01, FR-08 · AC-03, AC-06, AC-07, AC-15, AC-16 | Saat profili, kesinti provası ve yedek simülatör |
| P4-X | [ ] | P4-A, P4-B, P4-C | FR-01–11 · AC-01–16 | A, sürüm adayı, süreli prova ve açık sınırlamalar |

| Adım | Bitti | Hedef ve işlem | Bitiş ölçütü |
| --- | --- | --- | --- |
| P4-A.01 | [ ] | `apps/android/` aday paketini temiz telefonda veya uygun test cihazında kur. Boş hesap, bağlantı kaybı, kapanma ve yeniden giriş yap. | Aday pakette ağ ve kuyruk çalışır. Eski hesaba ait bilgi sızmaz. Bekleyen kayıt kaybolmaz. |
| P4-A.02 | [ ] | `tests/android/` altında üç rolün ekrandaki adımlarını aynı demo verisiyle tekrar et. | Kaynak, bağımsız bakiyeler, tahsis, teyit ve toplam tutar karışmadan okunur. |
| P4-B.01 | [ ] | `infra/api/` ve `backend/` ile boş ortamda göç, örnek veri, kontrollü demo sıfırlama ve ikinci kurulum yap. | İlk durum tekrar üretilebilir. Başka ortam etkilenmez. Başarısız göçte süreç güvenli biçimde durur. |
| P4-B.02 | [ ] | İzole test yedeğini ayrı veritabanına geri yükle. Yeniden başlatma öncesi ve sonrası karşılaştır. | Aktivite, bakiye, tahsis, dönem toplamı ve bildirim sayıları aynıdır. Yeni bağış işlenebilir. |
| P4-B.03 | [ ] | `tests/api/` içinde 40 eşzamanlı örnek kullanıcıyla aktivite ve bağış akışını çalıştır. | Başarı ve ret sayıları, süre ve hatalar raporlanır. Açıklanamayan bakiye farkı, çift harcama ve çift bildirim yoktur. |
| P4-C.01 | [ ] | Desteklenen cihaz varsa aday saat paketiyle sürümü, izinleri ve gerçek aktarımı doğrula. | Model ve SDK kanıtı ile çalışan özellikler listelenir. İzin yoksa fiziksel destek açık kalır. |
| P4-C.02 | [ ] | `tools/watch-sim/` üzerinden yedek akışı ağ kesintisi ve yeniden gönderimle çalıştır. | Demo kaynağı görünür. Telefon özeti bir kez saklar. Kopma sonrası yeniden iletim ikinci puan üretmez. |
| P4-X.01 | [ ] | `tests/e2e/P4/` altında aşağıdaki 16 kabul satırını aynı aday sürümün kanıtlarına bağla. | Her satırın komutu veya gözlemi, ortamı, beklenen ve gerçek sonucu, rapor yolu vardır. Fiziksel cihaz ve demo sonuçları ayrıdır. |
| P4-X.02 | [ ] | Temiz demo verisiyle P1 provasını zaman tutarak baştan sona çalıştır. Sonra simülatör ve kesinti yolunu ayrıca sına. | Ana akış üç dakika içinde tamamlanır. Sonuçta 30 puan katkı, 20 serbest puan ve 100 TL toplam görünür. |
| P4-X.03 | [ ] | Aday commit, kullanılan imajlar, kurulum, yedekten dönüş, açık cihaz kısıtları ve prova süresini sürüm notuna işle. | İkinci geliştirici aynı adımları tekrarlar. Açık engel varsa hangi testin yeniden koşulacağı bellidir. |

**Kapanış** — Tüm zorunlu kabul satırları, geri yükleme ve süreli prova geçerse aday kapanır. Fiziksel saat doğrulanmadıysa yalnız simülatörlü demo kapsamı belirtilir. Hazır olmayan adayda son doğrulanmış sürüme ve ayrı test yedeğine dön. Etiket, yayın ve dağıtım ayrıca yetkilendirilir.

## 4. Kabul izleme tablosu

Aşağıdaki satırlar testlerin hangi adımlarda yürütüleceğini gösterir. [PRD kabul senaryoları](prd.md#5-kabul-senaryoları) bağlayıcıdır. **P4-X** her satırı aday sürüm için tekrar değerlendirir. Bir alt testin geçmesi tüm AC'nin geçtiği anlamına gelmez.

| Kabul | Gereksinim | Asıl doğrulama | Kontrol edilecek gözlem |
| --- | --- | --- | --- |
| AC-01 | FR-03, FR-05 | P2-B.01 | İki kişiye ait ilerleme ayrı kalır. |
| AC-02 | FR-04, FR-05, FR-10 | P2-A.02, P2-B.02 | Günlük hedef, seri ve kalan mesafe doğru zamanda değişir. |
| AC-03 | FR-01 | P2-B.03, P2-C.01 | Spor katsayıları üç ayrı günde doğru uygulanır. |
| AC-04 | FR-02 | P2-A.03, P2-B.03 | Günlük elle giriş iki katmanda reddedilir, cihaz adımı sayılır. |
| AC-05 | FR-03, FR-06 | P2-X.01 | Kişisel etkinlikte elle giriş yalnız seçilen STK'ya puan verir. |
| AC-06 | FR-03, FR-04 | P2-B.04, P2-X.01 | Topluluk etkinliğinde elle kayıt ve saat aynı kazanımı paylaşır. |
| AC-07 | FR-01, FR-04 | P2-A.04, P2-B.04 | Telefon ve saat aynı 5 km'yi tekrarladığında toplam 50 puan kalır. |
| AC-08 | FR-04 | P2-B.05 | Günlük üst sınır ile etkinlik üst sınırı ayrıdır. |
| AC-09 | FR-04, FR-06 | P2-X.02 | Ayrılınca eski STK bakiyesi ve korunmuş seri kaybolmaz. |
| AC-10 | FR-06 | P1-B.02, P3-B.02 | Çift dokunuş ve iki cihaz yarışı bakiyeyi aşamaz. |
| AC-11 | FR-02, FR-08 | P2-A.03, P3-A.01 | Cihaz eksikliği ile araştırma reddinin sonuçları ayrılır. |
| AC-12 | FR-07 | P3-B.04 | Eksik ödeme incelemede kalır. |
| AC-13 | FR-07, FR-10 | P3-A.02, P3-B.03 | Yalnız ilgili katkı sahibine tek sonuç ulaşır. |
| AC-14 | FR-07 | P3-B.01 | Rol, kurum ve dönem sınırları sunucuda uygulanır. |
| AC-15 | FR-01, FR-10 | P0-A.02, P1-C.02, P4-C.02 | Kopma sonrası tek kalıcı kayıt ve ayrı donanım raporu vardır. |
| AC-16 | FR-08, FR-09, FR-11 | P3-A.03, P3-B.05, P3-X.02 | Ölçüm kaynağı, araştırma izni, reklam ve veri sınırları korunur. |

## 5. Engeller ve kapsam kesintisi

- API gecikirse A, B'nin yayımladığı sözleşme örneklerini sahte sunucuda kullanır. Saat gecikirse C aynı şemayla simülatörü çalıştırır. Hangi gerçek doğrulamanın kaldığını kayda geçir.
- Docker motoru veya gerekli imaj hazır değilse ilgili çalıştırmayı `denenmedi` olarak kaydet. Yerel SDK kurarak ortamı değiştirme. Bağımsız sözleşme ve test tasarımına devam et.
- Zaman daralırsa özel davet, kontenjan, ikinci bildirim kanalı, ek filtreler ve görsel süslemeler ertelenir. Doğru STK, tek ödül, yetki, veri ayrımı ve ödeme teyidi korunur.
- Yarış, arkadaş ekleme, takım sıralaması ve rozetler MVP sonrası değerlendirilir. Gerçek ticari kullanım için izin, sözleşme, ödeme kanıtı ve veri işleme koşulları ayrıca doğrulanır.

## 6. Takip

Her değişiklikte yeni bir kayıt açılır. Örneğin `P0-A` için ilk yol `docs/changes/P0-A/001.md` olur. Son sıra numarası güncel durumu verir. Sıra numarası tamamlanmış iş sayısı değildir. Aşağıdaki özetler kayıtlarla üretilir, elle düzenlenmez.

## Güncel görev durumu

Bu bölüm görev kayıtlarından üretilir. Kaydı olmayan işler henüz doğrulanmamıştır.

### A · Android

<!-- sync:A -->
- [P0-A](docs/changes/P0-A/001.md) · **sürüyor** — P0-A.01 ve P0-A.02 tamamlandı. P0-A.03 için derleme, Lint ve birim testleri geçti. Emülatör provası yavaş internet nedeniyle ertelendi, sonraki adım roadmap'teki bekleyen indirme notunda.
- [P1-A](docs/changes/P1-A/002.md) · **sürüyor** — P1-A.01–02 arayüz provası çevrimdışı APK ile yapılabilir. P0-X, gerçek API eşitlemesi, ödeme teyidi ve P1-A.03 açık.
- [P2-A](docs/changes/P2-A/005.md) · **sürüyor** — P2-A.02 Bugün kartları ve yerel gün, hafta, seri hesapları hazır. P2-A.04 etkinlik haritası cihazda görüldü. Gerçek yürüyüş ve kalan etkinlik durumlarının cihaz provası açık.
<!-- /sync:A -->

### B · Backend

<!-- sync:B -->
- [P0-B](docs/changes/P0-B/001.md) · **tamamlandı** — P0-B.01–04 tamamlandı. P0-X için gerçek API ve salt okunur log aramasının komutları infra/api/README.md içinde.
<!-- /sync:B -->

### C · Saat

<!-- sync:C -->
- [P0-C](docs/changes/P0-C/001.md) · **tamamlandı** — P0-C.01–03 simülatör yolu tamamlandı. WATCH 5 referans profili koşullu. İki teslim tek oturuma ait, eşleşen ACK sonrasında bekleyen kayıt kalmadı.
- [P1-C](docs/changes/P1-C/002.md) · **sürüyor** — P1-C.02 hazırlığı. Duraklamasız 09:00–09:20, 3000 m akışı ortak örnekle bayt bayt aynı teslimi üretir. tests/e2e/ geçişi X işidir, dokunulmadı. P0-X kapanınca telefonla prova edilip adımlar işaretlenecek.
<!-- /sync:C -->

### X · Entegrasyon

<!-- sync:X -->
- [P0-X](docs/changes/P0-X/009.md) · **sürüyor** — P0-X.05 ve P0-X.06 tamam. P0-X'in kapanması P0-A.03 emülatör provasını bekliyor. İndirme yavaş internet nedeniyle ertelendi. Ardından faz provası birleşik sürümde tekrarlanır.
- [P1-X](docs/changes/P1-X/001.md) · **sürüyor** — P1-X.01 için tests/e2e/P1/rota.md içinde statik arayüz provası eklendi. P0-X ve bütünleşik P1-X kabulü açık.
- [P2-X](docs/changes/P2-X/003.md) · **sürüyor** — P2-X web provasında hesap ve senaryo denetimleri profil üzerinden erişilir. API entegrasyonu ve faz kabulü açık.
<!-- /sync:X -->
