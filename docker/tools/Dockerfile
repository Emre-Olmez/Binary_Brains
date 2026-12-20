FROM python:3.12.16-alpine3.25@sha256:3ed2b2d6f92e4b4fce1ae0ea0e6759f05799626387ec288962e947565ab7d3dc
RUN apk add --no-cache git=2.56.1-r0 postgresql18-client=18.7-r1
ENV PYTHONDONTWRITEBYTECODE=1 PYTHONUTF8=1
WORKDIR /workspace
COPY docs.sh /usr/local/bin/docs.sh
