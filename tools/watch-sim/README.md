# Simülatör · sözleşme doğrulaması

Depo kökünde yalnız Docker kullan. Çalışma dizini `/workspace`. İmajın yapım bağlamı `Dockerfile.dockerignore` ile saat şemaları, kodu ve testleriyle sınırlıdır.

~~~sh
docker build -f tools/watch-sim/Dockerfile -t bb-watch:p0 .
docker run --rm --network none --entrypoint python bb-watch:p0 --version
docker run --rm --network none --entrypoint python bb-watch:p0 -m pip show jsonschema
docker run --rm --network none bb-watch:p0 test
~~~

[Şemalar](../../contracts/watch/README.md) ve örnekler `Draft202012Validator.check_schema` ve `validate` ile sınanır. `requirements.lock` doğrudan ve dolaylı paketleri içerir. Güncellemede imajı yeniden derle, `pip check` sonucunu ve tüm sürümleri kontrol et. [Cihaz kanıtları](../../apps/watch/README.md) ayrı tutulur.
