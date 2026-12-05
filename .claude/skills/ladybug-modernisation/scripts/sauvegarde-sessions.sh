#!/bin/sh
# Sauvegarde les sessions Claude Code et la mémoire de ce poste (Mac / Linux)
# dans le dépôt PRIVÉ ladybug-memoire-privee, puis commit et push.
#
# Usage (depuis la racine du dépôt ladybug) :
#   sh .claude/skills/ladybug-modernisation/scripts/sauvegarde-sessions.sh [--no-git]
#
# Variables facultatives :
#   LADYBUG_PRIVE    dossier du dépôt privé (défaut : ../ladybug-memoire-privee)
#   LADYBUG_SESSIONS dossier des sessions (défaut : déduit du dossier courant)
set -eu

NO_GIT=0
[ "${1:-}" = "--no-git" ] && NO_GIT=1

PRIVE="${LADYBUG_PRIVE:-$(cd .. && pwd)/ladybug-memoire-privee}"
# Claude Code nomme le dossier d'après le chemin du projet (":", "/", "\" et "." deviennent "-") ;
# sous Git Bash, "pwd -W" donne le chemin Windows (C:/Users/...), comme Claude Code le voit.
SLUG=$({ pwd -W 2>/dev/null || pwd; } | sed 's#[:/\\.]#-#g')
SESSIONS="${LADYBUG_SESSIONS:-$HOME/.claude/projects/$SLUG}"

case "$(uname -s)" in
  Darwin) POSTE=mac; MEMOIRE=memoire ;;
  *)      POSTE=pc;  MEMOIRE=memoire-pc ;;
esac

[ -d "$PRIVE" ] || { echo "Dépôt privé introuvable : $PRIVE"; exit 1; }
[ -d "$SESSIONS" ] || { echo "Dossier de sessions introuvable : $SESSIONS"; exit 1; }
mkdir -p "$PRIVE/sessions" "$PRIVE/$MEMOIRE"

[ "$NO_GIT" = 0 ] && git -C "$PRIVE" pull -q --rebase --autostash

NOUVELLES=0
for f in "$SESSIONS"/*.jsonl; do
  [ -e "$f" ] || continue
  id8=$(basename "$f" .jsonl | cut -c1-8)
  existant=$(ls "$PRIVE"/sessions/${POSTE}_*_"$id8".jsonl.gz 2>/dev/null | head -1 || true)
  # Une session déjà copiée n'est refaite que si elle a grossi depuis
  if [ -n "$existant" ] && [ ! "$f" -nt "$existant" ]; then continue; fi
  [ -n "$existant" ] && rm -f "$existant"
  jour=$(date -r "$f" +%Y-%m-%d)
  gzip -9 -c "$f" > "$PRIVE/sessions/${POSTE}_${jour}_${id8}.jsonl.gz"
  NOUVELLES=$((NOUVELLES + 1))
done

[ -d "$SESSIONS/memory" ] && cp "$SESSIONS"/memory/*.md "$PRIVE/$MEMOIRE/"
# Skill utilisateur dashboard-local (hors dépôt public) : le Mac en garde la copie de référence pour le PC
if [ "$POSTE" = mac ] && [ -d "$HOME/.claude/skills/dashboard-local" ]; then
  rm -rf "$PRIVE/config/skills/dashboard-local" && mkdir -p "$PRIVE/config/skills"
  cp -R "$HOME/.claude/skills/dashboard-local" "$PRIVE/config/skills/"
fi

echo "Sessions copiées ou mises à jour : $NOUVELLES (poste : $POSTE)"

if [ "$NO_GIT" = 0 ]; then
  git -C "$PRIVE" add -A
  if git -C "$PRIVE" diff --cached --quiet; then
    echo "Rien de nouveau à enregistrer."
  else
    git -C "$PRIVE" commit -q -m "Sauvegarde des sessions ($POSTE, $(date +%Y-%m-%d))"
    git -C "$PRIVE" push -q
    echo "Dépôt privé mis à jour."
  fi
fi
