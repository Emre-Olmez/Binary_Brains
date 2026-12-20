---
name: bb-api
description: Binary Brains B görevlerinde HTTP v1, OpenAPI, .NET API uçları, Android tüketici uyumluluğu, hata modeli ve yeniden deneme sözleşmesi için kullan.
---

# HTTP sözleşmesi · B

Önce repo kökündeki AGENTS.md, Agent.md, prd.md ve roadmap.md ile ilgili görev kaydını oku. Çelişkide güncel proje sözleşmesini esas al.


Yazım alanı `contracts/http/`, `backend/`, `tests/api/`, `infra/api/`. Android tarafını A’ya devret.

1. `contracts/http/openapi.yaml` içinde tüketicinin ihtiyacını tanımla. Başarı, doğrulama hatası, yetkisiz nesne ve tekrar örneklerini önce yaz. Alanların birimini, UTC zamanını, zorunluluğunu, boş değer ve sürüm davranışını belirt. Saat JSON şemasını HTTP modeliyle özdeş sayma.
2. Yol, yöntem, durum ve hata gövdesini Agent.md ile karşılaştır. GET iş durumu değiştirmez. Kişisel yanıtlar no-store. Tekrarlanabilir yazmada anahtar kapsamı ve aynı anahtarın farklı içerikle kullanımı için davranışı sözleşmede tanımla. 429 beklemesini test et.
3. Mevcut sunucu yığınını doğrula. ASP.NET Core kullanılıyorsa uçta kimlik, veri doğrulama ve iptal aktarımını yönet. İş kuralını HTTP türlerinden ayır. Kurum ve kullanıcı yetkisini depolama işlemi öncesi sunucuda doğrula. Kişisel veriyi hataya veya loga koyma.
4. Örnekleri şemaya ve gerçek sunucu yanıtına karşı sınayıp Android tüketicisine etkisini bildir. Kırıcı değişimde geçiş planı ver. Sahte sunucu yalnızca bağımsız geliştirme kanıtıdır.

AC-04, AC-10, AC-12–16 arasından ilgili olanları gerçek istek ve olumsuz örnekle ilişkilendir. Defter eşzamanlılığında bb-ledger, hassas veri incelemesinde bb-privacy kullan.

## ECC dayanakları

[contract-first](https://github.com/affaan-m/ECC/blob/794513ac4b188d2bca645a9e44e258c89c8ba92e/skills/contract-first/SKILL.md) · [api-design](https://github.com/affaan-m/ECC/blob/794513ac4b188d2bca645a9e44e258c89c8ba92e/skills/api-design/SKILL.md) · [dotnet-patterns](https://github.com/affaan-m/ECC/blob/794513ac4b188d2bca645a9e44e258c89c8ba92e/skills/dotnet-patterns/SKILL.md)
