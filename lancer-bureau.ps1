# Lance le jeu du bureau avec Java 21, même si le « java » du poste est plus récent.
$java = if ($env:JAVA21_HOME) { Join-Path $env:JAVA21_HOME 'bin\java.exe' } else { 'java' }
$jar = Get-ChildItem "$PSScriptRoot\modules\ladybug-swing\target\ladybug-*.jar" | Select-Object -First 1
if (-not $jar) { Write-Error "Jar absent : construire d'abord avec mvn package."; exit 1 }
# les -D sont des options de Java : après le jar, elles iraient au jeu sans effet
$javaOptions = @($args | Where-Object { $_ -like '-D*' })
$gameArguments = @($args | Where-Object { $_ -notlike '-D*' })
& $java @javaOptions -jar $jar.FullName @gameArguments
