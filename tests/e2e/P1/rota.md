# MoveFor · tarayıcı provası

Her denemeyi yeni örnekle başlat. Profil menüsünden hesap seç. Senaryolar için Ayarlar bölümünü aç. Üst çubukta, onaylarda, ayarlarda ve dönem referanslarında eski tanıtım etiketinin görünmediğini doğrula. Örnek yüklemek tarayıcıdaki MoveFor denemesini sıfırlar. Yalnızca kurgu veri gir. Telefon ayrı çalışır.

Depo kökünde PowerShell ile statik önizlemeyi başlat.

~~~powershell
docker run -d --name rota-design --rm -p 127.0.0.1:8091:80 -v "$($PWD.Path)/backend/Api/wwwroot:/usr/share/nginx/html:ro" nginx:1.30.9-alpine@sha256:83cc137be6094da4a311e2882a048eb15d463ff06250f4c05dd611d27468bdce
~~~

[STK](http://localhost:8091/?as=ngo-a), [firma](http://localhost:8091/?as=company-a) ve [katılımcı](http://localhost:8091/?as=user-ayse) aynı tarayıcı profilinde yerel veriyi paylaşır. Önizlemeyi `docker stop rota-design` ile durdur. Önceki sunuculu arayüz yalnız API ile çalışırken `/connected.html` yolunda kullanılabilir.

## Denemeler

- Masaüstünde yan menü, dar ekranda üst çubuk ve katılımcı ekranında MoveFor simgesini kontrol et.
- Katılımcı olarak Burdur etkinliğini başlat. İzin verildiğinde kilometrenin altında Çendik Plajı işaretlenir. Konum alınamazsa haritasız duraklatma, sürdürme ve bitirme çalışır. Konum sonuca veya tarayıcı deposuna girmez. Harita için internet, tarayıcı konumu için HTTPS veya localhost gerekir.

- İlk kullanımda Ayşe, Burdur’a katılır. Katılım 0 puan, Aktivite başlat içindeki saat simülasyonunu başlat, duraklat, sürdür ve bitir. 3 km 30 puan üretir. 31 puanı ve çift onayı engelle. Geri dönünce 30 puan kalmalı. Onayda tek bağış, katılımcıya 1.000 puan, kurum paneline 100 TL toplam ve 400 TL kalan bütçe görünmeli.
- STK kaydında etkinlik oluştur. Önizleme ve katılımcı keşfi aynı adı göstermeli. Kuzey Gıda’ya teklif gönder. Kuzey Gıda olarak reddet. Taahhüt değişmemeli.
- Sponsor bekliyor durumunda Anadolu Enerji 300 TL isteğe 250 TL taahhüt etsin. Ayşe 20 puan bağışlasın. Kalan 248 TL olmalı. İkinci kez karar verilememeli.
- Genel bakışta son bağış satırları görünmemeli. Ayrı Bağışlar sayfasını kontrol et. Firma dönemini kapatıp STK hesabıyla eksik tahsilatı işaretle. Tam teyitten önce sonuç açılmamalı. Yayından sonra katılımcı hesabında yalnızca kendi dönemine ait sonuç görünmeli.
- İki farklı STK ve firma arasında geçişte özel kayıtlar birbirine karışmamalı. Mert, Ayşe’nin geçmişini görmemeli.
- 320, 390, 768 ve 1440 px genişlikte taşma, klavye ile çalışma, odak ve kapatılan panelden geri dönüşü denetle. Sıfır bütçede sonsuz veya tanımsız değer görünmemeli.
