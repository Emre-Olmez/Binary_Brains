---
name: bb-watch
description: Binary Brains C görevlerinde Huawei saat uyumluluğu, Wear Engine mesajları, sensör, ACK, bağlantı kopması ve saat simülatörü için kullan.
---

# Huawei saat · C

Önce repo kökündeki AGENTS.md, Agent.md, prd.md ve roadmap.md ile ilgili görev kaydını oku. Çelişkide güncel proje sözleşmesini esas al.


Yazım alanı `apps/watch/`, `contracts/watch/`, `tests/watch/`, `tools/watch-sim/`. Telefon alıcısı A’ya ait.

- Önce model, OS sürümü, imza, izin, desteklenen sensör ve iletişim API’si için kanıt tablosu oluştur. Her satıra doğrulandı, desteklenmiyor veya bilinmiyor yaz. Gerçek modele ait üretici belgesini veya cihaz gözlemini belirt. ArkTS ya da Lite JS seçimini bu kanıta bağla. ECC’nin genel sözleşme örneklerinden Huawei desteği çıkarma.
- `contracts/watch/activity-v1.schema.json` ve alındı örneklerini birlikte geliştir. Şema sürümü, sabit oturum kimliği, revizyon, kaynak, spor, UTC zaman aralığı, metre ve saniyeyi denetle. Alan adlarını mevcut şemadan al. Puan hesaplama sunucuda.
- Başlat → duraklat → sürdür → bitir akışında duraklama süresini ayır. Özeti kalıcı tut. Aynı oturum ve revizyona ait telefon ACK’i gelene dek aynı kaydı yeniden gönder. Eski ACK yeni revizyonu temizlememeli.
- Simülatörde bağlantı kopması, ACK kaybı, yeniden başlatma, geç teslim ve birbirine yakın iki gerçek koşuyu çalıştır. Simülasyon kaynağını demo olarak ayır. Demo ölçümünü sağlık deposuna yazma.

AC-03, AC-06–08 ve AC-15 bulgularını kaynak, teslim sayısı, kalıcı kayıt sayısı ve doğrulama ortamıyla raporla. Fiziksel cihaz yoksa cihaz bölümünü açık bırak.

## ECC dayanakları

[contract-first](https://github.com/affaan-m/ECC/blob/794513ac4b188d2bca645a9e44e258c89c8ba92e/skills/contract-first/SKILL.md) · [tdd-workflow](https://github.com/affaan-m/ECC/blob/794513ac4b188d2bca645a9e44e258c89c8ba92e/skills/tdd-workflow/SKILL.md)
