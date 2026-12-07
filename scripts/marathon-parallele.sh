#!/usr/bin/env bash
# Marathon du robot en parallèle : plusieurs processus Java, chacun joue un lot de parties.
# Version Mac (marche aussi dans Git Bash sous Windows) ; pour cmd : scripts/marathon-parallele.cmd.
# Usage : scripts/marathon-parallele.sh [premiere] [derniere] [processus] [niveaux]
# Par défaut : parties 1 à 20, un processus par cœur physique moins un, 50 niveaux par partie.
# Chaque lot écrit dans marathon-<première partie du lot>.log, à la racine du projet.
set -euo pipefail

cd "$(dirname "$0")/.."

# Mac : Java 21 obligatoire (Java 25 par défaut casse Lombok)
if [[ "$(uname)" == "Darwin" ]]; then
	JAVA_HOME="$(/usr/libexec/java_home -v 21)"
	export JAVA_HOME
fi

physical_cores() {
	if [[ "$(uname)" == "Darwin" ]]; then
		sysctl -n hw.physicalcpu
	else
		nproc
	fi
}

first=${1:-1}
last=${2:-20}
workers=${3:-$(( $(physical_cores) > 1 ? $(physical_cores) - 1 : 1 ))}
levels=${4:-50}

total=$(( last - first + 1 ))
per=$(( (total + workers - 1) / workers ))
echo "Parties $first à $last, $levels niveaux, $workers processus, $per parties maximum par processus."

# Une seule compilation, avant les lancements, pour que les processus ne se gênent pas dans target/.
mvn -q test-compile

# Ctrl+C arrête aussi les processus déjà lancés
trap 'kill $(jobs -p) 2>/dev/null' INT TERM

start=$first
while (( start <= last )); do
	count=$per
	if (( start + count - 1 > last )); then
		count=$(( last - start + 1 ))
	fi
	echo "Lancement des parties $start à $(( start + count - 1 )) dans marathon-$start.log"
	# Priorité basse (nice) : la machine reste utilisable. Pas de JaCoCo : inutile ici.
	nice -n 10 mvn -q test -Djacoco.skip=true -Dtest=GeneratedMarathonTest -Dsurefire.failIfNoSpecifiedTests=false \
		-Dmarathon.first="$start" -Dmarathon.parties="$count" -Dmarathon.levels="$levels" \
		> "marathon-$start.log" 2>&1 &
	start=$(( start + count ))
	# Décalage de 20 s : chaque processus passe les phases de préparation de Maven seul.
	if (( start <= last )); then
		sleep 20
	fi
done

echo "Tous les lots sont lancés, attente de la fin (Ctrl+C arrête tout)..."
wait || true
echo "Bilan :"
grep -h "MARATHON partie" marathon-*.log || echo "Aucune partie terminée, voir les fichiers marathon-*.log"
