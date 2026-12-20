---
name: bb-android
description: Binary Brains A görevlerinde Android ekranları, Compose durum yönetimi, çevrimdışı Room kuyruğu ve saatten telefona kalıcı kayıt için kullan.
---

# Android · A

Önce repo kökündeki AGENTS.md, Agent.md, prd.md ve roadmap.md ile ilgili görev kaydını oku. Çelişkide güncel proje sözleşmesini esas al.


Yazım alanı `apps/android/`, `tests/android/`. HTTP ve saat şemalarını tüket. Eksik sözleşme için roadmap ortak örneğini geçici test girdisi diye işaretle. Sağlayıcı şemasını A içinde yeniden tanımlama.

1. Seçili Android yığınını derleme dosyalarından teyit et. Kotlin/Compose kullanılıyorsa ekranda salt okunur durum ve olayları ayır. ViewModel yaşam döngüsüne bağlı akışları yönetir. Depolama, saat ve ağ adaptörlerini ayrı test et. İptali hata olarak yutma.
2. Saat özetini hesap, oturum ve revizyon bağlamında kalıcı kuyruğa yaz. Kayıt başarılı olmadan ACK verme. Aynı özet yeniden gelirse yeni satır açmadan ACK döndür. Bekleyen, eşitlenen ve incelemede olan durumları ayır. Tekrar deneme kimliğini süreç kapanınca da koru. Kullanıcı değişince önceki hesabın kuyruğunu yeni hesapla gönderme.
3. Günlük ekranda elle giriş yok. İki etkinlik türünde elle girişin kaynağını göster. Aktif etkinlikte hedef ve seri donar. Serbest ve STK’ya ayrılan puanları ayır. Bağış çevrimiçi ve açık onaylıdır. Çevrimdışıyken başarılı göstermeden açıklama sun.
4. Ekran okuyucu etiketi, büyük yazı, bağlantı kaybı, boş veri ve izin reddini dene. Onay ekranında reklam gösterme.

AC-02, AC-04–07, AC-10–11, AC-13, AC-15 için ilgili testleri seç. Özellikle kayıt öncesi çökme, ACK sonrası süreç ölümü, aynı özeti iki kez alma ve hesap değişimi. Mevcut Gradle wrapper ile ilgili derleme, lint ve birim testlerinin sonucunu bildir.

## ECC dayanakları

[android-clean-architecture](https://github.com/affaan-m/ECC/blob/794513ac4b188d2bca645a9e44e258c89c8ba92e/skills/android-clean-architecture/SKILL.md) · [kotlin-coroutines-flows](https://github.com/affaan-m/ECC/blob/794513ac4b188d2bca645a9e44e258c89c8ba92e/skills/kotlin-coroutines-flows/SKILL.md) · [compose-multiplatform-patterns](https://github.com/affaan-m/ECC/blob/794513ac4b188d2bca645a9e44e258c89c8ba92e/skills/compose-multiplatform-patterns/SKILL.md)
