# P0 · Kayıpsız teslim ve temiz kurulum provası

[Ortak koşunun](../../../roadmap.md#ortak-senaryo) iki teslimini, HTTP erişimini, veritabanı yetkilerini ve log kesintisini doğrula. Puan üretimi P1’e aittir.

## Çalıştırma

PowerShell ile depo kökünden çalış. Ana makinede Docker dışında proje bağımlılığı gerekmez. İlk çalıştırma imajları, SDK ve paketleri indirir. Her komut başarısızlıkta hata verir. Alan dosyalarını içeren birleşik bir çalışma ağacında sözleşme ve API provası şu komutla çalışır.

~~~powershell
./tests/e2e/P0/verify.ps1
~~~

Alanlar ayrı Git çalışma dizinlerindeyse klasör adlarını kendi yollarınla eşleştir. Dal değiştirmek gerekmez.

~~~powershell
$sources = @{
    ApiRoot = '../bb-p0-b'
    WatchRoot = '../bb-p0-c'
}
./tests/e2e/P0/verify.ps1 @sources -Stage contracts
./tests/e2e/P0/verify.ps1 @sources -Stage api
~~~

| Aşama | Girdi ve eylem | Geçiş koşulu |
| --- | --- | --- |
| `contracts` | Saat v1 ve HTTP v1 örnekleri, OpenAPI yanıtları, kayıp ACK sonrası yeni süreçte tekrar | Her iki teslimde aynı `session-037`, revizyon 1, `event-a`, `ngo-a`, `demo`, `running`, 3.000 m, 1.200 sn ve 09:00–09:20 UTC. 200, 401 ve 403 gövdeleri şemaya uyar. |
| `api` | Boş PostgreSQL üzerinde ilk ve ikinci göç, servis hazırlığı, gerçek HTTP çağrıları ve geçit kesintisi | Hesapsız istek 401, diğer STK 403, yetkili STK 200. API olayı işlem izine bağlanır. Altyapı olayı tek başına yeterli değildir. Log kesintisi sonuçları değiştirmez. |

**Sıfırlama** — Her koşuda yeni bir `bb-p0-<rastgele>` proje adı ve yeni deneme birimleri kullanılır. Saat için yalnız bu koşunun SQLite birimi, API için yalnız bu koşunun Compose projesi ve birimleri temizlenir. Ortak geliştirme veritabanını sıfırlama.

**Kanıt** — Komut, alan commit'leri, sınanan ortam, beklenen ve gözlenen sonuçları [görev kaydına](../../../docs/changes/P0-X/007.md) bağla. Ham API yanıtı, parola ve cihaz kimliği ekleme. Yalnızca `contracts` geçerse telefon veya API adımını kapatma.
