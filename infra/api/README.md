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
docker compose up -d --wait api
docker compose run --rm api-migrate
docker compose run --rm api-tests
~~~

`api-migrate` yalnız göç için çalışan, ağda istek kabul etmeyen tek seferlik süreçtir. Yönetici parolasını salt okunur `db-data` biriminden okur. EF Core göç geçmişi ve sabit tohum anahtarları tekrar çalıştırmada çoğaltmayı önler. `api` ve `api-tests` yalnız uygulama parolasına erişir. `bb_app` için P0'da yalnız iki katalog tablosunda okuma yetkisi vardır.

`GET http://api:8080/health/live` sürecin çalıştığını, `GET /health/ready` uygulama yetkisiyle katalog tablolarını okuyabildiğini gösterir. Eksik şemada hazırlık isteği 503 verir. Göç hatasında API başlatılmaz. Port ana makineye yayınlanmaz. Ayrı bir deneme projesinde doğrula. Üretim verilerine göç veya varsayılan hesap uygulama.
