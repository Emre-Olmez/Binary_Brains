FROM python:3.12.16-alpine3.25@sha256:3ed2b2d6f92e4b4fce1ae0ea0e6759f05799626387ec288962e947565ab7d3dc AS sdk
COPY sdk.py .
RUN python sdk.py
RUN \
    echo '840b23e827f96e64aea4c89a1194aac3dc5f6bad37edb231c5c795d890330e8d  /tmp/platform-37.0_r02.zip' | sha256sum -c - && \
    echo '5d9ac77fb6ff43d9da518a337b4fcf8f9097113df531d99ccefe80ef7ce8250b  /tmp/build-tools_r36_linux.zip' | sha256sum -c -
ADD --checksum=sha256:214548146cadb2ca3508143d8a1d4be4c59de5bb837253e3ede89ed74cf450d1 \
    https://dl.google.com/android/repository/platform-tools_r37.0.3-linux.zip /tmp/adb.zip
RUN unzip -q /tmp/adb.zip -d /opt/sdk

FROM eclipse-temurin:21-jdk-jammy@sha256:22f88be5b263ffcbe2e2d70eeea13478a6010736146194f0bfb7f68d91d5bbf1 AS test-jdk
FROM gradle:9.7.0-jdk17@sha256:ed84839d5ce787a3b78a0599a3de454e9adaafc591ef236988be680885f049fa
ENV ANDROID_HOME=/opt/sdk GRADLE_USER_HOME=/home/gradle/.gradle
COPY --from=sdk /opt/sdk /opt/sdk
COPY --from=test-jdk /opt/java/openjdk /opt/test-jdk
COPY platform.xml /opt/sdk/platforms/android-37.0/package.xml
ENV PATH=/opt/sdk/platform-tools:$PATH
WORKDIR /workspace/apps/android
ENTRYPOINT ["sh", "./gradlew"]
