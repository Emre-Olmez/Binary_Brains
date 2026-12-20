#!/bin/sh
set -eu
cd /workspace/apps/android
./gradlew --version > /tmp/gradle-version.txt
grep -F 'Gradle 9.7.0' /tmp/gradle-version.txt
grep -E 'Launcher JVM: +17\.' /tmp/gradle-version.txt
./gradlew --no-daemon --console plain buildEnvironment :app:buildEnvironment \
  :app:dependencies --configuration debugRuntimeClasspath > /tmp/versions.txt
if grep -F ' FAILED' /tmp/versions.txt; then exit 1; fi

# A dependency report can show a requested version and a different selected version.
check_selected() {
  awk -v coordinate="$1:" -v version="$2" '
    {
      start = index($0, coordinate)
      if (!start) next
      split(substr($0, start + length(coordinate)), fields, " ")
      selected = fields[2] == "->" ? fields[3] : fields[1]
      if (selected == version || selected == coordinate version) {
        print $0
        found = 1
        exit
      }
    }
    END {
      if (!found) {
        print "Unresolved: " coordinate version > "/dev/stderr"
        exit 1
      }
    }
  ' /tmp/versions.txt
}

check_selected com.android.tools.build:gradle 9.2.1
check_selected org.jetbrains.kotlin:kotlin-gradle-plugin 2.4.21
check_selected org.jetbrains.kotlin:compose-compiler-gradle-plugin 2.4.21
check_selected com.google.devtools.ksp:symbol-processing-gradle-plugin 2.3.16
check_selected androidx.compose:compose-bom 2026.09.00
check_selected androidx.activity:activity-compose 1.13.1
check_selected androidx.lifecycle:lifecycle-runtime-compose 2.11.1
check_selected androidx.lifecycle:lifecycle-viewmodel-compose 2.11.1
check_selected androidx.room:room-runtime 2.8.5
check_selected androidx.work:work-runtime 2.12.0
test -s app/gradle.lockfile
