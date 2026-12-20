param(
    [ValidateSet('all','contracts','android','api')] [string] $Stage = 'all',
    [string] $ApiRoot, [string] $WatchRoot, [string] $AndroidRoot
)

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path "$PSScriptRoot/../../..").Path
function Get-SourceRoot([string] $Path) {
    if (!$Path) { return $root }
    return (Resolve-Path -LiteralPath $Path).Path
}
$api = Get-SourceRoot $ApiRoot
$watch = Get-SourceRoot $WatchRoot
$android = Get-SourceRoot $AndroidRoot
$phoneCompose = "$android/apps/android/compose.yaml"
if ($Stage -in 'all','android' -and !(Test-Path -LiteralPath $phoneCompose)) {
    throw "Android project not found in $android. Set -AndroidRoot."
}
$run = 'bb-p0-' + [guid]::NewGuid().ToString('N').Substring(0,12)

function Invoke-Container {
    & docker @args
    if ($LASTEXITCODE -ne 0) { throw "P0 Docker step failed ($LASTEXITCODE)" }
}

function Test-Phone([string] $image, [string] $state, [string[]] $volumes) {
    # The Android project keeps its own Gradle caches. Only /p0 belongs to this run.
    $compose = @('compose', '-f', $phoneCompose)
    Invoke-Container @compose build --quiet android
    # --rerun prevents a cached result. The report shows which tests really ran.
    Invoke-Container @compose run --rm -T -v "${state}:/p0" --entrypoint sh android -c 'sh ./gradlew --no-daemon --console plain :app:testDebugUnitTest --rerun --tests dev.binarybrains.InboxTest && cp app/build/test-results/testDebugUnitTest/TEST-dev.binarybrains.InboxTest.xml /p0/phone.xml'
    Invoke-Container run --rm @volumes --entrypoint python $image /check/scenario.py ack
    # Return the phone's own ACK. The simulator must stop retrying afterwards.
    Invoke-Container run --rm @volumes --entrypoint sh $image -c 'cd /workspace && sim=tools/watch-sim/cli.py && python $sim status > /state/before.json && python $sim ack /state/stored.json && python $sim status > /state/after.json && python $sim send > /state/extra.json'
    Invoke-Container run --rm @volumes --entrypoint python $image /check/scenario.py closed
}

function Test-Deliveries {
    $image = "bb-watch:$run"
    $state = "$run-state"
    $volumes = @('-v', "${state}:/state", '-v', "${PSScriptRoot}:/check:ro",
        '-v', "$watch/contracts/watch:/watch:ro", '-v', "$api/contracts/http:/http:ro")
    Invoke-Container build -q -t $image -f "$watch/tools/watch-sim/Dockerfile" $watch
    Invoke-Container volume create $state
    try {
        if ($Stage -ne 'android') {
            Invoke-Container run --rm $image test
            Invoke-Container run --rm @volumes --entrypoint python $image /check/scenario.py contracts
        }
        Invoke-Container run --rm @volumes $image enqueue
        # Each delivery starts in a fresh process. Deliberately drop the first ACK.
        foreach ($attempt in @('first','retry')) {
            # Write inside the container. Windows PowerShell 5.1 can prepend a BOM to piped JSON.
            Invoke-Container run --rm @volumes --entrypoint sh $image -c 'python tools/watch-sim/cli.py send > /state/$1.json' sh $attempt
        }
        Invoke-Container run --rm @volumes --entrypoint python $image /check/scenario.py deliveries
        if ($Stage -ne 'contracts') { Test-Phone $image $state $volumes }
    } finally {
        Invoke-Container volume rm $state
        Invoke-Container image rm $image
    }
}

function Test-ApiSetup {
    # One unique project per run. Never attach existing database or credential volumes.
    $compose = @('compose', '-p', $run, '-f', "$api/compose.yaml", '-f', "$api/infra/api/compose.yaml")
    $probe = @('run','--rm','--no-deps','-v',"${PSScriptRoot}:/check:ro",
               '--entrypoint','python','smoke','/check/access.py')
    $previousPort = $env:BB_LOG_PORT
    try {
        $env:BB_LOG_PORT = '0'
        Invoke-Container @compose config --quiet
        Invoke-Container @compose build --quiet api smoke
        Invoke-Container @compose up -d --wait --wait-timeout 120 db log-ui log-gateway
        Invoke-Container @compose run --rm smoke
        Invoke-Container @compose up -d --wait --wait-timeout 120 api
        Invoke-Container @compose run --rm api-migrate
        Invoke-Container @compose run --rm --no-deps api-tests
        Invoke-Container @compose @probe
        Invoke-Container @compose stop log-gateway
        Invoke-Container @compose run --rm --no-deps -e EXPECT_LOG_OUTAGE=1 api-tests
        Invoke-Container @compose @probe --outage
        Invoke-Container @compose up -d --wait --wait-timeout 60 log-gateway
        Invoke-Container @compose @probe
    } finally {
        try {
            Invoke-Container @compose down --volumes
            foreach ($tag in @("${run}-api:p0", "${run}-smoke:latest")) {
                if (Invoke-Container image ls --quiet $tag) {
                    Invoke-Container image rm $tag
                }
            }
        } finally {
            $env:BB_LOG_PORT = $previousPort
        }
    }
}

if ($Stage -ne 'api') { Test-Deliveries }
if ($Stage -in 'all','api') { Test-ApiSetup }
