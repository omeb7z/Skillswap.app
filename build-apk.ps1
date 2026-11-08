# Construit l'APK SkillSwap Campus sans Gradle ni Android Studio.
# Prérequis : JDK 17 et Android SDK (plateforme 35, build-tools 35.0.0).
# Exemple :
#   powershell -ExecutionPolicy Bypass -File .\build-apk.ps1
#   powershell -ExecutionPolicy Bypass -File .\build-apk.ps1 -SdkRoot "C:\Android\Sdk"

param(
    [string]$SdkRoot = "",
    [string]$BuildToolsVersion = "35.0.0",
    [string]$Plateforme = "android-35"
)

$ErrorActionPreference = "Stop"
$ProjectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location -LiteralPath $ProjectRoot

if ([string]::IsNullOrWhiteSpace($SdkRoot)) {
    if ($env:ANDROID_SDK_ROOT) {
        $SdkRoot = $env:ANDROID_SDK_ROOT
    } elseif ($env:ANDROID_HOME) {
        $SdkRoot = $env:ANDROID_HOME
    } else {
        $SdkRoot = Join-Path $env:TEMP "opencode\android-sdk"
    }
}

$AndroidJar = Join-Path $SdkRoot "platforms\$Plateforme\android.jar"
$BuildTools = Join-Path $SdkRoot "build-tools\$BuildToolsVersion"
$aapt2 = Join-Path $BuildTools "aapt2.exe"
$d8 = Join-Path $BuildTools "d8.bat"
$zipalign = Join-Path $BuildTools "zipalign.exe"
$apksigner = Join-Path $BuildTools "apksigner.bat"

foreach ($fichier in @($AndroidJar, $aapt2, $d8, $zipalign, $apksigner)) {
    if (!(Test-Path -LiteralPath $fichier)) {
        throw "Composant Android introuvable : $fichier. Installez le SDK ou passez -SdkRoot."
    }
}

$javaHome = $env:JAVA_HOME
if ([string]::IsNullOrWhiteSpace($javaHome)) {
    $javaHome = "C:\Program Files\Java\jdk-17"
}
$javac = Join-Path $javaHome "bin\javac.exe"
$keytool = Join-Path $javaHome "bin\keytool.exe"
$jar = Join-Path $javaHome "bin\jar.exe"
foreach ($fichier in @($javac, $keytool, $jar)) {
    if (!(Test-Path -LiteralPath $fichier)) {
        throw "Outil Java introuvable : $fichier. Définissez JAVA_HOME sur un JDK 17."
    }
}

$Build = Join-Path $ProjectRoot "build"
$ResCompilee = Join-Path $Build "resources.zip"
$Gen = Join-Path $Build "gen"
$Classes = Join-Path $Build "classes"
$Dex = Join-Path $Build "dex"
$ApkBase = Join-Path $Build "app-base.apk"
$ApkAvecDex = Join-Path $Build "app-with-dex.apk"
$ApkAligne = Join-Path $Build "app-aligned.apk"
$Keystore = Join-Path $Build "skillswap-debug.keystore"
$Dist = Join-Path $ProjectRoot "dist"
$ApkFinal = Join-Path $Dist "SkillSwap-Campus.apk"

if (Test-Path -LiteralPath $Build) { Remove-Item -LiteralPath $Build -Recurse -Force }
New-Item -ItemType Directory -Force -Path $Build, $Gen, $Classes, $Dex, $Dist | Out-Null

Write-Host "1/7 Compilation des ressources Android..."
& $aapt2 compile --dir (Join-Path $ProjectRoot "app\res") -o $ResCompilee
if ($LASTEXITCODE -ne 0) { throw "aapt2 compile a échoué." }

Write-Host "2/7 Liaison du manifeste et des ressources..."
& $aapt2 link -o $ApkBase -I $AndroidJar --manifest (Join-Path $ProjectRoot "app\AndroidManifest.xml") --java $Gen --min-sdk-version 24 --target-sdk-version 34 --auto-add-overlay $ResCompilee
if ($LASTEXITCODE -ne 0) { throw "aapt2 link a échoué." }

Write-Host "3/7 Compilation Java..."
$sources = @(
    (Join-Path $ProjectRoot "app\src\ma\skillswap\campus\MainActivity.java"),
    (Join-Path $Gen "ma\skillswap\campus\R.java")
)
& $javac -encoding UTF-8 -source 11 -target 11 -classpath $AndroidJar -d $Classes @sources
if ($LASTEXITCODE -ne 0) { throw "javac a échoué." }

Write-Host "4/7 Conversion en bytecode Android (D8)..."
$classesDir = Join-Path $Classes "ma\skillswap\campus"
& $d8 --release --lib $AndroidJar --min-api 24 --output $Dex (Get-ChildItem -LiteralPath $classesDir -Filter *.class | Select-Object -ExpandProperty FullName)
if ($LASTEXITCODE -ne 0) { throw "d8 a échoué." }

Write-Host "5/7 Ajout de classes.dex à l'APK..."
Copy-Item -LiteralPath $ApkBase -Destination $ApkAvecDex -Force
& $jar uf $ApkAvecDex -C $Dex classes.dex
if ($LASTEXITCODE -ne 0) { throw "L'ajout de classes.dex a échoué." }

& $zipalign -f 4 $ApkAvecDex $ApkAligne
if ($LASTEXITCODE -ne 0) { throw "zipalign a échoué." }

Write-Host "6/7 Préparation de la signature (clé de test)..."
if (!(Test-Path -LiteralPath $Keystore)) {
    & $keytool -genkeypair -v -keystore $Keystore -storepass android -alias androiddebugkey -keypass android -dname "CN=SkillSwap Campus Debug,O=SkillSwap,C=MA" -keyalg RSA -keysize 2048 -validity 10000 | Out-Null
    if ($LASTEXITCODE -ne 0) { throw "La génération du keystore a échoué." }
}

Write-Host "7/7 Signature de l'APK..."
& $apksigner sign --ks $Keystore --ks-pass pass:android --key-pass pass:android --out $ApkFinal $ApkAligne
if ($LASTEXITCODE -ne 0) { throw "apksigner a échoué." }
& $apksigner verify --verbose $ApkFinal
if ($LASTEXITCODE -ne 0) { throw "La vérification de l'APK a échoué." }

Write-Host ""
Write-Host "APK créé : $ApkFinal"
Get-Item -LiteralPath $ApkFinal | Select-Object FullName, Length
