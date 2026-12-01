param([Parameter(Mandatory)][string]$Path)
$ErrorActionPreference = 'Stop'
$file = (Resolve-Path -LiteralPath $Path).Path
$word = New-Object -ComObject Word.Application
$word.Visible = $false
$word.DisplayAlerts = 0
$saved = $false
$document = $null
try {
    $document = $word.Documents.Open($file)
    for ($pass = 1; $pass -le 3; $pass++) {
        $document.Repaginate()
        foreach ($toc in $document.TablesOfContents) { $toc.Update() }
        foreach ($list in $document.TablesOfFigures) { $list.Update() }
        $null = $document.Fields.Update()
    }
    $document.Repaginate()
    $pages = $document.ComputeStatistics(2)
    $document.Save()
    $saved = $true
    "Updated and saved the three navigation fields. Pages: $pages"
} finally {
    try {
        if ($null -ne $document) {
            $document.Close(0)
        }
        $word.Quit()
    } catch {
        if (-not $saved -or $_.Exception.HResult -notin @(-2147023174, -2147023170)) { throw }
    } finally {
        if ($null -ne $document) {
            [void][Runtime.InteropServices.Marshal]::ReleaseComObject($document)
        }
        [void][Runtime.InteropServices.Marshal]::ReleaseComObject($word)
    }
}
