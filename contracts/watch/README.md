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
