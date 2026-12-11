param(
    [string]$SdkRoot = (Join-Path $PSScriptRoot '../build-check/android-sdk')
)

$ErrorActionPreference = 'Stop'
$project = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).Path
$sdk = (Resolve-Path -LiteralPath $SdkRoot).Path
$platform = Join-Path $sdk 'platforms/android-35/android.jar'
$tools = Join-Path $sdk 'build-tools/35.0.0'
$output = Join-Path $project 'build-check/android'
$stage = Join-Path $output ([guid]::NewGuid().ToString('N'))
$classes = Join-Path $stage 'classes'
$dex = Join-Path $stage 'dex'
$assets = Join-Path $stage 'assets'
$drawables = Join-Path $stage 'res/drawable'
[void][IO.Directory]::CreateDirectory($classes)
[void][IO.Directory]::CreateDirectory($dex)
[void][IO.Directory]::CreateDirectory($assets)
[void][IO.Directory]::CreateDirectory($drawables)

function Run-Native([string]$program, [string[]]$arguments) {
    & $program @arguments
    if ($LASTEXITCODE -ne 0) { throw "$program encerrou com código $LASTEXITCODE" }
}

$src = Join-Path $project 'src'
$resources = @{
    'Spritesheetudo1.0.png' = 'res/Spritesheetudo1.0.png'
    'backgroundPier.png' = 'res/backgroundPier.png'
    'casa-farol.png' = 'res/COSTRUÇAO/CASAS/casa-farol.png'
    'cabine-barco.png' = 'res/veiculos/cabine-barco.png'
    'itens.png' = 'res/items/TODOS OS ITENS-.png'
    'hotbar.png' = 'res/menus/hotbar.png'
    'jump.wav' = 'audios/efeitos/jump.wav'
}
foreach ($name in $resources.Keys) {
    Copy-Item -LiteralPath (Join-Path $src $resources[$name]) -Destination (Join-Path $assets $name)
}

Add-Type -AssemblyName System.Drawing
$atlas = [Drawing.Bitmap]::new((Join-Path $assets 'Spritesheetudo1.0.png'))
$icon = [Drawing.Bitmap]::new(96, 96)
$drawing = [Drawing.Graphics]::FromImage($icon)
try {
    $drawing.Clear([Drawing.Color]::FromArgb(29, 73, 91))
    $drawing.InterpolationMode = [Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
    $drawing.PixelOffsetMode = [Drawing.Drawing2D.PixelOffsetMode]::Half
    $drawing.DrawImage($atlas, [Drawing.Rectangle]::new(28, 8, 40, 80),
        [Drawing.Rectangle]::new(0, 0, 16, 32), [Drawing.GraphicsUnit]::Pixel)
    $icon.Save((Join-Path $drawables 'ic_launcher.png'), [Drawing.Imaging.ImageFormat]::Png)
} finally {
    $drawing.Dispose()
    $icon.Dispose()
    $atlas.Dispose()
}

$sources = @(Get-ChildItem -LiteralPath (Join-Path $PSScriptRoot 'src') -Recurse -Filter '*.java' |
    ForEach-Object FullName)
Run-Native javac (@('-encoding', 'UTF-8', '--release', '8', '-classpath', $platform, '-d', $classes) + $sources)
$classesJar = Join-Path $stage 'classes.jar'
Run-Native jar @('--create', '--file', $classesJar, '-C', $classes, '.')
Run-Native (Join-Path $tools 'd8.bat') @('--release', '--min-api', '24', '--lib', $platform, '--output', $dex, $classesJar)

$resourcesZip = Join-Path $stage 'resources.zip'
$unsigned = Join-Path $stage 'unsigned.apk'
$aligned = Join-Path $stage 'aligned.apk'
$apk = Join-Path $output 'RecomecoBeta-Android-Pier.apk'
$aapt = Join-Path $tools 'aapt2.exe'
Run-Native $aapt @('compile', '--dir', (Join-Path $stage 'res'), '-o', $resourcesZip)
Run-Native $aapt @('link', '-I', $platform, '--manifest', (Join-Path $PSScriptRoot 'AndroidManifest.xml'),
    '-A', $assets, '-0', 'wav', '-o', $unsigned, $resourcesZip)
Run-Native jar @('--update', '--file', $unsigned, '-C', $dex, 'classes.dex')
Run-Native (Join-Path $tools 'zipalign.exe') @('-f', '4', $unsigned, $aligned)

$key = Join-Path $output 'development.jks'
if (!(Test-Path -LiteralPath $key)) {
    Run-Native keytool @('-genkeypair', '-keystore', $key, '-storepass', 'android', '-keypass', 'android',
        '-alias', 'recomeco-debug', '-keyalg', 'RSA', '-keysize', '2048', '-validity', '10000',
        '-dname', 'CN=Recomeco Beta Android Development')
}
$signer = Join-Path $tools 'apksigner.bat'
Run-Native $signer @('sign', '--ks', $key, '--ks-pass', 'pass:android', '--key-pass', 'pass:android',
    '--ks-key-alias', 'recomeco-debug', '--out', $apk, $aligned)
Run-Native $signer @('verify', '--verbose', $apk)
Write-Output $apk
