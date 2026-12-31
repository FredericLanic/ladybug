# Construit l'application Android, l'installe sur le téléphone branché et la lance.
# Demande le SDK Android, un JDK 21 (JAVA21_HOME) et le débogage USB du téléphone.
$ErrorActionPreference = 'Stop'
if ($env:JAVA21_HOME) { $env:JAVA_HOME = $env:JAVA21_HOME }
if (-not $env:ANDROID_HOME) { $env:ANDROID_HOME = Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
function Test-LastCommand($step) { if ($LASTEXITCODE -ne 0) { Write-Error "Échec : $step." } }

# les jars du jeu, que Gradle lit dans le dépôt Maven local
mvn -q -f "$PSScriptRoot\pom.xml" install -DskipTests -pl modules/ladybug-libgdx -am
Test-LastCommand 'construction des jars du jeu'
& "$PSScriptRoot\android\gradlew.bat" -p "$PSScriptRoot\android" -q installDebug
Test-LastCommand "construction et installation de l'application"
& (Join-Path $env:ANDROID_HOME 'platform-tools\adb.exe') shell am start -n com.kycox.choariladybug/com.kycox.game.android.AndroidLauncher
