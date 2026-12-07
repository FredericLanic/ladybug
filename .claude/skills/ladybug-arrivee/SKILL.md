---
name: ladybug-arrivee
description: Début de session Ladybug sur un poste (Mac ou PC) : pull de ladybug et du dépôt privé, échange de la mémoire, point rapide. Seulement quand Frédéric tape /ladybug-arrivee.
disable-model-invocation: true
---

# Arrivée sur un poste

Lancé par Frédéric avec `/ladybug-arrivee`, en début de session. Toutes les commandes se lancent **depuis la racine du dépôt `ladybug`**. Pas de sous-agent : quelques commandes courtes suffisent.

Ce skill vaut feu vert pour ces commandes seulement (pull, changement vers `develop`, script de mémoire). Rien d'autre : pas de branche, pas de build, pas de commit dans `ladybug`.

## 1. Vérifier le dépôt `ladybug`
- `git status --short` : s'il reste des modifications non commitées, **arrêtez-vous** et listez-les à Frédéric. Ne rien écraser, ne rien remiser (`stash`).
- Si la branche courante n'est pas `develop`, revenez-y (`git switch develop`). Si c'est une branche déjà fusionnée, proposez de la supprimer (`git branch -d`, jamais `-D`).

## 2. Mettre à jour `ladybug`
`git pull -q` sur `develop`.

## 3. Mettre à jour le dépôt privé et la mémoire
Le script de mémoire fait lui-même le `git pull` de `../ladybug-memoire-privee`, puis échange les fiches dans les deux sens :
- **Mac** : `sh .claude/skills/ladybug-modernisation/scripts/sauvegarde-sessions.sh --arrivee`
- **Windows** : `powershell -ExecutionPolicy Bypass -File .claude\skills\ladybug-modernisation\scripts\sauvegarde-sessions.ps1 -Arrivee`

Si le script échoue (dépôt privé absent, dossier de sessions introuvable), donnez le message à Frédéric et renvoyez vers `doc/demarrage-windows.md`. Si le script annonce des fiches modifiées sur les deux postes, citez-les : la version locale a été gardée, l'autre est dans l'historique Git du dépôt privé.

## 4. Point rapide à Frédéric
Quelques lignes, pas plus :
- dernier commit de `develop` et dernière PR fusionnée (`git log -1 --oneline`) ;
- fiches de mémoire reçues et envoyées, conflits éventuels ;
- étape en cours : la ligne « État » du `SKILL.md` de `ladybug-modernisation` (lire seulement cette ligne, avec `grep -n "En cours"`).

Puis demandez à Frédéric sur quoi il veut travailler.
