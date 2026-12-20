# Saat v1 · Etkinlik özeti ve alındı

Bu P0 profili [ortak örneği](../../roadmap.md#ortak-senaryo) UTF-8 JSON olarak taşır. Gönderici ve alıcı birer JSON nesnesi kullanır. Tekrarlanan anahtarlar, bilinmeyen alanlar ve kesirli sayı gösterimi reddedilir.

| Mesaj | Sözleşme | Örnek |
| --- | --- | --- |
| Saat → telefon | [activity-v1.schema.json](activity-v1.schema.json) | [Özet](examples/activity-v1.json) |
| Telefon → saat | [ack-v1.schema.json](ack-v1.schema.json) | [Alındı](examples/ack-v1.json) |

- Şema sürümü `1` sabit. Oturumun her düzeltmesi daha yüksek bir `revision` kullanır. Aynı oturum ve revizyonla farklı içerik gönderilemez.
- `startedAt` ve `endedAt` tam saniyeli UTC zamanlarıdır. Bitiş başlangıçtan sonra olmalı, etkin süre geçen süreyi aşmamalıdır. Takvim ve süre denetimini [doğrulayıcı](../../tools/watch-sim/contract.py) şemaya ek olarak yapar. Uzunluk tam metre, etkin süre tam saniyedir.
- `eventId` ve `ngoId` bu etkinlik profilinde zorunludur. Yetki ve puanı sunucu belirler. `source=demo` sentetiktir. Simülatör `watch` kaynağı üretemez.
- Hesap bağlamını alıcı güvenilir eşleştirmeden alır. Aynı hesap, oturum ve revizyonla gelen tekrarda kalıcı ikinci kayıt açılmaz. Telefon, kalıcı yazımdan sonra `stored` döner. ACK yalnız eşleşen oturum ve revizyona uygulanır. Ağdaki teslim tek başına kalıcılık kanıtı sayılmaz.
- P0 simülatörü her veri biriminde tek kurgusal hesap kullanır. Aynı birimi başka bir hesapla paylaşma. Kimlik, rota veya sağlık bilgisi taşıma.

## P2 örnekleri · B için test girdisi

[examples/p2/](examples/p2/) altındaki özetler sentetiktir (`source=demo`) ve simülatörün `start` → `finish` akışından bayt bayt aynı çıkar. Sayılar kabul satırlarından alınmıştır. Puanı sunucu hesaplar.

| Örnek | Kabul | İçerik |
| --- | --- | --- |
| [walking-5000m.json](examples/p2/walking-5000m.json) | AC-03 | 2 Aralık, 5.000 m yürüyüş, 3.600 sn |
| [running-5000m.json](examples/p2/running-5000m.json) | AC-03 | 3 Aralık, 5.000 m koşu, 1.800 sn |
| [cycling-5000m.json](examples/p2/cycling-5000m.json) | AC-03 | 4 Aralık, 5.000 m bisiklet, 1.200 sn |
| [activity-v1.json](examples/activity-v1.json) | AC-06 | Elle kaydedilen 3 km koşunun saatten gelen hâli |
| [running-after-037.json](examples/p2/running-after-037.json) | P2-B.04, P2-C.02 | `session-037` bittiği 09:20:00 saniyesinde başlayan ayrı koşu, `session-038`, 2.000 m. Bitiş ve başlangıcın aynı saniyede olması eşleştirme için bilinçli bir sınır vakasıdır. 3.000 + 2.000 m ile event-a hedefi tam dolar. |

**B tarafında gereken kayıtlar** — Etkinlik kimlikleri bu örnekler için seçildi. Örnekler aşağıdaki kayıtlar olmadan reddedilir veya 0 puan alır.

| Etkinlik | Spor | STK | Kişi başı hedef | Aktif gün (UTC) |
| --- | --- | --- | --- | --- |
| `event-a` | running | `ngo-a` | 5.000 m | 1 Aralık |
| `event-walking` | walking | `ngo-a` | en az 5.000 m | 2 Aralık |
| `event-running` | running | `ngo-a` | en az 5.000 m | 3 Aralık |
| `event-cycling` | cycling | `ngo-a` | en az 5.000 m | 4 Aralık |

Tek aktif etkinlik kuralı (FR-05) gereği etkinlikler çakışmaz. Katılımcı her etkinliğe o günün özetindeki `startedAt` zamanından önce katılır.

- v1'de `eventId` ve `ngoId` zorunludur. Etkinlikte spor sabit olduğu için her spor ayrı etkinliğe (`event-walking`, `event-running`, `event-cycling`) bağlıdır. Etkinlik dışı günlük özet v1 ile ifade edilemez. Bu açık konu ekip kararını bekler.
- Mesafe sensörü olmayan profilde simülatör oturum başlatmaz, kuyruğa bir şey yazmaz. v1'de dürüst bir `distanceMeters` değeri olmadığı için sahte ölçüm üretilmez.
