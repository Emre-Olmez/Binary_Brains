# Binary Brains · KODROTA

Katılımcı telefonda veya Huawei saatte aktivite kaydeder, kazandığı puanı bir STK'ya bağışlar ve şirket ödemesinin sonucunu takip eder.

## İlk okuma

1. [Çalışma sözleşmesi](Agent.md) dalı, dosya sahipliğini ve doğrulama kurallarını açıklar.
2. [Ürün gereksinimleri](prd.md) iş kurallarını ve AC-01–AC-16 senaryolarını tanımlar. İlk kurulum için [P0 teknoloji matrisini](prd.md#p0-teknoloji-matrisi) kullan.
3. [Teslim planı](roadmap.md) görev sahibini, önkoşulları ve her fazda beklenen kanıtı gösterir.
4. [Sürüm kararının gerekçesi](docs/adr/P0-X-teknoloji-surumleri.md) sağlayıcı kaynaklarını, uyumluluk sınırlarını ve geri alma yolunu içerir.

## Depoda ne çalışır?

Belge araçları Git ve Python 3.10+ ile depo kökünden çalışır.

~~~sh
python tools/docs.py check
python -B -m unittest discover -s tools -p test_docs.py
~~~

Android, API ve saat projeleri P0 teslimleridir. İlgili dizin ve derleme dosyaları oluşana kadar bu kontroller yalnızca belgeleri ve belge araçlarını sınar.
