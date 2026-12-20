## Görev

- Görev kimliği, dal ve sorumlu alan
- Hedef dal ve önce birleşmesi gereken PR'lar
- FR / AC kimlikleri ve görev kaydı bağlantısı

## Davranış ve kanıt

- Değişen davranış ve gerekçe
- Çalışan testler, komutlar ve sonuçları
- Çalıştırılamayan kontroller ve kalan risk
- Sözleşme, veri geçişi ve geri alma adımları

## İnceleme

- [ ] Alan sahibi ve sözleşme tüketicisi değişikliği gördü.
- [ ] PRD, roadmap ve Agent etkisi değerlendirildi, görev kaydı ile üç çıktı güncellendi.
- [ ] `docker compose run --rm docs check --base develop` ve ilgili testler geçti.
- [ ] Altyapı değiştiyse `docker compose run --rm smoke` geçti. Faz kapanıyorsa adım kanıtları ve `docs gate` çıktısı eklendi.
- [ ] Kişisel veri ve sır yok. Demo ile gerçek cihaz kanıtları ayrıldı.
- [ ] Yetki, tekrar deneme, eşzamanlılık ve hata yolları incelendi.
