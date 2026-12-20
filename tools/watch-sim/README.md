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
