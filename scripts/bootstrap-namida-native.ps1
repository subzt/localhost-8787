param()
$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$artifactDirectory = Join-Path $projectRoot 'integrations/namida/android/app/repo/com/local/ffmpeg-kit/full_binary/6.0-2'
$artifactPath = Join-Path $artifactDirectory 'full_binary-6.0-2.aar'
$artifactUrl = 'https://repo.maven.apache.org/maven2/com/mrljdx/ffmpeg-kit-full/6.0/ffmpeg-kit-full-6.0.aar'
$expectedSha256 = '581FD0FA160BF66E31947CB51D2FE14F0A200512F882730BF655ED0BC0DD9923'
New-Item -ItemType Directory -Path $artifactDirectory -Force | Out-Null
if (-not (Test-Path -LiteralPath $artifactPath)) {
    Invoke-WebRequest -Uri $artifactUrl -OutFile $artifactPath
}
if ((Get-FileHash -LiteralPath $artifactPath -Algorithm SHA256).Hash -ne $expectedSha256) {
    throw 'The FFmpeg binary checksum does not match the pinned public artifact.'
}
# Preserve the coordinate expected by the public Namida Flutter wrapper. The
# binary is unmodified. The Flutter wrapper already bundles both smart-exception
# jars, so this local coordinate must not add a second copy from Maven Central.
$pom = @'
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <groupId>com.local.ffmpeg-kit</groupId><artifactId>full_binary</artifactId><version>6.0-2</version><packaging>aar</packaging>
  <name>Local coordinate for unmodified com.mrljdx:ffmpeg-kit-full:6.0</name>
  <url>https://github.com/mrljdx/ffmpeg-kit</url>
  <licenses><license><name>LGPL-3.0</name><url>https://www.gnu.org/licenses/lgpl-3.0.txt</url></license></licenses>
</project>
'@
[System.IO.File]::WriteAllText((Join-Path $artifactDirectory 'full_binary-6.0-2.pom'), $pom)
Write-Output 'Verified the pinned public FFmpeg binary and prepared its local Maven coordinate.'
