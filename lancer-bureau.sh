#!/bin/sh
# Lance le jeu du bureau avec Java 21, même si le « java » du poste est plus récent.
dossier=$(dirname "$0")
java_cmd=java
[ -n "$JAVA21_HOME" ] && java_cmd="$JAVA21_HOME/bin/java"
jar=$(ls "$dossier"/modules/ladybug-swing/target/ladybug-*.jar 2>/dev/null | head -1)
[ -n "$jar" ] || { echo "Jar absent : lancer « mvn package » d'abord." >&2; exit 1; }
exec "$java_cmd" -jar "$jar" "$@"
