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
