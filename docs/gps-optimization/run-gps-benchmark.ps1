param(
    [Parameter(Mandatory)][string]$Device,
    [ValidateSet('Compare', 'Frequency', 'Long')][string]$Mode = 'Compare',
    [ValidateRange(1, 10)][int]$Repeats = 3,
    [ValidateRange(8, 24)][int]$Points = 8,
    [ValidateSet(600, 1200, 2400)][int[]]$RoutePoints = @(600, 1200, 2400),
    [ValidateSet(30, 60)][int]$Minutes = 30,
    [switch]$SkipInstall,
    [string]$Adb = 'adb',
    [string]$Output = ''
)

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
if (-not $Output) {
    $Output = Join-Path $root ("app/build/gps-research/{0}-{1}" -f $Mode, (Get-Date -Format 'yyyyMMdd-HHmmss'))
}
$null = New-Item -ItemType Directory -Force -Path $Output
$target = 'com.example.runtracker'
$runToken = [Guid]::NewGuid().ToString('N').Substring(0, 8)

function Invoke-Adb {
    & $Adb -s $Device @args
    if ($LASTEXITCODE -ne 0) { throw "ADB failed for $Device" }
}
if (-not $SkipInstall) {
    Invoke-Adb install -r (Join-Path $root 'app/build/outputs/apk/debug/app-debug.apk')
    Invoke-Adb install -r (Join-Path $root 'app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk')
}
Invoke-Adb shell getprop ro.build.version.sdk | Set-Content (Join-Path $Output 'device-api.txt')
Invoke-Adb shell wm size | Add-Content (Join-Path $Output 'device-api.txt')
Invoke-Adb logcat -g | Add-Content (Join-Path $Output 'device-api.txt')

function Run-Gps([string]$Method, [string]$Variant, [int]$Interval, [int]$PointCount, [int]$Repeat) {
    $run = "${runToken}_${Method}_${Variant}_${Interval}_${Repeat}"
    # Keep the tag short so the test can embed it safely in CSV.
    $id = $run.Replace('mapWith','m').Replace('screenOffWithoutLiveTrace','off').Replace('Points','p')
    $instrumentLog = Join-Path $Output "$id.instrumentation.txt"
    Invoke-Adb shell am instrument -w -r -e class "$target.GpsPipelineBenchmarkTest#$Method" -e gpsVariant $Variant -e gpsIntervalMs $Interval -e gpsPoints $PointCount -e gpsRun $id "$target.test/$target.RunTrackerTestRunner" | Tee-Object -FilePath $instrumentLog
    if (-not (Select-String -LiteralPath $instrumentLog -Pattern '^OK \(1 test\)' -Quiet)) { throw "Instrumentation failed for $id" }

    $log = @(Invoke-Adb logcat -d -v raw -s 'GpsBenchmark:I' 'GpsBenchmarkSamples:I')
    $summary = @($log | Where-Object { $_.StartsWith("run=$id ") })
    $rows = @($log | Where-Object { $_.StartsWith("$id,") })
    $header = $log | Where-Object { $_.StartsWith('run,variant,') } | Select-Object -Last 1
    if ($summary.Count -ne 1 -or $rows.Count -ne $PointCount -or -not $header) {
        throw "Incomplete benchmark output for $id"
    }
    $summary | Tee-Object -Append -FilePath (Join-Path $Output 'summary.txt')
    @($header) + $rows | Set-Content -Encoding utf8 -LiteralPath (Join-Path $Output "$id.csv")
    if ($Mode -eq 'Long') {
        $resources = @(Invoke-Adb logcat -d -v raw -s 'GpsBenchmarkResources:I' |
            Where-Object { $_.StartsWith("$id,") })
        if ($resources.Count -lt 2) { throw "Incomplete resource samples for $id" }
        @('run,elapsed_ms,cpu_ms,pss_kib') + $resources |
            Set-Content -Encoding utf8 -LiteralPath (Join-Path $Output "$id.resources.csv")
    }
}

switch ($Mode) {
    Compare {
        for ($repeat = 1; $repeat -le $Repeats; $repeat++) {
            foreach ($size in $RoutePoints) {
                $method = "mapWith${size}Points"
                $variants = if ($repeat % 2 -eq 1) { @('legacy','projected') } else { @('projected','legacy') }
                foreach ($variant in $variants) { Run-Gps $method $variant 3000 $Points $repeat }
            }
        }
    }
    Frequency {
        for ($repeat = 1; $repeat -le $Repeats; $repeat++) {
            $intervals = if ($repeat % 2 -eq 1) { @(3000,1000) } else { @(1000,3000) }
            foreach ($interval in $intervals) { Run-Gps 'mapWith1200Points' 'projected' $interval $Points $repeat }
        }
    }
    Long {
        Run-Gps 'screenOffWithoutLiveTrace' 'projected' 3000 ($Minutes * 20 + 1) 1
    }
}
