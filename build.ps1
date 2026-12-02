param()

$ErrorActionPreference = 'Stop'
$Root = $PSScriptRoot
$Sdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
if (-not (Test-Path (Join-Path $Sdk 'platforms'))) { $Sdk = $env:ANDROID_HOME }
if (-not (Test-Path $Sdk)) { throw 'Android SDK not found.' }

$BuildTools = Get-ChildItem (Join-Path $Sdk 'build-tools') -Directory |
    Sort-Object Name -Descending | Select-Object -First 1
$Platform = Get-ChildItem (Join-Path $Sdk 'platforms') -Directory |
    Where-Object { Test-Path (Join-Path $_.FullName 'android.jar') } |
    Sort-Object Name -Descending | Select-Object -First 1
if (-not $BuildTools -or -not $Platform) { throw 'Android platform or build-tools missing.' }

$Aapt2 = Join-Path $BuildTools.FullName 'aapt2.exe'
$Aapt = Join-Path $BuildTools.FullName 'aapt.exe'
$D8 = Join-Path $BuildTools.FullName 'd8.bat'
$ZipAlign = Join-Path $BuildTools.FullName 'zipalign.exe'
$ApkSigner = Join-Path $BuildTools.FullName 'apksigner.bat'
$AndroidJar = Join-Path $Platform.FullName 'android.jar'
$Build = Join-Path $Root 'build'
$Dist = Join-Path $Root 'dist'
if (Test-Path $Build) { Remove-Item $Build -Recurse -Force }
$Compiled = Join-Path $Build 'compiled-res.zip'
$Generated = Join-Path $Build 'generated'
$Classes = Join-Path $Build 'classes'
$Dex = Join-Path $Build 'dex'
$Unsigned = Join-Path $Build 'unsigned.apk'
$Aligned = Join-Path $Build 'aligned.apk'
New-Item -ItemType Directory -Force $Generated, $Classes, $Dex, $Dist | Out-Null

function Invoke-Checked([string]$File, [string[]]$Arguments, [string]$WorkingDirectory = $Root) {
    Push-Location $WorkingDirectory
    try {
        & $File @Arguments
        if ($LASTEXITCODE -ne 0) { throw "Command failed ($LASTEXITCODE): $File" }
    } finally { Pop-Location }
}

Write-Output '1/6 Compile resources'
Invoke-Checked $Aapt2 @('compile', '--dir', (Join-Path $Root 'app\src\main\res'), '-o', $Compiled)
Write-Output '2/6 Link resources'
Invoke-Checked $Aapt2 @('link', '-o', $Unsigned, '-I', $AndroidJar, '--manifest',
    (Join-Path $Root 'app\src\main\AndroidManifest.xml'), '--java', $Generated,
    '--min-sdk-version', '23', '--target-sdk-version', '36', '--version-code', '1',
    '--version-name', '1.0', '--auto-add-overlay', $Compiled)

Write-Output '3/6 Compile Java'
$Sources = @(Get-ChildItem (Join-Path $Root 'app\src\main\java') -Recurse -Filter '*.java' |
    ForEach-Object { $_.FullName }) + @(Get-ChildItem $Generated -Recurse -Filter 'R.java' |
    ForEach-Object { $_.FullName })
Invoke-Checked 'javac' (@('-encoding', 'UTF-8', '-source', '8', '-target', '8',
    '-classpath', $AndroidJar, '-d', $Classes) + $Sources)

Write-Output '4/6 Dex and package'
$ClassesJar = Join-Path $Build 'classes.jar'
Invoke-Checked 'jar' @('cf', $ClassesJar, '-C', $Classes, '.')
Invoke-Checked $D8 @('--release', '--min-api', '23', '--lib', $AndroidJar, '--output', $Dex, $ClassesJar)
Invoke-Checked $Aapt @('add', $Unsigned, 'classes.dex') $Dex
Invoke-Checked $ZipAlign @('-f', '4', $Unsigned, $Aligned)

Write-Output '5/6 Sign debug APK'
$AndroidDir = Join-Path $env:USERPROFILE '.android'
$KeyStore = Join-Path $AndroidDir 'debug.keystore'
New-Item -ItemType Directory -Force $AndroidDir | Out-Null
if (-not (Test-Path $KeyStore)) {
    Invoke-Checked 'keytool' @('-genkeypair', '-keystore', $KeyStore, '-storepass', 'android',
        '-alias', 'androiddebugkey', '-keypass', 'android', '-dname',
        'CN=Android Debug,O=Android,C=US', '-keyalg', 'RSA', '-keysize', '2048', '-validity', '10000')
}
$Apk = Join-Path $Dist 'TidyHome-v1.0.apk'
Invoke-Checked $ApkSigner @('sign', '--ks', $KeyStore, '--ks-key-alias', 'androiddebugkey',
    '--ks-pass', 'pass:android', '--key-pass', 'pass:android', '--out', $Apk, $Aligned)

Write-Output '6/6 Verify'
Invoke-Checked $ApkSigner @('verify', '--verbose', $Apk)
$File = Get-Item $Apk
$Hash = (Get-FileHash $Apk -Algorithm SHA256).Hash
Write-Output "APK: $($File.FullName)"
Write-Output "SIZE: $($File.Length) bytes"
Write-Output "SHA256: $Hash"
