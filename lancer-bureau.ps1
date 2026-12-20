# Lance le jeu du bureau avec Java 21, même si le « java » du poste est plus récent.
$java = if ($env:JAVA21_HOME) { Join-Path $env:JAVA21_HOME 'bin\java.exe' } else { 'java' }
$jar = Get-ChildItem "$PSScriptRoot\modules\ladybug-swing\target\ladybug-*.jar" | Select-Object -First 1
if (-not $jar) { Write-Error "Jar absent : construire d'abord avec mvn package."; exit 1 }
& $java -jar $jar.FullName @args
