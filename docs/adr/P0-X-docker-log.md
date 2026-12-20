# P0-X · Docker ortamı ve merkezi olay kaydı

**20 Aralık 2026 · Geliştirme ve sentetik demo.** Sürüm kararları [PRD'de](../../prd.md#p0-teknoloji-matrisi), imaj özetleri [Compose](../../compose.yaml) ve araç Dockerfile'ında, açılış komutları [README'de](../../README.md) tutulur.

## Gerekçe ve kapsam

Geliştiriciler aynı SQL sunucusunu ve kayıt biçimini ana makineye proje aracı kurmadan çalıştırabilmeli. Bağlantı kopması, tekrar ve yetki reddi tek işlem üzerinden izlenebilmeli. Ham cihaz ölçümlerinin, uygulama sırlarının ve ödeme içeriğinin toplanması engellenmeli.

| Seçenek | Karar gerekçesi |
| --- | --- |
| Her konteynerin standart çıktısını toplamak | SQL, hata ayrıntısı veya istemci verisi taşıyabilir. Docker soketine erişim vermiyoruz. Teknik başlatma çıktısı Docker'ın dönen yerel dosyalarında kalır. |
| Loki, Grafana ve ayrı toplayıcı | Dashboard ve çok sayıda veri kaynağı gerektiğinde yeniden değerlendirilecek. Şimdiki gereksinim tek arama ekranı ve sınırlı olay sözleşmesi. |
| VictoriaLogs, izinli alanları doğrulayan geçit ve Nginx | Seçildi. Tek düğümde arama ve arayüz var. Yazma işlemi yalnız iç ağdan, okuma yalnız yerel bağlantı noktasından yapılır. |

## Ağ ve veri akışı

~~~text
smoke ve gelecekte API  → data    → db:5432                      → db-data
                       → events  → log-gateway:8080/events      → logs:9428 → logs-data
127.0.0.1:9428         → log-ui  → /select/ ve /health          → logs:9428
docs                   → ağ kapalı, çalışma dizini bağlı
~~~

- `storage` ağına yalnız `logs`, `log-ui` ve `log-gateway` katılır. Uygulamayı doğrudan `storage` ağına bağlama. Telefon ve saat log teslimi için ayrıca port açmaz. B, API işlem sonucunu kendi doğruladığı alanlarla oluşturur. İstemci tarafından gönderilen serbest metni geçide aktarma.
- [VictoriaLogs JSON satırları](https://docs.victoriametrics.com/victorialogs/data-ingestion/) için akış alanları `service,level`. Her işlemde değişen `trace_id` normal bir sorgu alanıdır. [Arama ekranında](https://docs.victoriametrics.com/victorialogs/quickstart/) zaman aralığını seç, ardından olay ve sonuçla filtrele. Örneğin `event:="sync" outcome:="retry"`. Henüz API yokken `event:="startup"` ve `event:="smoke"` kullanılabilir.
- [Docker bağlantı noktası](https://docs.docker.com/engine/network/port-publishing/) yalnız IPv4 geri döngü adresine bağlanır. Bu izolasyon için Engine 28 veya üstünü kullan. Arayüz kimlik doğrulamasızdır. Aynı bilgisayardaki süreç ve kullanıcılar okuyabilir. Paylaşımlı sunucuda veya üretimde açma.
- [Saklama](https://docs.victoriametrics.com/victorialogs/#retention) yedi gün ve 1 GiB temizleme eşiğidir. Günlük bölümler halinde temizlendiği için dosya sistemi boyutu geçici olarak eşiği aşabilir. Docker teknik çıktısı servis başına 5 MB büyüklükte üç dosyaya döner.

## Olay sözleşmesi

`POST http://log-gateway:8080/events` isteği `Content-Type: application/json` ve tek bir `Content-Length` ile en çok 1.024 bayt UTF-8 JSON taşır. [Beş alan ve izinli değerler](../../roadmap.md#docker-hazırlığı) zorunludur. Örnekteki iz değerini gerçek istekler arasında yeniden kullanma.

~~~json
{
  "service": "api",
  "level": "warn",
  "event": "authorization",
  "outcome": "rejected",
  "trace_id": "16a4cf457c0e4276a8f442c15a0fb9ef"
}
~~~

| Gözlem | Uygulama davranışı |
| --- | --- |
| `204` | Depo HTTP isteğini kabul etti. Okunabilirliğin kanıtı [sorgu sonucudur](https://docs.victoriametrics.com/victorialogs/querying/). |
| `400`, `413`, `415` | Sunulan alan, boyut veya içerik türü geçersizdir. Gövdeyi loglamadan üreticiyi düzelt. |
| `408`, `503` veya bağlantı hatası | Olay kaybolabilir. Uygulama sınırlı bekleme kullanır. Bağış, tahsilat veya ACK sırf log çağrısı yüzünden yeniden işlenmez. |

Geçit tek isteği işler, kuyruk sınırlıdır ve kalıcı yeniden gönderim yoktur. Geçidin eklediği `environment` sabit, `_msg` izinli olay adıdır. Zaman damgası depoya varış anıdır. Hareket zamanı, işlem defteri ve ödeme kanıtı PostgreSQL'de ayrı kalır. [OWASP kayıt ilkelerine](https://cheatsheetseries.owasp.org/cheatsheets/Logging_Cheat_Sheet.html) uygun olarak kişisel veri, oturum kimliği, anahtar, istisna metni, istek yolu veya gövdesi kabul edilmez. Geçit biçimi doğrular. İz değerinin rastgele üretilmesinden güvenilir sunucu sorumludur.

## Veritabanı ve geri dönüş

1. [PostgreSQL 18 imajı](https://hub.docker.com/_/postgres) için veri birimi `/var/lib/postgresql` dizinine bağlanır. İlk boş kurulumda yönetici ve uygulama için bağımsız rastgele parolalar üretilir. Yönetici parolası yalnız `db-data` içinde kalır. `app-secret` yalnız uygulama parolasını taşır. Kontrol ve gelecekteki API bu birimi `/run/app-secret` altına salt okunur bağlar.
2. Veritabanı `binary_brains`, rol `bb_app`, parola dosyası `/run/app-secret/password`. Rolün başlangıçta bağlantı ve şema kullanma izni vardır. P0-B göçü ayrı yetkiyle yürütür ve uygulamaya yalnız gerekli nesne izinlerini verir. Uygulamada yönetici hesabı kullanma. [PostgreSQL log ayarları](https://www.postgresql.org/docs/18/runtime-config-logging.html) sorgu ve parametre çıktısını sınırlar. Yalıtılmış demo ortamında yalnız örnek veri kullan.
3. Servisleri `docker compose down` ile durdur. Aynı proje adıyla `docker compose up -d --wait` ve `docker compose run --rm smoke` çalıştır. Önceki `trace_id` ile saklanan olayı bul. Eşleşmeyen birimlerde kimlik bilgilerini sıfırlama. `db-data` ve `app-secret` için aynı ortamın uyumlu yedeğini ayrı test ortamında geri yükle.
4. Yeni yapılandırma başarısızsa son çalışan imaj özetleri ve yapılandırmayı geri getir. Şema değişmişse eski okuyucuyu önce test yedeğinde doğrula. API çalışırken log kesintisi olursa önce `logs` sağlığını, ardından geçit ve arayüzü denetle. Birim silmek veya tüm Docker ortamını temizlemek kurtarma adımı değildir.

### Kesinti provası

Yalnız yalıtılmış test ortamında `docker compose stop logs` ile depoyu durdur. `docker compose run --rm --no-deps smoke --outage` komutu PostgreSQL bağlantısını ve geçidin iki uçta da gövdesiz `503` verdiğini kontrol eder. `--no-deps` kapalı servisin otomatik başlatılmasını önler. Sonuç ne olursa olsun `docker compose up -d --wait` ile servisleri geri getir. `docker compose run --rm smoke` ile yeni olayın sorgulandığını göster. Bu kontrol P0-B'nin gerçek API kesinti testinden ayrıdır.
