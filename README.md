# Binary Brains · KODROTA

Katılımcı telefonda veya Huawei saatte aktivite kaydeder, kazandığı puanı bir STK'ya bağışlar ve şirket ödemesinin sonucunu takip eder.

## Docker ile başlat

Depo kökünde Linux konteynerleri çalıştıran Docker Engine ve Docker Compose kullan. Windows'ta Docker Desktop'ın Linux motoru yeterli. İlk çalıştırma imajları indirir. PostgreSQL, Python ve log araçları için bilgisayara paket kurma.

~~~sh
docker compose config --quiet
docker compose up -d --wait
docker compose run --rm smoke
~~~

`db`, `logs`, `log-gateway` ve `log-ui` servisleri sağlıklı olmalı. `smoke` PostgreSQL'e kısıtlı uygulama rolüyle bağlanır, izinsiz bir log alanının reddini ve geçerli bir olayın depodan okunabildiğini sınar. Başarıda iki `OK` satırı verir.

**[Merkezi log ekranını aç](http://127.0.0.1:9428/select/vmui/)** ve son 15 dakika içinde `service:="infra" event:="smoke"` sorgusunu çalıştır. Bir işlemdeki olayları görmek için sonuçtaki `trace_id` değerini kopyalayıp `trace_id:="<değer>"` sorgusuna koy. Yalnız sentetik veri kullan.

| İşlem | Depo kökünden komut |
| --- | --- |
| Sağlık ve erişim noktaları | `docker compose ps` |
| Servis başlatma sorunu | `docker compose logs --tail 50 db logs log-gateway log-ui` |
| Fazların ve görevlerin JSON dökümü | `docker compose run --rm docs status` |
| P0 kayıtlarının kapanış denetimi | `docker compose run --rm docs gate P0` |
| Belge tutarlılığı ve testler | `docker compose run --rm docs check` ve `docker compose run --rm docs test` |
| Araç imajını değişiklikten sonra yenile | `docker compose build docs smoke` |
| Verileri koruyarak kapat | `docker compose down` |

`gate P0` ürün görevleri açıkken sıfırdan farklı sonuç verir. Bu beklenen bir durumdur. Hazır olan altyapıdır. Android, API ve saat uygulamaları [P0 teslimleridir](roadmap.md#p0-doğrulama-adımları).

### Sorun giderme

- Motor çalışmıyorsa Docker Desktop'ı başlatıp `docker version` içinde sunucu bilgisini doğrula. İmaj indirme veya sağlık kontrolü başarısızsa `docker compose ps -a` ve ilgili servisin son loglarını incele.
- `9428` kullanımda ise PowerShell'de `$env:BB_LOG_PORT='19428'` ayarla, başlatma komutunu tekrarla ve `http://127.0.0.1:19428/select/vmui/` adresini kullan.
- Docker dışına yalnız yerel sorgu ekranı açılır. `db:5432` ve `log-gateway:8080` Docker içi adreslerdir. Veritabanı ve uygulama parolaları ilk açılışta üretilir. Birimleri silmek veri veya erişim kaybına yol açabilir. [Ağ, kalıcılık ve kurtarma](docs/adr/P0-X-docker-log.md) adımlarını izle.

## İlk okuma

1. [Çalışma sözleşmesi](Agent.md) dalı, dosya sahipliğini ve doğrulama kurallarını açıklar.
2. [Ürün gereksinimleri](prd.md) iş kurallarını ve AC-01–AC-16 senaryolarını tanımlar. İlk kurulum için [P0 teknoloji matrisini](prd.md#p0-teknoloji-matrisi) kullan.
3. [Teslim planı](roadmap.md) görev sahibini, önkoşulları ve her fazda beklenen kanıtı gösterir.
4. [Sürüm kararının gerekçesi](docs/adr/P0-X-teknoloji-surumleri.md) sağlayıcı kaynaklarını, uyumluluk sınırlarını ve geri alma yolunu içerir.
5. [Docker ve merkezi log kararı](docs/adr/P0-X-docker-log.md) servislerin sınırlarını, log sözleşmesini ve kesinti davranışını tanımlar.
