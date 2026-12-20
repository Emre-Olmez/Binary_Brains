---
name: bb-verify
description: Binary Brains P0-X–P4-X entegrasyon kapıları, kabul kanıtları, görev kayıtları, PR öncesi kontrol ve üç dakikalık jüri demosu için kullan.
---

# Entegrasyon ve demo · X

Önce repo kökündeki AGENTS.md, Agent.md, prd.md ve roadmap.md ile ilgili görev kaydını oku. Çelişkide güncel proje sözleşmesini esas al.


İstenen fazın roadmap bağımlılıklarını ve alan sahiplerini kontrol et. İnceleme isteğinde salt okunur çalış. Uygulamada önce hatayı gösteren test, ardından dar düzeltme ve tekrar testi uygula. Başka alanın kaynaklarını sessizce değiştirme.

- P0-X. İki sözleşmede event-a, ngo-a, session-037, running, 3.000 m ve 1.200 sn örneğini eşleştir. Saatte teslim ve ACK, telefonda tek kalıcı kayıt, API’de tek kazanım ayrı iddialardır. Eksik şemayı raporla.
- P1-X. Temiz demo verisinde 5 km hedefe katıl, 3 km bitir. A’ya 30 ayrılmış ve 20 serbest olmalı. Kullanıcı onayıyla yalnız 30 bağışla. 970 + 30 = 1.000 puan, örnek 100 TL. Şirket bildirir, STK doğrular ve yayımlar. Katılımcı kendi 30 puanı ile dönem toplamını ayrı görür. Sahte HTTP bu kapıyı geçirmez.
- P2-X. Elle ve saatten aynı koşu, iki ayrı koşu, etkinlikten çıkış, günlük hedefe dönüş ve geç teslimi karşılaştır.
- P3-X. Eşzamanlı bağış, 90/100 TL uyuşmazlığı, farklı dönem, yanlış kurum, izin reddi ve canlı veri ayrımını sına.
- P4-X. AC-01–AC-16 için her satıra geçti, kaldı veya denenmedi durumunu, komut veya gözlemi, ortamı ve engeli yaz. Üç dakikalık jüri akışını ölç. Simülatör ile fiziksel cihazı ayrı belirt.

Mevcut araç zincirine göre Android derleme/lint/test, sunucu derleme ve gerçek PostgreSQL testleri, saat şema ve simülatör kontrollerini seç. Olmayan aracı başarılı sayma. Değişiklik görevinde Agent.md uyarınca yeni kaydı ve üç belgeyi sync sonrası incele. Kapsamdaki değişiklikler sahnelendiğinde `docker compose run --rm docs check --base develop` ve `git diff --cached --check` çalıştır. Test, engel ve geri alma yolunu bildir. İnceleme yetkisi kendiliğinden push veya merge yetkisi vermez.

## ECC dayanakları

[verification-loop](https://github.com/affaan-m/ECC/blob/794513ac4b188d2bca645a9e44e258c89c8ba92e/skills/verification-loop/SKILL.md) · [tdd-workflow](https://github.com/affaan-m/ECC/blob/794513ac4b188d2bca645a9e44e258c89c8ba92e/skills/tdd-workflow/SKILL.md) · [contract-first](https://github.com/affaan-m/ECC/blob/794513ac4b188d2bca645a9e44e258c89c8ba92e/skills/contract-first/SKILL.md)
