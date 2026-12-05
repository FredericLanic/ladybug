#!/bin/sh
# Synchronise la mémoire de Claude avec les autres postes et sauvegarde les sessions
# Claude Code de ce poste (Mac / Linux / Git Bash) dans le dépôt PRIVÉ
# ladybug-memoire-privee, puis commit et push.
#
# Usage (depuis la racine du dépôt ladybug) :
#   sh .claude/skills/ladybug-modernisation/scripts/sauvegarde-sessions.sh [--arrivee] [--no-git]
#     --arrivee : en arrivant sur le poste, synchronise seulement la mémoire (pas les sessions)
#     --no-git  : ni pull, ni commit, ni push
#
# Mémoire : un seul dossier memoire/, commun à tous les postes. Pour chaque fiche, on compare
# la copie locale et celle du dépôt à leur état lors de la dernière synchronisation de ce
# poste (commit noté dans <sessions>/.memoire-commit) : le côté qui a changé l'emporte.
# Si les deux ont changé, la copie locale est gardée et le conflit est signalé
# (l'autre version reste dans l'historique Git). Sans synchronisation précédente,
# le dépôt l'emporte. Une fiche supprimée n'est pas supprimée ailleurs.
#
# Variables facultatives :
#   LADYBUG_PRIVE    dossier du dépôt privé (défaut : ../ladybug-memoire-privee)
#   LADYBUG_SESSIONS dossier des sessions (défaut : déduit du dossier courant)
set -eu

NO_GIT=0
ARRIVEE=0
for arg in "$@"; do
  case "$arg" in
    --no-git)  NO_GIT=1 ;;
    --arrivee) ARRIVEE=1 ;;
    *) echo "Option inconnue : $arg"; exit 1 ;;
  esac
done

# Garde-fou : ne synchroniser que la mémoire du projet Ladybug (pas celle d'un autre projet)
if ! { [ -f pom.xml ] && grep -q 'com.kycox' pom.xml && [ -d .claude/skills/ladybug-modernisation ]; }; then
  echo "Lancez ce script depuis la racine du dépôt ladybug (dossier courant : $(pwd))"
  exit 1
fi

PRIVE="${LADYBUG_PRIVE:-$(cd .. && pwd)/ladybug-memoire-privee}"
# Claude Code nomme le dossier d'après le chemin du projet (":", "/", "\" et "." deviennent "-") ;
# sous Git Bash, "pwd -W" donne le chemin Windows (C:/Users/...), comme Claude Code le voit.
SLUG=$({ pwd -W 2>/dev/null || pwd; } | sed 's#[:/\\.]#-#g')
SESSIONS="${LADYBUG_SESSIONS:-$HOME/.claude/projects/$SLUG}"

case "$(uname -s)" in
  Darwin) POSTE=mac ;;
  *)      POSTE=pc ;;
esac

[ -d "$PRIVE" ] || { echo "Dépôt privé introuvable : $PRIVE"; exit 1; }
[ -d "$SESSIONS" ] || { echo "Dossier de sessions introuvable : $SESSIONS"; exit 1; }
LOCAL="$SESSIONS/memory"
COMMUN="$PRIVE/memoire"
MARQUE="$SESSIONS/.memoire-commit"
mkdir -p "$PRIVE/sessions" "$COMMUN" "$LOCAL"

[ "$NO_GIT" = 0 ] && git -C "$PRIVE" pull -q --rebase --autostash

# --- Mémoire --------------------------------------------------------------
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
BASE=""
if [ -f "$MARQUE" ]; then
  BASE=$(cat "$MARQUE")
  git -C "$PRIVE" cat-file -e "$BASE^{commit}" 2>/dev/null || BASE=""
fi

# même contenu, sans tenir compte des fins de ligne (CRLF sous Windows)
pareil() { [ "$(tr -d '\r' < "$1")" = "$(tr -d '\r' < "$2")" ]; }

VERS_LOCAL=0; VERS_COMMUN=0; CONFLITS=""
for chemin in "$LOCAL"/*.md "$COMMUN"/*.md; do
  [ -e "$chemin" ] || continue
  nom=$(basename "$chemin")
  l="$LOCAL/$nom"; c="$COMMUN/$nom"; b="$TMP/base-$nom"
  if [ -e "$l" ] && [ -e "$c" ] && pareil "$l" "$c"; then continue; fi
  if [ ! -e "$c" ]; then cp "$l" "$c"; VERS_COMMUN=$((VERS_COMMUN + 1)); continue; fi
  if [ ! -e "$l" ]; then cp "$c" "$l"; VERS_LOCAL=$((VERS_LOCAL + 1)); continue; fi
  rm -f "$b"
  [ -n "$BASE" ] && git -C "$PRIVE" show "$BASE:memoire/$nom" > "$b" 2>/dev/null || rm -f "$b"
  if [ -z "$BASE" ] || { [ -e "$b" ] && pareil "$l" "$b"; }; then
    cp "$c" "$l"; VERS_LOCAL=$((VERS_LOCAL + 1))          # seul le dépôt a changé
  elif [ -e "$b" ] && pareil "$c" "$b"; then
    cp "$l" "$c"; VERS_COMMUN=$((VERS_COMMUN + 1))        # seul ce poste a changé
  else
    cp "$l" "$c"; CONFLITS="$CONFLITS $nom"               # les deux ont changé : ce poste l'emporte
  fi
done
echo "Mémoire : $VERS_LOCAL fiche(s) reçue(s), $VERS_COMMUN envoyée(s) (poste : $POSTE)"
[ -n "$CONFLITS" ] && echo "ATTENTION, fiches modifiées sur les deux postes (version locale gardée, l'autre est dans l'historique Git) :$CONFLITS"

# --- Sessions -------------------------------------------------------------
if [ "$ARRIVEE" = 0 ]; then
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
  # Skill utilisateur dashboard-local (hors dépôt public) : le Mac en garde la copie de référence pour le PC
  if [ "$POSTE" = mac ] && [ -d "$HOME/.claude/skills/dashboard-local" ]; then
    rm -rf "$PRIVE/config/skills/dashboard-local" && mkdir -p "$PRIVE/config/skills"
    cp -R "$HOME/.claude/skills/dashboard-local" "$PRIVE/config/skills/"
  fi
  echo "Sessions copiées ou mises à jour : $NOUVELLES (poste : $POSTE)"
fi

# --- Enregistrement -------------------------------------------------------
if [ "$NO_GIT" = 0 ]; then
  git -C "$PRIVE" add -A
  if git -C "$PRIVE" diff --cached --quiet; then
    echo "Rien de nouveau à enregistrer."
  else
    if [ "$ARRIVEE" = 1 ]; then quoi="Mémoire"; else quoi="Sauvegarde des sessions"; fi
    git -C "$PRIVE" commit -q -m "$quoi ($POSTE, $(date +%Y-%m-%d))"
    git -C "$PRIVE" push -q
    echo "Dépôt privé mis à jour."
  fi
  git -C "$PRIVE" rev-parse HEAD > "$MARQUE"
fi
