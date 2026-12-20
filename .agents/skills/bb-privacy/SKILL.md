---
name: bb-privacy
description: Binary Brains hesap ve kurum yetkileri, sağlık verisi, araştırma izni, sentetik rapor, reklam veya bildirim gizliliğini incelemek için kullan.
---

# Yetki ve veri ayrımı

Önce repo kökündeki AGENTS.md, Agent.md, prd.md ve roadmap.md ile ilgili görev kaydını oku. Çelişkide güncel proje sözleşmesini esas al.


İncelemede veri akışını kaynak → depolama → yanıt → log → rapor olarak izle. Her bulguyu dosya, etkilenen rol, AC kimliği, kanıt ve düzeltme testiyle yaz. İlgili alanın dışındaki değişikliği sahibine devret.

- AC-11 ve AC-16. Aktivite takibi ile araştırma kararını ayır. Ret puanı değiştirmez. 40 sentetik katılımcı örneğinde yalnız izinli, uygun ölçümleri kullan. Elle beyanı, reddedenleri ve canlı satırları dışla. Medyan tempo, tamamlama paydası ve boş küme davranışını örnekle doğrula. Gerçek rota, sağlık verisi ve reklam hedeflemesi arasında aktarım yok.
- AC-12–14. Katılımcı, düzenleyici, şirket, STK ve farklı kurum için kendi/başka nesne ve dönem matrisini sınırla. Kullanıcının gönderdiği rolü kanıt sayma. Katkısız kullanıcı bildirim, liste ve doğrudan nesne isteğinde sonuç görmemeli.
- Oturum değişince önbellek, yerel kuyruk ve bildirimleri incele. Anahtar, belirteç ve kişisel ölçüm loglara girmemeli. Sentetik veriyi sağlık deposundan uzak tut. Örnek reklamı aktivite ve ödeme akışına sokma.

Yalnız yerel yetkili test ortamı ve kurgusal hesaplar kullan. Canlı veri paylaşımı veya gerçek ödeme başlatma. Belirsiz kullanım iznini açık engel olarak bildir.

## ECC dayanakları

[security-review](https://github.com/affaan-m/ECC/blob/794513ac4b188d2bca645a9e44e258c89c8ba92e/skills/security-review/SKILL.md)
