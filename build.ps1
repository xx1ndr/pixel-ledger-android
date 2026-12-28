$ErrorActionPreference = 'Stop'

$Project = $PSScriptRoot
$Build = Join-Path $Project 'build'

$JdkHome = $env:JAVA_HOME
if (-not $JdkHome -or -not (Test-Path (Join-Path $JdkHome 'bin\javac.exe'))) {
    $candidates = @(
        'D:\FocusGlass\.tools\jdk-17.0.21.1+2',
        "$env:ProgramFiles\Android\Android Studio\jbr",
        "$env:ProgramFiles\Java\jdk-17"
    )
    $JdkHome = $candidates | Where-Object { Test-Path (Join-Path $_ 'bin\javac.exe') } | Select-Object -First 1
}
if (-not $JdkHome) { throw 'JDK 17 tidak ditemukan. Set JAVA_HOME lalu jalankan ulang.' }

$Jdk = Join-Path $JdkHome 'bin'
$env:JAVA_HOME = $JdkHome
$env:PATH = "$Jdk;$env:PATH"

$Sdk = $env:ANDROID_HOME
if (-not $Sdk) { $Sdk = $env:ANDROID_SDK_ROOT }
if (-not $Sdk) { $Sdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
if (-not (Test-Path $Sdk)) { throw 'Android SDK tidak ditemukan. Set ANDROID_HOME lalu jalankan ulang.' }

$Tools = Get-ChildItem (Join-Path $Sdk 'build-tools') -Directory |
    Sort-Object Name -Descending | Select-Object -First 1 -ExpandProperty FullName
$Platform = Get-ChildItem (Join-Path $Sdk 'platforms') -Directory |
    Where-Object { Test-Path (Join-Path $_.FullName 'android.jar') } |
    Sort-Object Name -Descending | Select-Object -First 1 -ExpandProperty FullName
$AndroidJar = Join-Path $Platform 'android.jar'
$Python = (Get-Command python -ErrorAction SilentlyContinue).Source
if (-not $Python) { $Python = 'C:\Python315\python.exe' }
$OutApk = Join-Path $Project 'PixelLedger.apk'

$Manifest = Get-Content (Join-Path $Project 'AndroidManifest.xml') -Raw
$VersionCode = [regex]::Match($Manifest, 'android:versionCode="(\d+)"').Groups[1].Value
$VersionName = [regex]::Match($Manifest, 'android:versionName="([^"]+)"').Groups[1].Value
if (-not $VersionCode -or -not $VersionName) { throw 'VersionCode / VersionName tidak ditemukan di AndroidManifest.xml' }

Write-Host "SDK: $Sdk"
Write-Host "Tools: $Tools"
Write-Host "Platform: $Platform"

if (Test-Path $Build) { Remove-Item $Build -Recurse -Force }
New-Item -ItemType Directory -Force -Path (Join-Path $Build 'gen'), (Join-Path $Build 'classes'), (Join-Path $Build 'dex') | Out-Null

Write-Host '[1/7] Kompilasi resource'
& (Join-Path $Tools 'aapt2.exe') compile --dir (Join-Path $Project 'res') -o (Join-Path $Build 'compiled.flata')
if ($LASTEXITCODE -ne 0) { throw 'aapt2 compile gagal' }

Write-Host '[2/7] Link manifest + resource'
& (Join-Path $Tools 'aapt2.exe') link -o (Join-Path $Build 'unsigned.apk') -I $AndroidJar --manifest (Join-Path $Project 'AndroidManifest.xml') -R (Join-Path $Build 'compiled.flata') --java (Join-Path $Build 'gen') --auto-add-overlay --min-sdk-version 24 --target-sdk-version 35 --version-code $VersionCode --version-name $VersionName
if ($LASTEXITCODE -ne 0) { throw 'aapt2 link gagal' }

Write-Host '[3/7] Kompilasi Java'
$sources = @()
$sources += (Get-ChildItem (Join-Path $Build 'gen') -Filter '*.java' -Recurse).FullName
$sources += (Get-ChildItem (Join-Path $Project 'src') -Filter '*.java' -Recurse).FullName
& (Join-Path $Jdk 'javac.exe') -source 8 -target 8 -bootclasspath $AndroidJar -encoding UTF-8 -d (Join-Path $Build 'classes') $sources
if ($LASTEXITCODE -ne 0) { throw 'javac gagal' }

Write-Host '[4/7] Ubah class ke DEX'
$classes = (Get-ChildItem (Join-Path $Build 'classes') -Filter '*.class' -Recurse).FullName
& (Join-Path $Tools 'd8.bat') --lib $AndroidJar --min-api 24 --output (Join-Path $Build 'dex') $classes
if ($LASTEXITCODE -ne 0) { throw 'd8 gagal' }

Write-Host '[5/7] Masukkan classes.dex ke APK'
$dex = Join-Path $Build 'dex\classes.dex'
$apk = Join-Path $Build 'unsigned.apk'
& $Python -c "import zipfile,sys; z=zipfile.ZipFile(sys.argv[1],'a',zipfile.ZIP_DEFLATED); z.write(sys.argv[2],'classes.dex'); z.close()" $apk $dex
if ($LASTEXITCODE -ne 0) { throw 'gagal memasukkan dex' }

Write-Host '[6/7] Zipalign'
& (Join-Path $Tools 'zipalign.exe') -f 4 $apk (Join-Path $Build 'aligned.apk')
if ($LASTEXITCODE -ne 0) { throw 'zipalign gagal' }

Write-Host '[7/7] Tanda tangan APK'
if (Test-Path $OutApk) { Remove-Item $OutApk -Force }
$store = Join-Path $Project 'keystore.jks'
if (-not (Test-Path $store)) {
    & (Join-Path $Jdk 'keytool.exe') -genkeypair -keystore $store -storepass pixel123 -keypass pixel123 -alias pixel -keyalg RSA -keysize 2048 -validity 10000 -dname 'CN=Pixel Ledger, OU=Dev, O=Pixel, L=Jakarta, ST=Jakarta, C=ID' -noprompt
    if ($LASTEXITCODE -ne 0) { throw 'keytool gagal' }
}
& (Join-Path $Tools 'apksigner.bat') sign --ks $store --ks-pass pass:pixel123 --key-pass pass:pixel123 --out $OutApk (Join-Path $Build 'aligned.apk')
if ($LASTEXITCODE -ne 0) { throw 'apksigner gagal' }

& (Join-Path $Tools 'apksigner.bat') verify --print-certs $OutApk
if ($LASTEXITCODE -ne 0) { throw 'verifikasi APK gagal' }

Get-Item $OutApk | Select-Object FullName, Length
