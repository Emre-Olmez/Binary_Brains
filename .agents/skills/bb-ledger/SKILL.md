---
name: bb-ledger
description: Binary Brains puan hesaplama, aktivite eşleştirme, PostgreSQL defteri, bağış, çift harcama, dönem kapama ve STK mutabakatını uygularken veya test ederken kullan.
---

# Puan ve mutabakat · B

Önce repo kökündeki AGENTS.md, Agent.md, prd.md ve roadmap.md ile ilgili görev kaydını oku. Çelişkide güncel proje sözleşmesini esas al.


Önce prd.md parametrelerini yeniden oku. Aşağıdaki sayılar demo regresyon örnekleridir. İşlemleri backend ve tests/api içinde doğrula. Sunucu karar verir.

- Metre, binde puan ve kuruşu tam sayıyla işle. Kesirleri koru. Tam puan bağışla. Mesafe ve adımı aynı aralıkta toplama. Geç gelen kayıtta hareket zamanı ve yerel gün sınırını kullan.
- Aynı mesajın tekrarı ile iki kaynağın aynı hareketi bildirmesini ayrı çöz. İlki için kalıcı tekillik, ikincisi için hareket eşleştirme uygula. Belirsiz ikinci kazanımı incelemeye ayır. İki ayrı gerçek koşuyu silme.
- Kişi başına hedefi koru. Etkinlik puanını kendi STK’sına bağla. Ayrılma bunu serbest bırakmaz. Serbest bakiye ekleme açık onay ister. Bağış, tahsis ve dönem kaydını tek işlemde koru. Geçmişi silmeden düzeltme kaydı kullan.
- Gerçek PostgreSQL üzerinde iki bağlantıyla son bakiyeye eşzamanlı talep gönder. Yarışın sonucunu, bakiyeyi ve defter toplamını kontrol et. Dönem kapanırken yeni bağışın yeni döneme düştüğünü ve outbox tekrarının ikinci bildirim üretmediğini sına.
- Şirket bildirir, STK doğrular. 100 TL bildirime 90 TL teyit incelemede kalır. Tahsilat ve dönem doğrulanmadan yayın yok. Yalnız katkı sahipleri sonucu görür.

| Regresyon | Beklenen |
|---|---|
| AC-01–04 | İlerleme kişi bazlı. 5 km koşu 50, bisiklet 25. Günlük elle adım reddedilir. |
| AC-05–07 | Elle 3 km ve saat tekrarı tek 30 puan. Serbest 20 değişmez. |
| AC-08–09 | 12 km koşu bireysel 100, yeterli hedefli etkinlikte 120. A’dan çıkınca 800 A’da kalır. |
| AC-10, AC-12–14 | Çift dokunuş tek bağış. Kurumlar birbirini onaylayamaz. Tek yayın. |

Göçte boş kurulum, mevcut veri, geri dönüş ve kısıtları doğrula. Bellek içi testle veritabanı yarışının çözüldüğünü söyleme.

## ECC dayanakları

[postgres-patterns](https://github.com/affaan-m/ECC/blob/794513ac4b188d2bca645a9e44e258c89c8ba92e/skills/postgres-patterns/SKILL.md) · [dotnet-patterns](https://github.com/affaan-m/ECC/blob/794513ac4b188d2bca645a9e44e258c89c8ba92e/skills/dotnet-patterns/SKILL.md) · [tdd-workflow](https://github.com/affaan-m/ECC/blob/794513ac4b188d2bca645a9e44e258c89c8ba92e/skills/tdd-workflow/SKILL.md)
