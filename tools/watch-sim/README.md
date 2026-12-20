# Simülatör · sözleşme doğrulaması

Depo kökünde yalnız Docker kullan. Çalışma dizini `/workspace`. İmajın yapım bağlamı `Dockerfile.dockerignore` ile saat şemaları, kodu ve testleriyle sınırlıdır.

~~~sh
docker build -f tools/watch-sim/Dockerfile -t bb-watch:p0 .
docker run --rm --network none --entrypoint python bb-watch:p0 --version
docker run --rm --network none --entrypoint python bb-watch:p0 -m pip show jsonschema
docker run --rm --network none bb-watch:p0 test
~~~

[Şemalar](../../contracts/watch/README.md) ve örnekler `Draft202012Validator.check_schema` ve `validate` ile sınanır. `requirements.lock` doğrudan ve dolaylı paketleri içerir. Güncellemede imajı yeniden derle, `pip check` sonucunu ve tüm sürümleri kontrol et. [Cihaz kanıtları](../../apps/watch/README.md) ayrı tutulur.

## Kalıcı teslim provası

Yeni bir test adı kullan. Aşağıdaki her `docker run` aynı `/state` birimini açan ayrı bir süreçtir. Birim, imajdaki UID 10001 tarafından yazılabilmelidir. Windows PowerShell'de depo kökünden çalıştır.

~~~powershell
$case = 'bb-watch-' + [guid]::NewGuid().ToString('N')
$run = @('run', '--rm', '--network', 'none', '-i', '-v', "${case}:/state", 'bb-watch:p0')
docker @run enqueue
docker @run send
# İlk teslimin ACK yanıtını düşür. İlk süreç zaten kapandı.
docker @run send
Get-Content -Raw contracts/watch/examples/ack-v1.json | docker @run ack -
docker @run send
docker @run status
~~~

İlk iki `send` aynı `session-037` ve `revision=1` özetini üretir. ACK sonrası `send` boş döner. Beklenen son durum `{"pending":0,"delivered":1,"attempts":2}`. Bu sonuç telefonun kayıt sayısını kanıtlamaz. A ve X aynı teslimleri telefon kuyruğuyla ayrıca sınar.

- `enqueue` ortak örneği ekler. `enqueue -` standart girdiden sentetik özet, `ack -` standart girdiden tek bir ACK okur. `-` yerine kapsayıcı içindeki dosya yolu da verilebilir. Girdi sınırı 4096 bayt.
- `send` ilk olarak en az denenen bekleyen kaydı, eşitlikte en eski satırı verir. Yeniden iletim zamanını testi yürüten çağıran belirler. Bağlantı yokken `send` çağırma. `status` bekleyen ve teslim edilen oturumları, güncel revizyonlara ait toplam deneme sayısını verir.
- `ack` yalnızca en az bir kez gönderilmiş, aynı oturum ve aynı revizyondaki özeti onaylar. Eşleşmeyen ve eski ACK etkisizdir. Yeni revizyon eski özeti değiştirir ve kendi deneme sayısı sıfırdan başlar. Aynı revizyonla farklı içerik reddedilir.
- Aynı senaryoyu temiz başlatmak için yeni test birimi seç. Varsayılan dosya `/state/outbox.sqlite`. `--db` seçeneğini alt komuttan önce ver. Gerçek veri kullanma. `send` çıktısı sözleşme verisidir ve log deposuna gönderilmez.

## Oturum akışı · P1-C

Simülatörün saati ve sensörü yok. Her geçişte zamanı çağıran tam saniyeli UTC ile verir, zaman geri gidemez. Aynı anda tek oturum kaydedilir. Kayıt durumu ve biten özet aynı `/state` biriminde kalır, bu yüzden her komut ayrı süreç olabilir.

~~~powershell
$case = 'bb-watch-' + [guid]::NewGuid().ToString('N')
$run = @('run', '--rm', '--network', 'none', '-i', '-v', "${case}:/state", 'bb-watch:p0')
docker @run start session-037 --sport running --event event-a --ngo ngo-a --at 2026-12-01T09:00:00Z
docker @run pause --at 2026-12-01T09:05:00Z
docker @run resume --at 2026-12-01T09:06:00Z
docker @run finish --distance-meters 3000 --at 2026-12-01T09:21:00Z
docker @run send
# Telefon yanıtı kayboldu. Bağlantı gelince aynı revizyon tekrar gider.
docker @run send
Get-Content -Raw contracts/watch/examples/ack-v1.json | docker @run ack -
docker @run send
docker @run status
~~~

İki `send` aynı `session-037`, `revision=1` ve `durationSeconds=1200` özetini verir. Duraklanan bir dakika aktif süreye girmez, `endedAt` bitiş zamanıdır. ACK sonrası `send` boş döner, son durum `{"pending":0,"delivered":1,"attempts":2}`.

- `start` oturum kimliğini, sporu (`walking`, `running`, `cycling`), etkinliği ve STK'yı v1 şemasına göre hemen denetler. Kaydı süren bir oturum varken veya kimlik daha önce kullanıldıysa reddedilir.
- `pause` yalnız koşan, `resume` yalnız duraklamış oturumu değiştirir. `finish` duraklıyken de çalışır. Tam metre ve en az bir saniye aktif süre ister.
- `finish` özeti doğrular ve teslim kuyruğuna aynı işlemde yazar. Biten oturum kapanır. Reddedilen her komut kaydı değiştirmez, çıkış kodu 1 ve tek hata satırı verir.
- Bu akış demo kaynağıdır. Fiziksel saat ölçümü ve telefonun kalıcı kayıt sayısı ayrıca kanıtlanır.

## Telefon provasına devir · P1-C

P0 provası simülatörü `enqueue` ile besler. Aynı teslimleri oturum akışıyla üretmek için `enqueue` yerine aşağıdaki iki komut kullanılır. Çıktı ortak örnekle bayt bayt aynıdır, sonraki adımlar ve beklenen durumlar değişmez. Bu eşdeğerliği [tests/watch/test_rehearsal.py](../../tests/watch/test_rehearsal.py) korur.

~~~sh
python tools/watch-sim/cli.py start session-037 --sport running --event event-a --ngo ngo-a --at 2026-12-01T09:00:00Z
python tools/watch-sim/cli.py finish --distance-meters 3000 --at 2026-12-01T09:20:00Z
~~~

| Adım | Komut | Beklenen |
| --- | --- | --- |
| İlk teslim, ACK düşer | `send > /state/first.json` | Ortak örnek |
| Yeniden teslim | `send > /state/retry.json` | `first.json` ile aynı bayt |
| ACK öncesi | `status` | `{"pending": 1, "delivered": 0, "attempts": 2}` |
| Telefonun ACK'si | `ack /state/stored.json` | Çıktı yok |
| ACK sonrası | `status` | `{"pending": 0, "delivered": 1, "attempts": 2}` |
| Fazladan teslim | `send` | Boş |

- Akışa duraklama eklenirse aktif süre 1200 sn kalır, yalnız `endedAt` bitiş zamanına kayar. Ortak örnekle birebir karşılaştıran bir kontrol bu durumda `endedAt` farkını beklemelidir.
- `tests/e2e/` provasını bu akışa geçirmek X işidir. Saat tarafı yalnız komutları ve beklenen çıktıları sağlar.
