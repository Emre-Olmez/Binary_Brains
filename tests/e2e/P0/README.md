# P0 · Kayıpsız teslim ve temiz kurulum provası

[Ortak koşunun](../../../roadmap.md#ortak-senaryo) iki teslimini, HTTP erişimini, veritabanı yetkilerini ve log kesintisini doğrula. Puan üretimi P1’e aittir.

## Çalıştırma

PowerShell ile depo kökünden çalış. Ana makinede Docker dışında proje bağımlılığı gerekmez. İlk çalıştırma imajları, SDK ve paketleri indirir. Her komut başarısızlıkta hata verir. Alan dosyalarını içeren birleşik bir çalışma ağacında sözleşme, telefon ve API provası şu komutla çalışır.

~~~powershell
./tests/e2e/P0/verify.ps1
~~~

Alanlar ayrı Git çalışma dizinlerindeyse klasör adlarını kendi yollarınla eşleştir. Dal değiştirmek gerekmez.

~~~powershell
$sources = @{
    ApiRoot = '../bb-p0-b'
    WatchRoot = '../bb-p0-c'
    AndroidRoot = '../bb-p0-a'
}
./tests/e2e/P0/verify.ps1 @sources -Stage contracts
./tests/e2e/P0/verify.ps1 @sources -Stage android
./tests/e2e/P0/verify.ps1 @sources -Stage api
~~~

| Aşama | Girdi ve eylem | Geçiş koşulu |
| --- | --- | --- |
| `contracts` | Saat v1 ve HTTP v1 örnekleri, OpenAPI yanıtları, kayıp ACK sonrası yeni süreçte tekrar | Her iki teslimde aynı `session-037`, revizyon 1, `event-a`, `ngo-a`, `demo`, `running`, 3.000 m, 1.200 sn ve 09:00–09:20 UTC. 200, 401 ve 403 gövdeleri şemaya uyar. |
| `android` | Simülatörün iki teslimi telefon testine `/p0` ile verilir. İlk ACK düşer, telefonun yazdığı son ACK simülatöre döner. | API 24 ve 37 Robolectric testleri gerçekten çalışır ve geçer. Veritabanı yeniden açıldıktan sonra tek bekleyen kayıt kalır. ACK şemaya uyar. Simülatörde `pending` 1’den 0’a iner ve yeni `send` boş döner. |
| `api` | Boş PostgreSQL üzerinde ilk ve ikinci göç, servis hazırlığı, gerçek HTTP çağrıları ve geçit kesintisi | Hesapsız istek 401, diğer STK 403, yetkili STK 200. API olayı işlem izine bağlanır. Altyapı olayı tek başına yeterli değildir. Log kesintisi sonuçları değiştirmez. |

**Sıfırlama** — Her koşuda yeni bir `bb-p0-<rastgele>` proje adı ve yeni deneme birimleri kullanılır. Saat ve telefon için yalnız bu koşunun teslim birimi, API için yalnız bu koşunun Compose projesi ve birimleri temizlenir. Android derleme önbelleği `bb-android` projesinde korunur. Aynı anda ikinci bir Gradle koşusu başlatma. Ortak geliştirme veritabanını sıfırlama.

**Kanıt** — Komut, alan commit'leri, sınanan ortam, beklenen ve gözlenen sonuçları [görev kaydına](../../../docs/changes/P0-X/009.md) bağla. Ham API yanıtı, parola ve cihaz kimliği ekleme. Yalnızca `contracts` geçerse telefon veya API adımını kapatma. `android` sonucu Robolectric kanıtıdır, fiziksel telefon veya saat bağlantısını kanıtlamaz.
