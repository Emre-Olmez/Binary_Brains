# P0-C · Huawei saat uygunluğu

**Karar · 20 Aralık 2026.** Fiziksel cihaz ve uygulama imzası sağlanmadığı için bu fazda sentetik `demo` kaynağı kullanılır. Aşağıda “doğrulandı” yalnız belirtilen üretici bilgisini kapsar. Cihazda ölçüm ve aktarım **denenmedi**.

| Denetim | Durum | Kaynak ve yapılacak kontrol |
| --- | --- | --- |
| C01 Model | doğrulandı | [Huawei ürün sayfasında](https://consumer.huawei.com/en/wearables/watch-5/specs/) HUAWEI WATCH 5 akıllı saat ailesi yer alıyor. Denemede tam model ve bölgeyi kaydet. |
| C02 OS ve SDK | doğrulandı | [Üretici eşlemesi](https://developer.huawei.com/consumer/en/doc/harmonyos-releases/overview-510/) WATCH 5 için HarmonyOS 5.1.0, API 18, DevEco Studio 5.1.0.849 ve SDK 5.1.0 (Ohos_sdk_public 5.1.0.110) bildirir. Teslim edilen cihazın sürümünü ayrıca kontrol et. |
| C03 Uygulama profili | doğrulandı | [Geliştirme kılavuzu](https://developer.huawei.com/consumer/en/doc/best-practices/bpta-smartwatch/) kapsamındaki `wearable` profili için ArkTS ve ArkUI seçildi. Gerçek cihaz Lite Wearable ise bu eşleşmeyi kullanma. JS ve uyumlu SDK kararını ayrı kaydet. |
| C04 Telefon | doğrulandı | [Android SDK geçmişi](https://developer.huawei.com/consumer/en/doc/connectivity-guides/version-change-history-0000001086350238/) Wear Engine 5.0.3.304 ile Android 14 ve Huawei Health ≥ 14.0.12.310 bildirir. Bu referans telefonda eşleştirmeyi ayrıca sına. |
| C05 İmza | bilinmiyor | [Android P2P kılavuzuna](https://developer.huawei.com/consumer/en/doc/connectivity-guides/phone-send-message-0000001051059209/) göre uygulama paketini ve eş imza parmak izini doğrula. Beklenmeyen imza ile teslim engellenmeli. Sonuç dışındaki imza bilgilerini saklama. |
| C06 İzin ve yetenek | bilinmiyor | [Wear Engine](https://developer.huawei.com/consumer/en/doc/harmonyos-references/wearengine_api/) için Stage modelinde `canIUse('SystemCapability.Health.WearEngine')` ve çağrı bazında cihaz desteğini denetle. Yetki reddedildiğinde izinsiz ölçüm veya aktarım olmamalı. |
| C07 Sensör | bilinmiyor | [Teknik özellikler](https://consumer.huawei.com/en/wearables/watch-5/specs/) ivmeölçer, jiroskop ve GNSS donanımını listeler. Uygulamanın mesafe ve süreye yetkili erişimini izin verildiğinde ve geri alındığında ayrı sına. |
| C08 Çift yönlü iletişim | bilinmiyor | [Wear Engine P2P](https://developer.huawei.com/consumer/en/doc/connectivity-guides/phone-send-message-0000001051059209/) alıcısını eşleştir. Saatten özet, telefondan kalıcı kayıt sonrasında ACK dönmeli. İlk ACK kaybolduğunda tekrar teslim tek satır bırakmalı. |

FR-01 ve AC-15 fiziksel kanıtı için model, OS, SDK, izin sonucu, teslim ve kalıcı kayıt sayılarını görev kaydına ekle. Kimlik, ham ölçüm, konum ve imza bilgisi ekleme. [Teknoloji matrisi](../../prd.md#p0-teknoloji-matrisi) ve [ortak örnek](../../roadmap.md#ortak-senaryo) kapsamını koru.
