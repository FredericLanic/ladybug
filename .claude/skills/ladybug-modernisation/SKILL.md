---
name: ladybug-modernisation
description: État, décisions et plan de la modernisation du jeu Ladybug (Java/Swing/Spring, clone de Pacman). À utiliser quand on travaille sur ce projet : refactoring, patterns, fantômes, niveaux, labyrinthe, tests, réseau, documentation.
---

# Ladybug — modernisation (version courte)

Les règles de travail sont dans `CLAUDE.md`. Ce fichier ne donne que l'état et les pointeurs : **ne lisez une référence que si la tâche en a besoin**, et seulement la partie utile.

## Le projet
≈140 classes, `com.kycox.game`. Écrit par Frédéric pour se perfectionner en Java ; niveau qu'il estime « moyen ». Objectif : un code qu'un développeur extérieur (Jeff) comprend vite, avec des patterns que Frédéric comprend lui-même.

## État (à tenir à jour en une ligne)
- Étapes 0 à 6 et idée I20 terminées (étape 6 : PR A #44, B #46, C #48, D34 #50, D #52, E #54, 29/11/2026). Documentation de fin d'étape 6 à jour (fiches de patterns, tableau de bord, pages, robot, sauvegarde ; mutation 74 %, 403 tests). **En cours : étape 7 (niveaux en fichiers)** → `references/plan/11-etape-07.md`, découpée en 7A à 7F (7F = générateur + validateur de niveaux). 7A (PR #58 : format texte, `LevelParser`, `LevelValidator`, `LevelLoader`) et 7B (PR #61 : 8 niveaux en fichiers, anciennes classes supprimées) faites. 7C faite (PR #63 : `EnumSet<Border>`, `MazeBorderCalculator`). **Prochaine : 7D** (autotiling de `ScreenBlockView`). PR #65 (01/12/2026) : tests de `Score` et `GhostsGroup`, `CheckLevelMap` supprimée (D20) ; mesures du jour : 499 tests avant la PR, couverture 73 %, mutation 78 %. Conception du pouvoir « glisser un mur » consignée (6.7, `decisions.md`), rien codé. Ouverts : I24 partie A (`lastLevel`), rayons IA et vue non unifiés, test Windows D27, D35 (robot dépendant du hasard).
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
