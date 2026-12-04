---
name: ladybug-modernisation
description: État, décisions et plan de la modernisation du jeu Ladybug (Java/Swing/Spring, clone de Pacman). À utiliser quand on travaille sur ce projet : refactoring, patterns, fantômes, niveaux, labyrinthe, tests, réseau, documentation.
---

# Ladybug — modernisation (version courte)

Les règles de travail sont dans `CLAUDE.md`. Ce fichier ne donne que l'état et les pointeurs : **ne lisez une référence que si la tâche en a besoin**, et seulement la partie utile.

## Le projet
≈140 classes, `com.kycox.game`. Écrit par Frédéric pour se perfectionner en Java ; niveau qu'il estime « moyen ». Objectif : un code qu'un développeur extérieur (Jeff) comprend vite, avec des patterns que Frédéric comprend lui-même.

## État (à tenir à jour en une ligne)
- Étapes 0 à 6 et idée I20 terminées. **En cours : étape 7 (niveaux en fichiers)** → `references/plan/11-etape-07.md` (7A à 7E faites, 7F-0 faite (PR #81), 7F-1 faite (PR #87, générateur de niveaux en treillis et outil `LevelGeneratorTool` ; un `generated-N.txt` n'entre dans le jeu qu'une fois renommé `level-N.txt`) ; 7F-3 faite (PR #89 : niveaux inventés après le dernier fichier, téléporteurs, correctif des fantômes régénérés) ; **7 bis en cours** : socle 7 bis.0 fait (PR #91 : `ReachabilityChecker`, `MazeChange`, `OccupancyRule`, `Maze.setWall`, `MazeChangeScheduler`, pas encore branchés dans la boucle de jeu) ; 7 bis.1 faite (PR #93, 03/12/2026 : portes `door: x,y`, pouvoir par niveau `DoorPowerPolicy`, proximité par couloirs, dessin discret, fantômes sans chemin qui se promènent, et corrections du mode lampe : fantômes en fondu, voile sans image) ; 7 bis.5 « chemins cachés » faite (PR #97, 03/12/2026 ; 6.7 et 7F-2 fusionnées) : zones cachées déguisées, cercle de vision, gommes cachées, teinte des portes sur les pierres, générateur avec portes et cachettes (`secretDoors`, `hiddenPockets`, 0 par défaut), 2 commits `[Tests]` ; **7 bis reste ouverte : 7 bis.2 (murs mobiles) et 7 bis.3 (labyrinthe généré) du plan ne sont pas faites ; autres prochaines : voile dès « Niveau I » faite (PR #107, 04/12/2026), ping-pong des téléporteurs corrigé (`FleeLimiter`, marathon : partie 1 jouée, parties 2 à 20 à rejouer)**). Dernières PR : #82 (02/12/2026, Ladybug en boule, fantômes en tube, murs en tube) et #84 (02/12/2026, lumière fixe, fruits et gommes en volume). Conception du pouvoir « glisser un mur » consignée (6.7, `decisions.md`), rien codé. Ouverts : I24 partie A (`lastLevel`), rayons IA et vue non unifiés, test Windows D27, D35 (robot dépendant du hasard). Présentation aperOX de février 2027 faite (PR #104, `doc/aperox/`). Chiffres de santé (tests, couverture, mutation) : `scripts/metrics.py`, pas écrits en dur ici.
- SonarQube Cloud actif (secret `SONAR_TOKEN` créé le 21/11/2026), Quality Gate : couverture du nouveau code ≥ 80 %.

## Pédagogie (à chaque refactoring)
Nommer le pattern, dire pourquoi, montrer un avant / après avec le vrai code. Chaque nouveau pattern a sa fiche `doc/patterns/<pattern>.md` (modèle : `references/pattern-sheet.md`), chaque outil de qualité sa fiche dans `doc/qualite/`.

## Pièges connus
- Builds en Java 21 (voir `CLAUDE.md`).
- Les vues ne lisent que le `GameSnapshot` : pour afficher une info, l'ajouter dans `GameSnapshotFactory`.
- Les vues doivent savoir se dessiner avant le premier battement (fond noir).
- Registre ArchUnit `src/test/resources/archunit-store` : ne jamais le regénérer pour faire passer une nouvelle boucle.
- Le robot peut s'interrompre au scénario Échap si Ladybug perd ses 3 vies : relancer.
- Garder la configuration XML Spring (ne pas proposer `@Configuration`).

## Où trouver le reste
| Besoin | Fichier |
|---|---|
| Détail d'une étape | `references/plan/NN-etape-XX.md` (sommaire : `references/plan/00-vue-d-ensemble.md`) |
| Questions ouvertes | `references/plan/16-questions-ouvertes.md` (ne pas les trancher seul) |
| Décisions prises | `references/decisions.md` |
| Pourquoi une décision | `grep -rn "mot" references/journal/` (sommaire : `references/journal/README.md`) |
| Branches, Graphify, Context7, ordre des étapes | `references/historique.md` |
| Dashboard, pages, PDF, sauvegarde | skill `/ladybug-cloture`, **seulement à la demande de Frédéric** |
| Backlog de l'auteur | `doc/backlog.txt` |
