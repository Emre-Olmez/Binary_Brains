# P0-A · Android

Depo kökünden çalıştır. JDK, Android SDK ve Gradle ana makineye kurulmaz. Linux Docker motoruna ve ilk çalıştırmada imajlar, Google Maven, Maven Central, Gradle dağıtımı ve Android SDK için ağ erişimine ihtiyaç var. Android SDK lisans koşulları geçerlidir.

~~~sh
docker compose -f apps/android/compose.yaml build android
docker compose -f apps/android/compose.yaml run --rm --entrypoint sh android /workspace/tests/android/check-build.sh
docker compose -f apps/android/compose.yaml run --rm android :app:checkDebugAarMetadata :app:assembleDebug :app:lintDebug :app:testDebugUnitTest
~~~

Gradle ve uygulamanın Java/Kotlin hedefi JDK 17. Yalnız Robolectric 4.18.1 testlerinde API 37 için aynı imaja ayrı bir Temurin 21 JVM'i eklenir. `verifyTestSdks` görevi `test-sdks.sh` ile API 24 ve 37 görüntülerini ilk kullanımda Maven Central üzerinden indirir ve SHA-512 değerlerini sınar. Bu dosyalar `bb-android_maven` biriminde tutulur.

Konteynerin çalışma dizini `/workspace/apps/android`. İmaj ve Gradle dağıtımı özetle, eklentiler katalogla, uygulama ve test çalışma zamanı bağımlılıkları `app/gradle.lockfile` ile sabitlenir. Sürüm değişiminde Gradle görevlerini `--write-locks` ile çalıştır, kilit farkını incele ve aynı komutları parametresiz doğrula. Derleme çıktıları ve önbellekler Docker birimlerinde kalır.

## Doğrulama kapsamı

- `tests/android/src/InboxTest.kt` API 24 ve 37 için Robolectric ile dosya tabanlı Room veritabanını kapatır ve yeniden açar. Örnekleri salt okunur bağlanan `contracts/` dizininden okur. ACK sonrasında ayrı bir SQLite bağlantısı kaydın kesinleştiğini denetler. Her test kendi veritabanını temizler.
- `Server.kt` içindeki sahte sunucu uygulama sürecinde çalışır, ağa çıkmaz. HTTP v1'de etkinlik yükleme yolu henüz yok. Bu nedenle 200 yanıtı A'nın geçici P0 örneğidir, 401 ve 403 gövdeleri B'nin örneklerinden gelir. Gerçek API P1'de bağlanır.
- `work-runtime` sürümü P0'da sabitlenir. Arka planda yeniden gönderim gerçek API ile birlikte P1-A'da eklenir. P0'da yeniden gönderim düğmeyle yapılır.
- P0-X provası test kapsayıcısına `/p0` altında yalnız denemeye ait yazılabilir birim bağlar. `first.json` ile `retry.json` varsa test aynı oturumu tekrar teslim eder ve ikinci ACK'yi `stored.json` dosyasına yazar. Komut `tests/e2e/P0/README.md` içinde.
- Cihaz provası ayrıdır, Robolectric sonucu yerine geçmez. Uygulama her açılışta sunucu bağlantısı kapalı başlar. Emülatör provası P0-A.03 kapsamında henüz denenmedi, durumu [roadmap](../../roadmap.md#p0-doğrulama-adımları) içinde. İki Android düzeyini ayrı raporla.

Yalnız demo hesabı ve yerel örnekler vardır. P0'da gerçek oturum, ücret, ödeme, hareket eşleştirme, puan hesabı ve gerçek saat desteği yoktur.

## MoveFor · katılımcı demosu

`demo` ayrı bir Jetpack Compose uygulamasıdır. Paket adı `dev.binarybrains.rota`. Normal `debug` derlemesi P0 kuyruk provasını açar. MoveFor örnek verileri ve isteğe bağlı günlük adım toplamlarını uygulamaya özel yerel alanda ayrı saklar. İlk açılışta Ayşe hesabında 20 serbest puan vardır. Örnek başlık ve buluşma noktası kullan. Web paneli ile veri paylaşılmaz. Uygulama kimliği yerinde güncelleme için korunur. Aktivite ve puan simülasyonu çevrimdışı çalışır. Hazır hedeflerin haritaları APK içinde gelir.

Depo kökünde PowerShell ile çalıştır. Geliştirme imzası yerel Docker biriminde kalır. Kurulum için önceden hazır ADB kullanılır.

~~~powershell
docker compose -f apps/android/compose.yaml build android
docker compose -f apps/android/compose.yaml run --rm -v bb-rota-debug:/root/.android android :app:assembleDemo :app:lintDemo :app:testDebugUnitTest
$dir = New-Item -ItemType Directory -Force -Path apps/android/build/rota
docker run --rm --network none -v bb-android_app-build:/build:ro -v "$($dir.FullName):/out" --entrypoint cp bb-android-android /build/outputs/apk/demo/app-demo.apk /out/MoveFor.apk
adb -d install -r apps/android/build/rota/MoveFor.apk
adb -d shell am start -n dev.binarybrains.rota/dev.binarybrains.rota.RotaActivity
~~~

## Konum ve hedef haritası

Etkinlik ayrıntısında tanınan bir buluşma noktası varsa hedef haritası açılır. Aktivite başlamadan hedefi seçince, hareket sırasında ve duraklatmada da yerel harita gösterilir. Elle beyan bir cihaz oturumu başlatmaz. Haritada aç düğmesi seçili hedefi harita uygulamasına veya tarayıcıya iletir. Bu işlem internet gerektirebilir. Cihaz konumu aktarılmaz.

Uzaklığı hesapla düğmesi yaklaşık konum izni ister. İzin varsa ön plandaki hareket sırasında hedefe kuş uçuşu mesafe hesaplanır. Duraklatıldığında konum isteği iptal edilir. Konum saklanmaz.

Harita verisi © [OpenStreetMap katkıcıları](https://www.openstreetmap.org/copyright), [ODbL 1.0](https://opendatacommons.org/licenses/odbl/1-0/). Üç sabit görünüm, Overpass üzerinden alınan yol, arazi ve göl geometrilerinden kuzey yukarı olacak şekilde çizildi. İşaretler aşağıdaki hazır hedefleri gösterir. Kıyı çizgisi yaklaşık olup görseller navigasyon amaçlı değildir.

[Çendik kıyısı](https://webdosya.csb.gov.tr/v2/ced/2026/10/Burdur_icdr2025-20261020113512.pdf#page=36), [Burdur Müzesi](https://www.haritamap.com/yer/burdur-muzesi-merkez) ve [Salda Gölü Tabiat Parkı](https://kampalanlar.com/alan/salda-golu-tabiat-parki/) örnek konumlardır. Serbest metin olarak yazılan buluşma yerleri dış servise gönderilmez. Eşleşen hazır hedef yoksa başlatmadan önce harita hedefini ayrıca seç.

## Günlük ve haftalık adımlar

Bugün ekranında **Adım takibini aç** düğmesine dokun. Android 10 ve üzerinde fiziksel aktivite izni gerekir. İlk sensör okuması başlangıç değeridir. Takip açıkken ekran kapalı olsa da yeni adımlar sayılır. Profil değişince, senaryo yenilenince veya takip kapatılınca ölçüm durur. Telefon yeniden başlatılırsa ya da sistem servisi sonlandırırsa takibi yeniden aç.

Yerel günün hedefi 10.000 adımdır. Pazartesi başlayan haftada 70.000 adım hedeflenir. Hedef üstü adımlar haftalık toplama dahildir. Etkinlikler ve simüle edilen aktiviteler gerçek toplamları değiştirmez. Sensörün kendisi puan kazandırmaz. Adım sayacı bulunmuyorsa **Aktivite başlat → Adım** ile 5.000 adımlık örnek oturumu bitir. Örnek gün ve hafta ayrı etiketlenir.

## Statik MVP provası

1. Etkinlikler sekmesinden Burdur Gölü koşusuna katıl. Bugün ekranında günlük ve haftalık hedefler ilerlemeye devam eder. İlerlemeyi gör ekranında aktivite başlat, Huawei Watch 5 simülasyonunu seç, başlat, duraklat, sürdür ve bitir. Örnekteki 3 km, 30 ayrılmış puan üretir. Serbest 20 puan korunur.
2. Puanlarım üzerinden Yeşil Adım için 30 puanı incele ve onayla. İsteğe bağlı serbest puan kutusunu seçmedikçe diğer bakiye değişmez. Geçmişte durum ve kaynak ayrı görünür.
3. Hesap ve ayarlar menüsünden Kurum rollerini dene ekranına gir. Şirket rolünde dönemi kapat. Dernek rolünde eksik eşleşme bildir, tamamını doğrula ve yayımla. Bildirimde 30 puan katkı ve 1.000 puan toplam görünür. Mert bu gönderiyi göremez.
4. Hesap ve ayarlar menüsünde bağlantı simülasyonunu kapat, yeni bir aktivite bitir. Bekleyen kaydı uygulamayı yeniden açtıktan sonra aynı hesapla eşitle. Tekrar ve inceleme düğmeleri son aktivite üzerinde ikinci kaynak gelişini canlandırır. Hesap değişimi ve senaryo değişimi ayrıdır. Yeni senaryo yüklemek onayla tüm yerel denemeyi sıfırlar.
5. Kişisel veya topluluk etkinliği oluştur. Yerinde etkinlik için buluşma noktası gerekir. Günlük hedefte elle giriş yoktur. Etkinlikte Aktivite başlat içindeki Elle beyan kaynağı AC-05, AC-06 ve AC-11 içindir.
6. Hesap ve ayarlar menüsünden günü ilerlet, örnek ölçümü değiştir veya takip ve araştırmayı birbirinden bağımsız ayarla. Bireysel oturumların günlük üst sınırı 100 puandır. Örnek takvimi ilerletmek telefon sayacını etkilemez.

Mobil arayüzde kurum adımları dahil tüm katkılar puanla gösterilir. PRD’deki parasal dönem karşılığı web kurum ekranlarına aittir. Üretim kimlik doğrulaması, gerçek saat, sunucu eşitlemesi, iki cihazlı yarış ve transfer kapsam dışıdır.

`tests/android/rota/` normal debug birim testlerine dahildir. `tests/android/rota-integration/` önceki sunucu istemcisini ayrı sınar. Bu betik çevrimdışı arayüzü doğrulamaz. Aynı Docker birimlerini kullanan Gradle görevlerini sırayla çalıştır.
