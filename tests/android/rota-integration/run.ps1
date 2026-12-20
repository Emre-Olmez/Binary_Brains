# Run from the Android repository root after building both images and warming Gradle.
$ErrorActionPreference = 'Stop'
$server = docker run -d --rm --network none -e ASPNETCORE_ENVIRONMENT=Demo -e ASPNETCORE_HTTP_PORTS=8090 bb-demo-api:f140e37 dotnet Api/bin/Release/net10.0/Api.dll
if ($LASTEXITCODE -ne 0) { throw "Isolated server failed" }
if ($server -notmatch '^[a-f0-9]{64}$') { throw 'Missing container ID' }
try {
  docker run --rm --network "container:$server" --cpus 3 -e JAVA_TOOL_OPTIONS=-XX:ActiveProcessorCount=2 `
    -v "$($PWD.Path)/apps/android:/workspace/apps/android" `
    -v "$($PWD.Path)/tests/android:/workspace/tests/android:ro" `
    -v "$($PWD.Path)/tests/android/rota-integration:/workspace/tests/android/rota:ro" `
    -v "$($PWD.Path)/contracts:/workspace/contracts:ro" `
    -v bb-android_cache:/home/gradle/.gradle `
    -v bb-android_maven:/root/.m2 `
    -v bb-android_app-build:/workspace/apps/android/app/build `
    -v bb-android_work:/workspace/apps/android/.gradle `
    -v bb-rota-debug:/root/.android `
    bb-android-android --offline --no-daemon --console=plain :app:testDebugUnitTest --tests '*DemoFlowTest' --rerun
  if ($LASTEXITCODE) {throw "Integration failed"}
} finally {docker stop $server | Out-Null}
