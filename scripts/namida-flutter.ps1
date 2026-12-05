param(
    [Parameter(ValueFromRemainingArguments = $true)]
    [string[]] $FlutterArguments
)
$ErrorActionPreference = 'Stop'
$workspaceRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$namidaRoot = Join-Path $workspaceRoot 'integrations\namida'
$flutterExecutable = Join-Path $workspaceRoot 'tmp\namida-integration\flutter\bin\flutter.bat'
if (-not (Test-Path -LiteralPath $flutterExecutable)) {
    throw 'The pinned Flutter SDK is missing from tmp/namida-integration/flutter.'
}
if (-not (Test-Path -LiteralPath (Join-Path $namidaRoot 'pubspec.yaml'))) {
    throw 'The Namida integration source is missing.'
}
$env:PUB_CACHE = Join-Path $workspaceRoot 'tmp\namida-integration\pub-cache'
$env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-21.0.12.8-hotspot'
# Flutter prefers Android Studio's bundled Java. Select the Gradle daemon JVM
# explicitly for this process without changing the user's global Flutter setup.
$env:GRADLE_OPTS = "$env:GRADLE_OPTS -Dorg.gradle.java.home=`"$env:JAVA_HOME`""
$env:ANDROID_HOME = 'C:\Users\periy\AppData\Local\Android\Sdk'
$env:CI = 'true'
$env:FLUTTER_SUPPRESS_ANALYTICS = 'true'
$env:GIT_TERMINAL_PROMPT = '0'
$env:GIT_CONFIG_COUNT = '1'
$env:GIT_CONFIG_KEY_0 = 'core.longpaths'
$env:GIT_CONFIG_VALUE_0 = 'true'
Push-Location -LiteralPath $namidaRoot
try {
    if ($FlutterArguments.Count -gt 0 -and $FlutterArguments[0] -eq 'dart') {
        $dartExecutable = Join-Path $workspaceRoot 'tmp\namida-integration\flutter\bin\cache\dart-sdk\bin\dart.exe'
        $dartArguments = @($FlutterArguments | Select-Object -Skip 1)
        & $dartExecutable @dartArguments
    } else {
        & $flutterExecutable @FlutterArguments
    }
    $flutterExitCode = $LASTEXITCODE
} finally {
    Pop-Location
}
exit $flutterExitCode
