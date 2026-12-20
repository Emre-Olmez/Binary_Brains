# P0-X · İlk kurulum için teknoloji seçimi

**20 Aralık 2026 · P0 başlangıç kararı.** Uygulanacak sürümlerin tek listesi [PRD'deki teknoloji matrisidir](../../prd.md#p0-teknoloji-matrisi). Bu kayıt seçimlerin gerekçesini açıklar. Derleme ve cihaz sonuçları [P0 görevlerine](../../roadmap.md#p0-doğrulama-adımları) aittir.

## Bağlam ve seçenekler

Telefonun çevrimdışı çalışması, saatin aynı özeti tekrar gönderebilmesi ve API'nin tek kazanım yazması gerekiyor. İlk kurulum sırasında üç alanın farklı araç sürümleri seçmesi, aynı örneğin neden başarısız olduğunu anlamayı zorlaştırır.

| Seçenek | Sonuç |
| --- | --- |
| Her kurulumda en yeni paketleri çöz | Derleme SDK'sı, eklentiler ve cihaz gereksinimleri farklı günlerde değişebilir. Elendi. |
| Bütün geliştirmeyi gerçek saat seçimine bağla | İmza veya izin gecikmesi telefon ve API işlerini de bekletir. Elendi. |
| Birlikte kullanılabilen kararlı sürümleri seç, fiziksel profili koşullu tut | A ve B ortak örnekle, C simülatörle başlayabilir. Her alan kendi kilitlerini üretir. Seçildi. |

## Kararı belirleyen uyumluluk sınırları

### Android

- [Robolectric 4.18.1 SDK tablosu](https://github.com/robolectric/robolectric/blob/robolectric-4.18.1/robolectric/src/main/java/org/robolectric/plugins/DefaultSdkProvider.java#L73) Android 17 testini Java 21 ile çalıştırır. Bu nedenle Docker içinde birim testi için ayrı Java süreci seçildi. Uygulamanın derleme hedefi ve Gradle JVM'i 17 kalır. Robolectric gerçek telefon bağlantısına kanıt sağlamaz.
- [AGP 9.2 tablosu](https://developer.android.com/build/releases/agp-9-2-0-release-notes) en fazla API 37.0, en az Gradle 9.4.1, varsayılan Build Tools 36.0.0 ve JDK 17 bildiriyor. [Android 17](https://developer.android.com/about/versions/17/setup-sdk) için API 37 seçildi. Wrapper sürümü [Gradle](https://docs.gradle.org/9.7.0/userguide/compatibility.html) ve [Kotlin](https://kotlinlang.org/docs/gradle-configure-project.html) destek aralıklarının kesişiminde.
- [Yerleşik Kotlin](https://developer.android.com/build/migrate-to-built-in-kotlin) etkin kalır. Üst düzey `plugins` bloğunda Compose eklentisi Kotlin Gradle eklentisinin sürümünü hizalar. [KSP2](https://github.com/google/ksp/releases/tag/2.3.16) ayrı sürümlenir ve [Room](https://developer.android.com/jetpack/androidx/releases/room) için kod üretir.
- [Compose BOM](https://developer.android.com/develop/ui/compose/bom) UI bağımlılıklarını birlikte yönetir. [Eylül BOM'u](https://maven.google.com/web/index.html#androidx.compose:compose-bom:2026.09.00) seçildi. [Compose UI 1.13](https://developer.android.com/jetpack/androidx/releases/compose-ui) hattı `compileSdk` 37.1 gerektiriyor. Bu düzey için [AGP alt sınırı](https://developer.android.com/build/releases/about-agp) 9.3.1. BOM yükseltmesinde SDK ve derleme eklentisini birlikte değerlendir.
- [Activity](https://developer.android.com/jetpack/androidx/releases/activity) ve [Lifecycle](https://developer.android.com/jetpack/androidx/releases/lifecycle) kendi sürümlerini izler. [WorkManager](https://developer.android.com/jetpack/androidx/releases/work) 2.12 ile alt sınırı API 24'e yükseltti. Telefonun alt sınırı bu nedenle Room'un API 23 gereksinimini de karşılar.

### Sunucu ve veri

- [Microsoft'un SDK tablosu](https://dotnet.microsoft.com/en-us/download/dotnet/10.0) SDK, C# ve ASP.NET Core eşleşmesini verir. [.NET 10 LTS desteği](https://dotnet.microsoft.com/en-us/platform/support/policy) 14 Kasım 2028'e kadar sürer. Destek için yama takibi gerekir. [global.json](https://learn.microsoft.com/en-us/dotnet/core/tools/global-json) SDK seçimini, [NuGet kilidi](https://learn.microsoft.com/en-us/nuget/consume-packages/package-references-in-project-files) paket çözümünü sabitler.
- [Npgsql EF sağlayıcısı](https://www.nuget.org/packages/Npgsql.EntityFrameworkCore.PostgreSQL/10.0.4) EF Core ve Relational için en az 10.0.15 ve 11.0.0'dan düşük bir sürüm, sürücü için en az 10.0.4 ister. [EF Core](https://www.nuget.org/packages/Microsoft.EntityFrameworkCore/10.0.16), [Design](https://www.nuget.org/packages/Microsoft.EntityFrameworkCore.Design/10.0.16) ve [dotnet-ef](https://www.nuget.org/packages/dotnet-ef/10.0.16) aynı yamada seçildi.
- [PostgreSQL 18.7](https://www.postgresql.org/docs/18/release-18-7.html) mevcut ana seriyi korur. [18 serisi desteği](https://www.postgresql.org/support/versioning/) 14 Kasım 2030'a kadar sürer. [Npgsql EF 10](https://www.npgsql.org/efcore/release-notes/10.0.html) PostgreSQL 18 özelliklerini destekler. AC-10 için iki bağımsız bağlantı aynı bakiyeyi harcamayı denediğinde yalnız geçerli tahsis kesinleşmelidir.
- [ASP.NET Core 10](https://learn.microsoft.com/en-us/aspnet/core/release-notes/aspnetcore-10.0?view=aspnetcore-10.0#openapi-31-support) OpenAPI 3.1'i destekler. [OpenAPI 3.1.2](https://spec.openapis.org/oas/v3.1.2.html) HTTP belgesinin biçimini belirler. Saatin [JSON Schema 2020-12](https://json-schema.org/draft/2020-12) şeması kendi sürümünü taşır. İki şema ortak örnekle karşılaştırılır.

### Huawei ve simülatör

- [WATCH 5 sürüm eşlemesi](https://developer.huawei.com/consumer/en/doc/harmonyos-releases/overview-510/) aynı tabloda cihaz ailesini, API'yi, DevEco Studio'yu ve SDK'yı gösterir. Bu nedenle sınanabilir bir referans profildir. [Huawei cihaz sınıfları](https://developer.huawei.com/consumer/en/doc/best-practices/bpta-smartwatch/) farklı geliştirme seçeneklerine sahiptir. Model adından Lite JS veya ArkTS desteği çıkarma.
- [Wear Engine API'si](https://developer.huawei.com/consumer/en/doc/harmonyos-references/wearengine_api/) için `canIUse('SystemCapability.Health.WearEngine')` sonucunu ve kullanılan her çağrının cihaz desteğini kontrol et. [Android sürüm geçmişi](https://developer.huawei.com/consumer/en/doc/connectivity-guides/version-change-history-0000001086350238/) Android 14 ve Huawei Health alt sınırını verir. [Telefon entegrasyonuna](https://developer.huawei.com/consumer/en/doc/connectivity-guides/integrating-phone-sdk-0000001051137958/) göre manifestte `queries` altında `com.huawei.health` görünürlüğünü doğrula. İzin reddi ve çift yönlü mesaj testi ayrı koşullardır.
- [CPython 3.12](https://devguide.python.org/versions/) belge araçlarıyla aynı Python ailesini kullanır. [jsonschema](https://pypi.org/project/jsonschema/4.26.0/) seçilen şema lehçesini destekler. [Biçim denetimi](https://python-jsonschema.readthedocs.io/en/stable/validate/) varsayılan olarak kapalıdır. UTC biçimini, bitişin başlangıçtan sonra olduğunu ve revizyon sırasını ayrıca sına.

## Güvenlik, geçiş ve geri alma

1. Bu karar veri taşımaz. İlk kurulumda alan sahibi [kilit dosyalarını](../../Agent.md#sürüm-yönetimi) üretir ve temiz ortamda doğrular. Simülatör yalnız sentetik veri işler. İmza, erişim anahtarı, gerçek sağlık kaydı veya cihaz seri numarası kanıta girmez.
2. Yama değişikliğinde destek süresini, güvenlik duyurularını ve tüketici uyumunu yeniden kontrol et. Matris, etkilenen kilitler ve test kanıtları eşleşmeden yeni sürümü doğrulanmış sayma.
3. İlk seçim geri alınırsa teknoloji önerilerini yeniden değerlendirmeye aç. Sonraki güncellemelerde bir önceki matrisi geri getir. Her iki durumda yeni bir X kaydı ekle. Uygulama oluştuysa ilgili alan son çalışan bağımlılıklara ve kilitlere birlikte döner. Veritabanı göçü varsa önce yedekten geri yüklemeyi ve eski okuyucu uyumunu test et. Cihaz doğrulaması başarısız olursa etiketli simülatöre dön.
