# Démarrer Ladybug sur un nouveau poste (PC Windows)

Compte Claude **perso** et compte GitHub `FredericLanic`.

## 1. Les deux dépôts, côte à côte
```bash
git clone git@github.com:FredericLanic/ladybug.git
git clone git@github.com:FredericLanic/ladybug-memoire-privee.git
```
Le dépôt privé n'est visible qu'avec le compte GitHub `FredericLanic` (sinon : page 404). Les deux dossiers doivent être **dans le même dossier parent**, c'est là que les scripts cherchent.

## 2. Claude Code
Se connecter avec le compte perso. Ouvrir Claude Code dans le dossier `ladybug` : les skills du projet et `CLAUDE.md` sont dans le dépôt.

Un seul skill vit hors du dépôt : `dashboard-local` (dashboard local et page « Mes projets », utilisé par la clôture complète). Le Mac en dépose une copie dans le dépôt privé à chaque sauvegarde des sessions. Pour l'installer (ou le mettre à jour) sur le PC :
```powershell
Copy-Item -Recurse -Force ..\ladybug-memoire-privee\config\skills\dashboard-local $env:USERPROFILE\.claude\skills\
```
Outils attendus par les scripts de clôture : **Git Bash** (pour `sh … sauvegarde.sh`) et **Python 3** (`python` sous Windows).

## 3. La mémoire
La mémoire de Claude est commune aux deux postes : dossier `ladybug-memoire-privee/memoire/`. **En début de session**, taper `/ladybug-arrivee` dans Claude Code : le skill fait le `git pull` de `ladybug`, puis lance le script de mémoire, qui fait le `git pull` du dépôt privé et échange les fiches. Sans Claude Code, depuis la racine de `ladybug` :
```powershell
powershell -ExecutionPolicy Bypass -File .claude\skills\ladybug-modernisation\scripts\sauvegarde-sessions.ps1 -Arrivee
```
Le script fait un `git pull` du dépôt privé et échange les fiches dans les deux sens avec `%USERPROFILE%\.claude\projects\<chemin du projet avec : \ . remplacés par ->\memory\` : pour chaque fiche, le côté qui a changé depuis la dernière synchronisation de ce poste l'emporte. Si une fiche a changé sur les deux postes, la version locale est gardée et le script l'annonce (l'autre reste dans l'historique Git). Une fiche supprimée n'est pas supprimée ailleurs.
`-ExecutionPolicy Bypass` ne vaut que pour cette commande : sans lui, Windows refuse les scripts par défaut.

## 4. Build
Rien à exporter : `mvn` suffit (JDK 21 Eclipse Adoptium dans le PATH).

## 5. Sauvegarder les sessions du PC
À chaque `/ladybug-cloture complete` (et avant de changer de poste), depuis la racine de `ladybug` :
```powershell
powershell -ExecutionPolicy Bypass -File .claude\skills\ladybug-modernisation\scripts\sauvegarde-sessions.ps1
```
Les sessions partent en `pc_*.jsonl.gz` dans le dépôt privé, et la mémoire s'échange avec `memoire/` comme à l'arrivée.
Depuis Git Bash, `sh .claude/skills/ladybug-modernisation/scripts/sauvegarde-sessions.sh` (avec `--arrivee` en début de session) fait la même chose.
Testé sous Windows le 05/12/2026 : accents lisibles, dossier des sessions trouvé (variable `LADYBUG_SESSIONS` pour le forcer).

## Rappel
Rien ne se synchronise tout seul : en arrivant sur un poste, taper `/ladybug-arrivee` ; avant de le quitter, faire une clôture complète.
