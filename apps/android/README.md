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

## Rota · katılımcı demosu

`demo` derlemesi Android 7 ve sonrası için ayrı bir Compose uygulamasıdır. Paket adı `dev.binarybrains.rota`. Normal `debug` derlemesi P0 kuyruk provasını açmaya devam eder. Bu demo, `claude/demo-mvp` dalının `f140e37` sürümündeki bellek içi sunucuyu kullanır. Sunucu yeniden başladığında örnek veriler sıfırlanır. Yalnızca sentetik hesaplarla çalıştır.

Sunucunun bulunduğu çalışma ağacında imajı derle. Sunucu zaten açıksa bu adımı atla.

~~~sh
docker build --pull=false -f infra/api/Dockerfile -t bb-demo-api:f140e37 .
docker run -d --rm --name bb-demo-mvp -p 127.0.0.1:8090:8080 -e ASPNETCORE_ENVIRONMENT=Demo -e ASPNETCORE_HTTP_PORTS=8080 bb-demo-api:f140e37 dotnet Api/bin/Release/net10.0/Api.dll
~~~

Android dalının depo kökünde PowerShell ile çalıştır. Docker içinde oluşturulan geçici geliştirme imzası yeniden kurulumlar için yerel birimde kalır. Fiziksel cihaza erişim için önceden hazır ADB kullanılır.

~~~powershell
docker compose -f apps/android/compose.yaml build android
docker compose -f apps/android/compose.yaml run --rm -v bb-rota-debug:/root/.android android :app:assembleDemo :app:lintDemo :app:testDebugUnitTest
$dir = New-Item -ItemType Directory -Force -Path apps/android/build/rota
docker run --rm --network none -v bb-android_app-build:/build:ro -v "$($dir.FullName):/out" --entrypoint cp bb-android-android /build/outputs/apk/demo/app-demo.apk /out/Rota.apk
adb -d reverse tcp:8090 tcp:8090
adb -d install -r apps/android/build/rota/Rota.apk
adb -d shell am start -n dev.binarybrains.rota/dev.binarybrains.rota.RotaActivity
~~~

USB yeniden bağlandığında `adb -d reverse tcp:8090 tcp:8090` komutunu tekrarla. Açık HTTP yalnız `127.0.0.1` için etkin. Ayşe veya Mert hesabından etkinliğe katıl, etkinlik kartından mesafe kaydet ve puan bağışını onayla. Bağış görünümü için [STK panelini](http://localhost:8090/?as=ngo-a) yenile. Yeni etkinlikler için uygulamada Yenile düğmesini kullan. Onaylanmamış bir komut yalnız ilgili hesabın tekrar deneme düğmesiyle, aynı anahtarla gönderilir. Demo sunucusu sıfırlanırsa eski tekrar anahtarları da unutulur.

`tests/android/rota/` testleri normal debug birim testleriyle çalışır. İki imajı ve önbellekleri yukarıdaki adımlarla hazırladıktan sonra depo kökünde `./tests/android/rota-integration/run.ps1` ile kapalı ağda tek kullanımlık sunucu üzerinde tekrar, ret ve hesap ayrımı denemelerini çalıştır. Aynı Docker birimlerini kullanan Gradle görevlerini sırayla çalıştır.

Test bittiğinde bağlantıyı kaldırmak için `adb -d reverse --remove tcp:8090` kullanılabilir. `docker stop bb-demo-mvp` bellek içi oturumu sonlandırır.
