#!/bin/sh
# Lance le jeu libGDX avec Java 21, même si le « java » du poste est plus récent.
folder=$(cd "$(dirname "$0")" && pwd)
java=java
[ -n "$JAVA21_HOME" ] && java="$JAVA21_HOME/bin/java"
jar=$(ls "$folder"/modules/ladybug-libgdx-desktop/target/ladybug-libgdx-desktop-*.jar 2>/dev/null | head -n 1)
[ -n "$jar" ] || { echo "Jar absent : construire d'abord avec mvn package." >&2; exit 1; }
# sur Mac, la fenêtre s'ouvre depuis le premier fil du programme
macos=""
[ "$(uname)" = "Darwin" ] && macos=-XstartOnFirstThread
exec "$java" $macos "$@" -jar "$jar"
