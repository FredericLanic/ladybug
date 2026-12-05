# Démarrer Ladybug sur un nouveau poste (PC Windows)

Compte Claude **perso** et compte GitHub `FredericLanic`.

## 1. Les deux dépôts, côte à côte
```bash
git clone git@github.com:FredericLanic/ladybug.git
git clone git@github.com:FredericLanic/ladybug-memoire-privee.git
```
Le dépôt privé n'est visible qu'avec le compte GitHub `FredericLanic` (sinon : page 404). Les deux dossiers doivent être **dans le même dossier parent**, c'est là que les scripts cherchent.

## 2. Claude Code
Se connecter avec le compte perso. Ouvrir Claude Code dans le dossier `ladybug` : le skill et `CLAUDE.md` sont dans le dépôt, rien d'autre à installer.

## 3. La mémoire
Les fiches du Mac sont dans `ladybug-memoire-privee/memoire/`. Les copier dans le dossier de mémoire du projet :
`%USERPROFILE%\.claude\projects\<chemin du projet avec : \ . remplacés par ->\memory\`
Le nom exact du dossier apparaît après la première session ouverte dans `ladybug` (regarder dans `%USERPROFILE%\.claude\projects`).

## 4. Build
Rien à exporter : `mvn` suffit (JDK 21 Eclipse Adoptium dans le PATH).

## 5. Sauvegarder les sessions du PC
À chaque `/ladybug-cloture complete` (et avant de changer de poste), depuis la racine de `ladybug` :
```powershell
powershell -File .claude\skills\ladybug-modernisation\scripts\sauvegarde-sessions.ps1
```
Les sessions partent en `pc_*.jsonl.gz` dans le dépôt privé, la mémoire du PC dans `memoire-pc/`.
Le script PowerShell n'a **pas encore été testé** sous Windows : au premier essai, vérifier le dossier des sessions (variable `LADYBUG_SESSIONS` pour le forcer).

## Rappel
Les sessions ne se synchronisent pas toutes seules : sauvegarder avant de changer de poste, puis `git pull` dans le dépôt privé.
