param([switch] $Emulator, [string] $Task = ':app:assembleDebug')
$ErrorActionPreference = 'Stop'
$workspaceRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-21.0.12.8-hotspot'
$env:ANDROID_HOME = 'C:\Users\periy\AppData\Local\Android\Sdk'
$env:FLUTTER_ROOT = Join-Path $workspaceRoot 'tmp\namida-integration\flutter'
$env:PUB_CACHE = Join-Path $workspaceRoot 'tmp\namida-integration\pub-cache'
$env:CI = 'true'
$env:FLUTTER_SUPPRESS_ANALYTICS = 'true'
$env:GIT_CONFIG_COUNT = '1'
$env:GIT_CONFIG_KEY_0 = 'core.longpaths'
$env:GIT_CONFIG_VALUE_0 = 'true'
$arguments = @('-p', $workspaceRoot, $Task, '-Pnamida=true', '--no-configuration-cache', '--no-parallel', '--max-workers=4', '--info')
if ($Emulator) {
    $arguments += @('-PnamidaPreview=true', '-Ptarget-platform=android-x64')
} else {
    $arguments += '-Ptarget-platform=android-arm64'
}
& (Join-Path $workspaceRoot 'integrations\namida\android\gradlew.bat') @arguments
$buildExitCode = $LASTEXITCODE
if ($buildExitCode -eq 0 -and $Task -in @(':app:assembleDebug', ':app:assembleFast')) {
    $buildType = if ($Task -eq ':app:assembleFast') { 'fast' } else { 'debug' }
    $targetAbi = if ($Emulator) { 'x86_64' } else { 'arm64-v8a' }
    $targetTriple = if ($Emulator) { 'x86_64-linux-android' } else { 'aarch64-linux-android' }
    $ndkRoot = Join-Path $env:ANDROID_HOME 'ndk\28.2.13676358\toolchains\llvm\prebuilt\windows-x86_64'
    $readElf = Join-Path $ndkRoot 'bin\llvm-readelf.exe'
    $expectedRuntime = Join-Path $ndkRoot "sysroot\usr\lib\$targetTriple\libc++_shared.so"
    $inspectionDirectory = Join-Path $workspaceRoot "tmp\namida-integration\runtime-check\$targetAbi"
    New-Item -ItemType Directory -Force -Path $inspectionDirectory | Out-Null
    $actualRuntime = Join-Path $inspectionDirectory 'libc++_shared.so'
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $archive = [System.IO.Compression.ZipFile]::OpenRead((Join-Path $workspaceRoot "app\build\outputs\apk\$buildType\app-$buildType.apk"))
    try {
        $entry = $archive.GetEntry("lib/$targetAbi/libc++_shared.so")
        if (-not $entry) { throw 'The embedded APK is missing its C++ runtime.' }
        [System.IO.Compression.ZipFileExtensions]::ExtractToFile($entry, $actualRuntime, $true)
    } finally { $archive.Dispose() }
    $expectedId = (& $readElf --notes $expectedRuntime | Select-String 'Build ID:').Line.Trim()
    $actualId = (& $readElf --notes $actualRuntime | Select-String 'Build ID:').Line.Trim()
    if (-not $expectedId -or $expectedId -ne $actualId) { throw 'The packaged C++ runtime is not the selected NDK 28 runtime.' }
    Write-Output "Verified the packaged $targetAbi C++ runtime."
}
exit $buildExitCode
