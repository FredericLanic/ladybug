#!/bin/sh
# Construit l'application Android, l'installe sur le téléphone branché et la lance.
# Demande le SDK Android, un JDK 21 (JAVA21_HOME) et le débogage USB du téléphone.
set -e
folder=$(cd "$(dirname "$0")" && pwd)
[ -n "$JAVA21_HOME" ] && export JAVA_HOME="$JAVA21_HOME"
if [ -z "$ANDROID_HOME" ]; then
	ANDROID_HOME="$HOME/Library/Android/sdk"
	[ -d "$ANDROID_HOME" ] || ANDROID_HOME="$HOME/Android/Sdk"
	export ANDROID_HOME
fi

# les jars du jeu, que Gradle lit dans le dépôt Maven local
mvn -q -f "$folder/pom.xml" install -DskipTests -pl modules/ladybug-libgdx -am
"$folder/android/gradlew" -p "$folder/android" -q installDebug
"$ANDROID_HOME/platform-tools/adb" shell am start -n com.kycox.choariladybug/com.kycox.game.android.AndroidLauncher
