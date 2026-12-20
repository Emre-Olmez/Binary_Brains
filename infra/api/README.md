# API · P0

Depo kökünde Linux konteynerleriyle çalış. PowerShell'de proje ve portu diğer çalışmalardan ayır.

~~~powershell
$env:COMPOSE_PROJECT_NAME='bb-p0-b'
$env:BB_LOG_PORT='19429'
$env:COMPOSE_FILE='compose.yaml;infra/api/compose.yaml'
docker compose run --rm api-sdk sh -ec 'dotnet --version; dotnet --list-runtimes; dotnet tool restore; dotnet ef --version'
docker compose run --rm api-sdk sh -ec 'dotnet restore --locked-mode; dotnet package list --include-transitive --no-restore; dotnet build --no-restore; dotnet test --no-build --filter FullyQualifiedName~EnvironmentTests'
~~~

Bash ortamında `COMPOSE_FILE` için ayraç `:` olur. `api-sdk` içinde çalışma dizini `/src/backend`. SDK sürümü `global.json`, EF aracı `.config/dotnet-tools.json`, paketler `Directory.Packages.props` ve her projenin `packages.lock.json` dosyasında tanımlıdır. Bir bağımlılığı bilerek değiştirdiğinde `dotnet restore --use-lock-file` çalıştır ve kilit farkını incele.

`db` yalnız Docker veri ağında dinler. `bb_app` parolası salt okunur bağlı birimden alınır. Uygulama ayarları, test çıktısı veya komut satırına bağlantı dizesi koyma. `docker compose down` ile durdur, verileri koru.

## Boş veritabanına göç ve denetim

~~~powershell
docker compose build api
docker compose up -d --wait log-gateway log-ui api
docker compose run --rm api-migrate
docker compose run --rm api-tests
~~~

`api-migrate` yalnız göç için çalışan, ağda istek kabul etmeyen tek seferlik süreçtir. Yönetici parolasını salt okunur `db-data` biriminden okur. EF Core göç geçmişi ve sabit tohum anahtarları tekrar çalıştırmada çoğaltmayı önler. `api` ve `api-tests` yalnız uygulama parolasına erişir. `bb_app` için P0'da yalnız iki katalog tablosunda okuma yetkisi vardır.

`GET http://api:8080/health/live` sürecin çalıştığını, `GET /health/ready` uygulama yetkisiyle katalog tablolarını okuyabildiğini gösterir. Eksik şemada hazırlık isteği 503 verir. Göç hatasında API başlatılmaz. Port ana makineye yayınlanmaz. Ayrı bir deneme projesinde doğrula. Üretim verilerine göç veya varsayılan hesap uygulama.

## Kurum erişimi

Yalnız `Demo` ortamında `GET /v1/organizations/{id}` açılır. `X-Demo-Account` hesap seçicisi gerçek kimlik doğrulaması sağlamaz. `ngo-a`, `ngo-b` ve `company-a` yalnız kendi kurumunu görebilir. Katılımcı ve düzenleyici kurum adına okuyamaz. Eksik, bilinmeyen ve çoklu hesap 401, geçerli hesapla yanlış kurum 403 döndürür. Rol bilgisi sunucudaki katalogdan alınır. Her yanıtın saklama politikası `no-store` olur. Bu ortamda gerçek veri veya herkese açık port kullanma.

`contracts/http/openapi.yaml` JSON biçiminde geçerli OpenAPI 3.1.2 belgesidir. `api-tests` doğrudan çalışan API yanıtlarını bu belgedeki ve örnek dosyalardaki değerlerle karşılaştırır. P0 etkinlik gövdesi sözleşme testleri içindir. Aktivite kabulü ve kazanım P1'de eklenir.

## Yetki olayları ve kesinti deneyi

API her kurum sorgusunda rastgele 32 küçük onaltılık karakterden oluşan bir `X-Trace-Id` üretir. İstemciden gelen iz kimliğini kullanmaz. `log-gateway` servisine yalnızca `service=api`, `event=authorization`, `trace_id`, `outcome=ok|rejected` ve `level=info|warn` gönderilir. İstek, yanıt, kimlik ve sağlık verileri taşınmaz. Log arayüzünde `trace_id:="<yanıttaki değer>"` ile tek olayı ara.

İstek işleyicisi ağ geçidini beklemez. Bellekte 64 olaylık kuyruk dolduğunda yeni olay düşer. İki saniyelik gönderim süresi aşılırsa veya ağ geçidi hata verirse yeniden denenmez. Bu olaylar denetim defteri olarak kullanılamaz.

Yalnızca deneme projesinde aşağıdaki komutları çalıştır. İlk turda test, ağ geçidine erişemediğini ve API'nin 200 ile 403 kararlarının korunduğunu sınar. İkinci turda olayları salt okunur log arayüzünden arar ve izin verilen alanları denetler.

~~~powershell
try {
    docker compose stop log-gateway
    docker compose run --rm --no-deps -e EXPECT_LOG_OUTAGE=1 api-tests
    if ($LASTEXITCODE) { throw 'Kesinti testi başarısız' }
} finally {
    docker compose up -d --wait log-gateway log-ui
}
docker compose run --rm --no-deps api-tests
~~~
