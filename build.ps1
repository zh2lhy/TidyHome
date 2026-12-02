param(
    [switch]$RunTests,
    [string]$VersionName = '1.1',
    [int]$VersionCode = 2
)

# aapt2 cannot open absolute paths that contain non-ASCII characters, so every
# repo path below is relative and the script runs from the repository root.
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

$Sdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
if (-not $env:ANDROID_HOME -eq $null -and -not (Test-Path (Join-Path $Sdk 'platforms'))) { $Sdk = $env:ANDROID_HOME }
if (-not (Test-Path (Join-Path $Sdk 'platforms'))) { throw 'Android SDK not found.' }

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

if (Test-Path build) { Remove-Item build -Recurse -Force }
New-Item -ItemType Directory -Force build, build\generated, build\classes, build\test-classes, build\dex, dist | Out-Null
if (Test-Path dist\TidyHome-v$VersionName.apk) { Remove-Item "dist\TidyHome-v$VersionName.apk" -Force }

function Invoke-Checked([string]$File, [string[]]$Arguments) {
    & $File @Arguments
    if ($LASTEXITCODE -ne 0) { throw "Command failed ($LASTEXITCODE): $File" }
}

Write-Output '1/7 Compile resources'
Invoke-Checked $Aapt2 @('compile', '--dir', 'app\src\main\res', '-o', 'build\compiled-res.zip')
Write-Output '2/7 Link resources'
Invoke-Checked $Aapt2 @('link', '-o', 'build\unsigned.apk', '-I', $AndroidJar,
    '--manifest', 'app\src\main\AndroidManifest.xml', '--java', 'build\generated',
    '--min-sdk-version', '23', '--target-sdk-version', '36', '--version-code', "$VersionCode",
    '--version-name', $VersionName, '--auto-add-overlay', 'build\compiled-res.zip')

Write-Output '3/7 Compile Java'
$Sources = @(Get-ChildItem 'app\src\main\java' -Recurse -Filter '*.java' | ForEach-Object { $_.FullName }) +
    @(Get-ChildItem 'build\generated' -Recurse -Filter 'R.java' | ForEach-Object { $_.FullName })
Invoke-Checked 'javac' (@('-encoding', 'UTF-8', '-source', '8', '-target', '8',
    '-classpath', $AndroidJar, '-d', 'build\classes') + $Sources)

if ($RunTests) {
    Write-Output '4/7 Run unit tests'
    $TestSources = @(Get-ChildItem 'tests' -Recurse -Filter '*.java' | ForEach-Object { $_.FullName })
    Invoke-Checked 'javac' (@('-encoding', 'UTF-8', '-source', '8', '-target', '8',
        '-classpath', 'build\classes', '-d', 'build\test-classes') + $TestSources)
    Invoke-Checked 'java' @('-cp', 'build\test-classes;build\classes', 'com.atang.tidyhome.CategoryRulesTest')
} else {
    Write-Output '4/7 Skipped tests (pass -RunTests to enable)'
}

Write-Output '5/7 Dex and package'
Invoke-Checked 'jar' @('cf', 'build\classes.jar', '-C', 'build\classes', '.')
Invoke-Checked $D8 @('--release', '--min-api', '23', '--lib', $AndroidJar, '--output', 'build\dex', 'build\classes.jar')
Push-Location build\dex
try { Invoke-Checked $Aapt @('add', '..\unsigned.apk', 'classes.dex') } finally { Pop-Location }
Invoke-Checked $ZipAlign @('-f', '4', 'build\unsigned.apk', 'build\aligned.apk')

Write-Output '6/7 Sign debug APK'
$AndroidDir = Join-Path $env:USERPROFILE '.android'
$KeyStore = Join-Path $AndroidDir 'debug.keystore'
New-Item -ItemType Directory -Force $AndroidDir | Out-Null
if (-not (Test-Path $KeyStore)) {
    Invoke-Checked 'keytool' @('-genkeypair', '-keystore', $KeyStore, '-storepass', 'android',
        '-alias', 'androiddebugkey', '-keypass', 'android', '-dname',
        'CN=Android Debug,O=Android,C=US', '-keyalg', 'RSA', '-keysize', '2048', '-validity', '10000')
}
$Apk = "dist\TidyHome-v$VersionName.apk"
Invoke-Checked $ApkSigner @('sign', '--ks', $KeyStore, '--ks-key-alias', 'androiddebugkey',
    '--ks-pass', 'pass:android', '--key-pass', 'pass:android', '--out', $Apk, 'build\aligned.apk')

Write-Output '7/7 Verify'
Invoke-Checked $ApkSigner @('verify', '--verbose', $Apk)
Invoke-Checked $Aapt @('dump', 'badging', $Apk)
$File = Get-Item $Apk
Write-Output "APK: $($File.FullName)"
Write-Output "SIZE: $($File.Length) bytes"
Write-Output "SHA256: $((Get-FileHash $Apk -Algorithm SHA256).Hash)"
