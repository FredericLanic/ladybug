#!/bin/sh
# Sauvegarde tout le travail Ladybug avec Claude dans ~/Documents/Claude/ladybug.
# Copie seulement (rien n'est déplacé ni supprimé dans les originaux).
# Usage : sh .claude/skills/ladybug-modernisation/scripts/sauvegarde.sh [dossier_export]   (depuis la racine du dépôt)
# Mac et PC (Git Bash). Les données du dashboard s'exportent à part, par Claude (db_list, un JSON par document)
# dans un dossier vide du scratchpad ; ce dossier est passé en argument et fusionné dans
# $T/dashboard/donnees (ajout et mise à jour, jamais de suppression). Puis le dashboard local, la carte
# Ladybug et la page d'accueil ~/Documents/Claude/accueil sont régénérés (skill dashboard-local).
# Variables facultatives : LADYBUG_SAUVEGARDE (destination, défaut ~/Documents/Claude/ladybug),
# LADYBUG_SESSIONS (dossier des sessions, défaut déduit du chemin du dépôt).
set -e
P="$(cd "$(dirname "$0")/../../../.." && pwd)"          # racine du dépôt ladybug
SKILL="$P/.claude/skills/ladybug-modernisation"
# Claude Code nomme le dossier des sessions d'après le chemin du projet (":", "/", "\" et "." deviennent "-") ;
# sous Git Bash, "pwd -W" donne le chemin Windows (C:/Users/...), comme Claude Code le voit.
SLUG=$(cd "$P" && { pwd -W 2>/dev/null || pwd; } | sed 's#[:/\\.]#-#g')
CC="${LADYBUG_SESSIONS:-$HOME/.claude/projects/$SLUG}"
T="${LADYBUG_SAUVEGARDE:-$HOME/Documents/Claude/ladybug}"
# On essaie chaque commande : sous Windows, "python3" peut n'être qu'un raccourci vers le
# Microsoft Store, qui existe mais ne lance pas Python ; "py" est le lanceur Windows de python.org.
PY=""
for c in python3 python py; do
  if command -v "$c" >/dev/null 2>&1 && "$c" -c '' >/dev/null 2>&1; then PY=$(command -v "$c"); break; fi
done
[ -n "$PY" ] || { echo "Python introuvable (python3 ou python)"; exit 1; }

mkdir -p "$T/plan" "$T/skill" "$T/memoire" "$T/dashboard" "$T/conversation"
cat "$SKILL"/references/plan/*.md > "$T/plan/plan-modernisation.md"
cp "$P/doc/plan-modernisation-ladybug.pdf" "$T/plan/"
rm -rf "$T/skill" && cp -R "$SKILL" "$T/skill"
cp "$CC"/memory/*.md "$T/memoire/"

# Conversations : copie brute (.jsonl) et version lisible (.md), une par session
for J in "$CC"/*.jsonl; do
  [ -f "$J" ] || continue
  D=$(head -c 2000000 "$J" | grep -o '"timestamp":"[0-9-]*' | head -1 | cut -d'"' -f4)
  ID=$(basename "$J" .jsonl | cut -c1-8)
  cp "$J" "$T/conversation/session-$D-$ID.jsonl"
  "$PY" -I "$SKILL/scripts/transcript.py" "$J" "$T/conversation/conversation-$D-$ID.md" >/dev/null
done
find "$T/dashboard" -name '.*,by-others' -delete 2>/dev/null || true

# Dashboard local (miroir du dashboard claude.ai) : fusion de l'export, image de la carte, génération
if [ -n "$1" ] && [ -d "$1" ]; then
  # fusion sans suppression, fichiers et dossiers cachés exclus
  (cd "$1" && find . -mindepth 1 -name '.*' -prune -o -type f -print) | while IFS= read -r F; do
    mkdir -p "$T/dashboard/donnees/$(dirname "$F")"
    cp "$1/$F" "$T/dashboard/donnees/$F"
  done
fi
IMG=$(ls "$P"/doc/reference-apres/*/06-en-jeu-depart.png 2>/dev/null | tail -1)
[ -n "$IMG" ] && cp "$IMG" "$T/dashboard/carte.png"
GEN="$HOME/.claude/skills/dashboard-local/scripts/generer.py"
[ -f "$GEN" ] && [ -f "$T/dashboard/projet.json" ] && "$PY" -I "$GEN" projet "$T/dashboard"
echo "Sauvegarde à jour : $T ($(find "$T" -type f | wc -l | tr -d ' ') fichiers)"
