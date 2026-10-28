#Requires -Version 7.0
param([switch]$Build)
$ErrorActionPreference = 'Stop'
$taskRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
Push-Location -LiteralPath $taskRoot
try {
    if ($Build) {
        & .\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assemblePreview --no-daemon --console=plain
        if ($LASTEXITCODE -ne 0) { throw 'Build/checks failed. No new package was made.' }
    }
    $apk = Join-Path $taskRoot 'app\build\outputs\apk\preview\app-preview.apk'
    if (!(Test-Path -LiteralPath $apk)) { throw 'Build :app:assemblePreview before packaging.' }
    $buildSource = Get-Content -LiteralPath (Join-Path $taskRoot 'app\build.gradle.kts') -Raw
    $version = [regex]::Match($buildSource, 'versionName\s*=\s*"([^"]+)"').Groups[1].Value
    $versionCode = [regex]::Match($buildSource, 'versionCode\s*=\s*(\d+)').Groups[1].Value
    if (!$version -or !$versionCode) { throw 'Could not read versionName and versionCode.' }
    $metadataPath = Join-Path (Split-Path -Parent $apk) 'output-metadata.json'
    if (!(Test-Path -LiteralPath $metadataPath)) { throw 'APK metadata is missing. Rebuild :app:assemblePreview before packaging.' }
    $metadata = Get-Content -LiteralPath $metadataPath -Raw | ConvertFrom-Json
    $apkElements = @($metadata.elements | Where-Object { $_.outputFile -ceq [IO.Path]::GetFileName($apk) })
    if ($apkElements.Count -ne 1 -or $apkElements[0].versionName -cne $version -or
        [string]$apkElements[0].versionCode -cne $versionCode) {
        throw 'Preview APK metadata does not match source versionName/versionCode. Rebuild :app:assemblePreview before packaging.'
    }
    $output = Join-Path $taskRoot 'dist'
    New-Item -ItemType Directory -Force -Path $output | Out-Null
    $apkOutput = Join-Path $output "Still-$version-preview.apk"
    Copy-Item -LiteralPath $apk -Destination $apkOutput
    Add-Type -AssemblyName System.IO.Compression
    $sourceOutput = Join-Path $output "Still-$version-source.zip"
    $stream = [IO.File]::Open($sourceOutput, [IO.FileMode]::Create)
    $archive = [IO.Compression.ZipArchive]::new($stream, [IO.Compression.ZipArchiveMode]::Create)
    try {
        Get-ChildItem -LiteralPath $taskRoot -Recurse -File -Force | ForEach-Object {
            $relative = [IO.Path]::GetRelativePath($taskRoot, $_.FullName).Replace('\', '/')
            if ($relative -match '(^|/)(build|dist|\.gradle|\.kotlin|\.idea|\.git)/' -or
                $relative -match '(^|/)(local\.properties|keystore\.properties|\.env(?:\..*)?|.*\.(?:jks|keystore|p12|pfx|pem))$' -or
                $relative -match '^docs/([^/]+\.log|window\.xml|verification(?:-[^/]+)?/)' -or
                $relative -match '^captures/') { return }
            $entry = $archive.CreateEntry("Still/$relative", [IO.Compression.CompressionLevel]::Optimal)
            $input = [IO.File]::OpenRead($_.FullName)
            $target = $entry.Open()
            try { $input.CopyTo($target) } finally { $target.Dispose(); $input.Dispose() }
        }
    } finally { $archive.Dispose(); $stream.Dispose() }
    $checksums = @($apkOutput, $sourceOutput) | ForEach-Object {
        @{ file = [IO.Path]::GetFileName($_); bytes = (Get-Item -LiteralPath $_).Length; sha256 = (Get-FileHash -LiteralPath $_ -Algorithm SHA256).Hash.ToLower() }
    }
    ConvertTo-Json -InputObject @($checksums) -Depth 4 | Set-Content -LiteralPath (Join-Path $output 'checksums.json') -Encoding utf8
    Get-ChildItem -LiteralPath $output | Select-Object Name,Length
} finally { Pop-Location }
