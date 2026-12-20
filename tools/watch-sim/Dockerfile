FROM python:3.12.16-alpine3.25@sha256:3ed2b2d6f92e4b4fce1ae0ea0e6759f05799626387ec288962e947565ab7d3dc
ENV PYTHONDONTWRITEBYTECODE=1 PYTHONUTF8=1 PYTHONPATH=/workspace/tools/watch-sim:/workspace
WORKDIR /workspace
COPY tools/watch-sim/requirements.lock /tmp/requirements.lock
RUN python -m pip install --no-cache-dir --disable-pip-version-check --only-binary=:all: --no-deps -r /tmp/requirements.lock \
    && python -m pip check \
    && mkdir /state && chown 10001:10001 /state
COPY contracts/watch contracts/watch
COPY tools/watch-sim/*.py tools/watch-sim/
COPY tests/watch/*.py tests/watch/
USER 10001:10001
ENTRYPOINT ["python", "tools/watch-sim/cli.py"]
