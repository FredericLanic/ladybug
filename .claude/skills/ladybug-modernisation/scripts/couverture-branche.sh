#!/bin/sh
# Couverture des classes touchées par la branche, avant de pousser (règle « Sonar à chaque PR »).
#
# Sonar refuse une PR si le nouveau code est couvert à moins de 80 % (lignes et branches
# ensemble). Une classe déplacée ou renommée compte entièrement comme du nouveau code.
# Ce script relit le rapport JaCoCo du dernier build et signale, parmi les classes de
# src/main ajoutées, modifiées ou déplacées depuis develop, celles qui sont sous le seuil.
#
# Usage, depuis la racine du dépôt, après « mvn clean verify » :
#   sh .claude/skills/ladybug-modernisation/scripts/couverture-branche.sh [seuil, 80 par défaut]
# Code de sortie : 0 si tout est au-dessus du seuil, 1 sinon, 2 si le rapport manque.
# Version PC : couverture-branche.ps1

seuil=${1:-80}
# D'abord le rapport agrégé de swing (parties complètes comprises), puis les rapports de chaque
# module, pour les classes absentes de l'agrégé (modules dont le desktop ne dépend pas)
rapports=$(ls modules/*/target/site/jacoco-aggregate/jacoco.csv 2>/dev/null; ls modules/*/target/site/jacoco/jacoco.csv target/site/jacoco/jacoco.csv 2>/dev/null)

if [ -z "$rapports" ]; then
	echo "Rapport JaCoCo absent (modules/<module>/target/site/jacoco/jacoco.csv) : lancez d'abord « mvn clean verify »."
	exit 2
fi

base=$(git merge-base develop HEAD) || exit 2
fichiers=$(git diff --name-only --diff-filter=AMR "$base" -- '*src/main/java/*.java')

if [ -z "$fichiers" ]; then
	echo "Aucune classe de src/main touchée depuis develop."
	exit 0
fi

echo "$fichiers" | awk -v seuil="$seuil" '
BEGIN { FS = "," }
# Lecture des fichiers touchés : <module>/src/main/java/com/kycox/x/Y.java -> paquet com.kycox.x, classe Y
NR == FNR {
	chemin = $0
	sub(/^.*src\/main\/java\//, "", chemin)
	sub(/\.java$/, "", chemin)
	n = split(chemin, morceaux, "/")
	classe = morceaux[n]
	paquet = morceaux[1]
	for (i = 2; i < n; i++) paquet = paquet "." morceaux[i]
	cle = paquet "," classe
	touches[cle] = $0
	next
}
# Rapport JaCoCo : GROUP,PACKAGE,CLASS,INSTR_M,INSTR_C,BRANCH_M,BRANCH_C,LINE_M,LINE_C,...
# Une classe déjà lue n est pas recomptée : le premier rapport qui la contient fait foi
FNR > 1 && !(($2 "," $3) in lues) {
	lues[$2 "," $3] = 1
	nom = $3
	sub(/\..*$/, "", nom)  # les classes internes (Outer.Inner) comptent avec leur classe
	cle = $2 "," nom
	if (cle in touches) {
		manque[cle] += $6 + $8
		couvert[cle] += $7 + $9
	}
}
END {
	echecs = 0
	for (cle in touches) {
		total = manque[cle] + couvert[cle]
		split(cle, p, ",")
		if (total == 0) {
			printf "  ?     %s : absente du rapport (interface, ou build à relancer)\n", p[2]
			continue
		}
		taux = 100 * couvert[cle] / total
		if (taux < seuil) {
			printf "  KO %5.1f %%  %s : %d lignes ou branches non couvertes\n", taux, p[2], manque[cle]
			echecs++
		} else {
			printf "  ok %5.1f %%  %s\n", taux, p[2]
		}
	}
	if (echecs > 0) {
		printf "%d classe(s) sous %d %% : ajoutez les tests (catch et cas d erreur compris) avant de pousser.\n", echecs, seuil
		exit 1
	}
	printf "Toutes les classes touchées sont couvertes à %d %% au moins.\n", seuil
}
' - $rapports
