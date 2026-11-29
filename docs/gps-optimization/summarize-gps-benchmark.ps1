param([Parameter(Mandatory)][string]$Directory)

$ErrorActionPreference = 'Stop'
$rows = @(Get-ChildItem -LiteralPath $Directory -Filter '*.csv' | ForEach-Object {
    Import-Csv -LiteralPath $_.FullName | Where-Object { $_.warmup -eq 'false' }
})
if ($rows.Count -eq 0) { throw "No measured GPS samples in $Directory" }

function Percentile([double[]]$Sorted, [double]$P) {
    $Sorted[[Math]::Ceiling($P * $Sorted.Count) - 1]
}
$metrics = @(
    'queue_wait_ns', 'receive_to_append_ns', 'insert_ns', 'append_ns',
    'receive_to_store_ns', 'receive_to_trace_ns', 'receive_to_draw_traversal_ns'
)
foreach ($case in ($rows | Group-Object variant,interval_ms,route_points,mode)) {
    foreach ($metric in $metrics) {
        $values = @($case.Group | ForEach-Object { if ($_.$metric) { [double]$_.$metric / 1e6 } } | Sort-Object)
        if ($values.Count -eq 0) { continue }
        $runs = @($case.Group | Group-Object run)
        $runP50 = @($runs | ForEach-Object {
            $samples = @($_.Group | ForEach-Object { if ($_.$metric) { [double]$_.$metric / 1e6 } } | Sort-Object)
            if ($samples.Count) { Percentile $samples 0.50 }
        } | Sort-Object)
        $example = $case.Group[0]
        [pscustomobject]@{
            Variant = $example.variant
            IntervalMs = [int]$example.interval_ms
            RoutePoints = [int]$example.route_points
            Mode = $example.mode
            Measure = $metric
            Runs = $runs.Count
            Samples = $values.Count
            P50Ms = [math]::Round((Percentile $values 0.5), 3)
            P95Ms = [math]::Round((Percentile $values 0.95), 3)
            P99Ms = if ($values.Count -ge 100) { [math]::Round((Percentile $values 0.99), 3) } else { $null }
            MinRunP50Ms = [math]::Round($runP50[0], 3)
            MaxRunP50Ms = [math]::Round($runP50[-1], 3)
        }
    }
}
