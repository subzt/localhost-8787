$script:NamidaPreviewAdb = 'C:\Users\periy\AppData\Local\Android\Sdk\platform-tools\adb.exe'
$script:NamidaPreviewDirectory = Join-Path (Resolve-Path (Join-Path $PSScriptRoot '..')).Path 'tmp\namida-integration\native-preview'
New-Item -ItemType Directory -Force -Path $script:NamidaPreviewDirectory | Out-Null

function Get-NamidaPreviewState {
    for ($attempt = 0; $attempt -lt 4; $attempt++) {
        $remote = '/data/local/tmp/namida-' + [guid]::NewGuid().ToString('N') + '.xml'
        $output = & $script:NamidaPreviewAdb -s emulator-5580 shell uiautomator dump $remote 2>&1
        if ($LASTEXITCODE -eq 0 -and ($output -join "`n") -match 'UI hierchary dumped') {
            $local = Join-Path $script:NamidaPreviewDirectory 'current.xml'
            & $script:NamidaPreviewAdb -s emulator-5580 pull $remote $local 2>&1 | Out-Null
            if ($LASTEXITCODE -eq 0) {
                [xml]$tree = Get-Content -Raw -LiteralPath $local
                return @($tree.SelectNodes('//node'))
            }
        }
        Start-Sleep -Milliseconds 700
    }
    throw 'Fresh native accessibility data is unavailable; refusing stale coordinates.'
}

function Invoke-NamidaPreviewTap([string] $Pattern) {
    $nodes = Get-NamidaPreviewState
    $node = $nodes | Where-Object { (($_.text + "`n" + $_.'content-desc').Trim()) -match $Pattern } | Select-Object -First 1
    if (-not $node) { throw "Native control is not visible: $Pattern" }
    $bounds = [regex]::Matches($node.bounds, '\d+') | ForEach-Object { [int]$_.Value }
    $x = [int](($bounds[0] + $bounds[2]) / 2)
    $y = [int](($bounds[1] + $bounds[3]) / 2)
    & $script:NamidaPreviewAdb -s emulator-5580 shell input tap $x $y
}

function Save-NamidaPreviewCapture([string] $Name) {
    $null = Get-NamidaPreviewState
    Copy-Item -LiteralPath (Join-Path $script:NamidaPreviewDirectory 'current.xml') -Destination (Join-Path $script:NamidaPreviewDirectory "$Name.xml")
    & $script:NamidaPreviewAdb -s emulator-5580 shell screencap -p /data/local/tmp/namida-preview-capture.png
    & $script:NamidaPreviewAdb -s emulator-5580 pull /data/local/tmp/namida-preview-capture.png (Join-Path $script:NamidaPreviewDirectory "$Name.png") 2>&1 | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'Native screenshot transfer failed' }
}
