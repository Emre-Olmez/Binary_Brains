#!/bin/sh
# Robolectric 4.18.1 instrumented API 24 and 37 jars from Maven Central.
set -eu
cache=/root/.m2/repository/org/robolectric/android-all-instrumented
mkdir -p "$cache"

fetch() {
  version=$1
  digest=$2
  name=android-all-instrumented-$version.jar
  target=$cache/$version/$name
  mkdir -p "$cache/$version"
  if ! printf '%s  %s\n' "$digest" "$target" | sha512sum --check --status; then
    curl -fsSL --retry 4 -o "$target.tmp" "https://repo.maven.apache.org/maven2/org/robolectric/android-all-instrumented/$version/$name"
    printf '%s  %s\n' "$digest" "$target.tmp" | sha512sum --check
    mv "$target.tmp" "$target"
  fi
  ln -sf "$target" "$cache/$name"
}

fetch 7.0.0_r1-robolectric-r1-i7 0776aacfdcc10a0f11485b22016c04162697506b4c5b30678ca224cafc2550c1f4c0ab36a57f1ed899b1df02d5d8ee7d9130608dcf52173becd879a5689ad9a9
fetch 17-robolectric-16653203-i7 4f3f5dfe017d905949e5c1c1efaf77e9207032d156178a390f8e9f5079a82165b10368fcabd0ffef8b8960a50d1acbd442da10b43fa0564b9cff469308ce4ace
