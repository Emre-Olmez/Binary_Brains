<h1 align="center">
  <img src="docs/media/movefor/kapak.svg" width="100%" alt="MoveFor — Her adım bir destek.">
</h1>

<p align="center">
  <strong>Binary Brains</strong> · KODROTA Hackathon
</p>
<p align="center">
  <a href="#web-demosu">Web demosu</a> ·
  <a href="#android">Android</a> ·
  <a href="#docker-ile-başlat">Altyapı</a> ·
  <a href="#belgeler">Belgeler</a>
</p>

**MoveFor**, yürüyüş, koşu ve bisikletle kazandığın puanları seçtiğin bir sivil toplum kuruluşuna bağışlamanı sağlar. Sponsor şirket, bağışlanan puanların karşılığını derneğe öder. Dernek tutarı doğrulayıp sonucu katılımcılarla paylaşır.

## Burdur Gölü için 5 km

Ayşe, Yeşil Adım Derneğinin düzenlediği koşuya katılır. **[İlk 3 km’de 30 puan kazanır](docs/media/movefor/kosu-ozeti.png)** ve bu puanları derneğe bağışlar. Kalan 2 km’yi başka bir gün tamamlayabilir.

| Android · Etkinlik haritası | Android · Puan bağışı |
| :--- | :--- |
| [![Çendik Plajı haritası ve Burdur Gölü etkinliğine katılım ekranı](docs/media/movefor/etkinlik.png)](docs/media/movefor/etkinlik.png) | [![Yeşil Adım Derneğine yapılan bağış ve kalan serbest puanlar](docs/media/movefor/bagis.png)](docs/media/movefor/bagis.png) |
| **Web · Dernek paneli** | **Web · Ödeme onayı** |
| [![Derneğin sponsor taahhütleri, bağış grafiği ve etkinlikleri](docs/media/movefor/panel.png)](docs/media/movefor/panel.png) | [![Derneğin dönem tutarını doğruladığı ekran](docs/media/movefor/dogrulama.png)](docs/media/movefor/dogrulama.png) |

> **Demo kapsamı** · Web ve Android verileri ayrı tutulur. Etkinlikler, saat ölçümleri ve ödemeler örnektir. Gerçek para transferi yapılmaz. Android’de izin verirsen telefonun adım sensörü çalışır.

## Web demosu

Docker’ı aç ve depo kökünde PowerShell veya Bash ile şu komutu çalıştır. Panel örnek verilerle çalışır. Veritabanı kurman gerekmez.

~~~sh
docker run --rm -d --name movefor-web -p 127.0.0.1:8092:80 -v "$PWD/backend/Api/wwwroot:/usr/share/nginx/html:ro" nginx:1.30.9-alpine@sha256:83cc137be6094da4a311e2882a048eb15d463ff06250f4c05dd611d27468bdce
~~~

Aynı tarayıcı profilinde aşağıdaki bağlantıları sırayla aç. Rolleri sağ üstteki hesap menüsünden de değiştirebilirsin.

| Hesap | Denenecek işlem |
| --- | --- |
| [Ayşe · Katılımcı](http://localhost:8092/?as=user-ayse) | Burdur Gölü etkinliğine katıl. Örnek koşuyu bitir ve puanlarını bağışla. |
| [Anadolu Enerji · Sponsor](http://localhost:8092/?as=company-a) | **Dönemler** ekranında Yeşil Adım Derneği için **Ödeme bildir** seçeneğini onayla. |
| [Yeşil Adım · Dernek](http://localhost:8092/?as=ngo-a) | **Dönemler** ekranında tutarı doğrula ve sonucu yayımla. Ayşe’ye dönüp **Sonuçlar** ekranını aç. |

[Diğer web senaryolarını incele](tests/e2e/P1/rota.md). Demoyu kapatmak için `docker stop movefor-web` çalıştır.

## Android

[APK oluşturma ve telefona kurulum](apps/android/README.md#movefor--katılımcı-demosu) adımlarında `demo` sürümünü seç. `debug` sürümü kuyruk testini açar.

- **Bugün** ekranında günlük 10.000 ve pazartesiden pazara 70.000 adım hedeflerini takip et. Etkinliğe katılmak hedefleri durdurmaz.
- **Adım takibini aç** seçeneğiyle telefon sayacını başlat. Sensör yoksa örnek adımlar ayrı gösterilir.
- **Etkinlikler** ekranında Burdur Gölü’nü seç. Hazır harita çevrimdışı açılır. Yaklaşık mesafeyi öğrenmek istersen konum izni verebilirsin.

## Docker ile başlat

PostgreSQL ve merkezi log servislerini denemek için depo kökünde Docker Engine ve Docker Compose kullan. Windows’ta Docker Desktop’ın Linux motoru yeterli. İlk çalıştırma imajları indirir. PostgreSQL, Python ve log araçlarını ayrıca kurman gerekmez.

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

`gate P0` ürün görevleri açıkken sıfırdan farklı sonuç verir. Bu beklenen bir durumdur. Açık maddeleri [P0 doğrulama adımlarında](roadmap.md#p0-doğrulama-adımları) incele.

### Sorun giderme

- Motor çalışmıyorsa Docker Desktop'ı başlatıp `docker version` içinde sunucu bilgisini doğrula. İmaj indirme veya sağlık kontrolü başarısızsa `docker compose ps -a` ve ilgili servisin son loglarını incele.
- `9428` kullanımda ise PowerShell'de `$env:BB_LOG_PORT='19428'` ayarla, başlatma komutunu tekrarla ve `http://127.0.0.1:19428/select/vmui/` adresini kullan.
- Bu altyapı kurulumunda Docker dışına yalnız yerel sorgu ekranı açılır. `db:5432` ve `log-gateway:8080` Docker içi adreslerdir. Veritabanı ve uygulama parolaları ilk açılışta üretilir. Birimleri silmek veri veya erişim kaybına yol açabilir. [Ağ, kalıcılık ve kurtarma](docs/adr/P0-X-docker-log.md) adımlarını izle.

## Belgeler

| Rehber | İçerik |
| --- | --- |
| [Ürün gereksinimleri](prd.md) · [Teknoloji matrisi](prd.md#p0-teknoloji-matrisi) | İş kuralları, kabul senaryoları ve sabitlenen sürümler |
| [Teslim planı](roadmap.md) · [Çalışma sözleşmesi](Agent.md) | Görev sahipleri, dal düzeni ve doğrulama adımları |
| [API](infra/api/README.md) · [Saat simülatörü](tools/watch-sim/README.md) · [Huawei Watch](apps/watch/README.md) | Bileşenlerin kurulumu, ayrı testleri ve cihaz desteği |
| [Sürüm kararları](docs/adr/P0-X-teknoloji-surumleri.md) · [Docker ve merkezi log](docs/adr/P0-X-docker-log.md) | Sürüm gerekçeleri, ağ sınırları, veri saklama ve kurtarma |
