param(
    [ValidateSet('all','contracts','api')] [string] $Stage = 'all',
    [string] $ApiRoot, [string] $WatchRoot
)

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path "$PSScriptRoot/../../..").Path
function Get-SourceRoot([string] $Path) {
    if (!$Path) { return $root }
    return (Resolve-Path -LiteralPath $Path).Path
}
$api = Get-SourceRoot $ApiRoot
$watch = Get-SourceRoot $WatchRoot
$run = 'bb-p0-' + [guid]::NewGuid().ToString('N').Substring(0,12)

function Invoke-Container {
    & docker @args
    if ($LASTEXITCODE -ne 0) { throw "P0 Docker step failed ($LASTEXITCODE)" }
}

function Test-Deliveries {
    $image = "bb-watch:$run"
    $state = "$run-state"
    $volumes = @('-v', "${state}:/state", '-v', "${PSScriptRoot}:/check:ro",
        '-v', "$watch/contracts/watch:/watch:ro", '-v', "$api/contracts/http:/http:ro")
    Invoke-Container build -q -t $image -f "$watch/tools/watch-sim/Dockerfile" $watch
    Invoke-Container volume create $state
    try {
        Invoke-Container run --rm $image test
        Invoke-Container run --rm @volumes --entrypoint python $image /check/scenario.py contracts
        Invoke-Container run --rm @volumes $image enqueue
        # Each delivery starts in a fresh process. Deliberately drop the first ACK.
        foreach ($attempt in @('first','retry')) {
            $payload = Invoke-Container run --rm @volumes $image send
            $payload | docker run --rm -i @volumes --entrypoint python $image -c 'import pathlib,sys; pathlib.Path(sys.argv[1]).write_bytes(sys.stdin.buffer.read())' "/state/$attempt.json"
            if ($LASTEXITCODE) { throw 'Delivery export failed' }
        }
        Invoke-Container run --rm @volumes --entrypoint python $image /check/scenario.py deliveries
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
