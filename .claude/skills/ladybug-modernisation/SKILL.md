---
name: ladybug-modernisation
description: État, décisions et plan de la modernisation du jeu Ladybug (Java/Swing/Spring, clone de Pacman). À utiliser quand on travaille sur ce projet : refactoring, patterns, fantômes, niveaux, labyrinthe, tests, réseau, documentation.
---

# Ladybug — modernisation (version courte)

Les règles de travail sont dans `CLAUDE.md`. Ce fichier ne donne que l'état et les pointeurs : **ne lisez une référence que si la tâche en a besoin**, et seulement la partie utile.

## Le projet
`com.kycox.game` (nombre de classes et de lignes : `scripts/metrics.py`). Écrit par Frédéric pour se perfectionner en Java ; niveau qu'il estime « moyen ». Objectif : un code qu'un développeur extérieur (Jeff) comprend vite, avec des patterns que Frédéric comprend lui-même.

## État (à tenir à jour en une ligne)
- Étapes 0 à 6 et idée I20 terminées. **En cours : étape 7 (niveaux en fichiers)** → `references/plan/11-etape-07.md`. Faites : 7A à 7F-3 (générateur `LevelGeneratorTool`, niveaux inventés, téléporteurs) ; en **7 bis**, le socle 7 bis.0 (pas encore branché dans la boucle de jeu), les portes 7 bis.1 et les chemins cachés 7 bis.5 ; voile dès « Niveau I » (PR #107). 7 bis.2 (murs mobiles) mise de côté et 7 bis.3 close (couverte par 7F-3, plus le Builder de `GeneratorSettings`) le 07/12 ; le labyrinthe qui change en pleine partie devient l'idée I29. Marathon des téléporteurs : il tourne **chaque nuit sur GitHub** (`marathon.yml`, PR #135 ; premier lancement de nuit retardé de ~10 h par GitHub) ; lancé à la main le 07/12 : **20 parties sur 20 OK** → l'étape 7 peut être close (décision de Frédéric). Ouverts : I24 partie A (`lastLevel`), rayons IA et vue non unifiés, D27 (test Windows), D35 (robot dépendant du hasard). Présentation aperOX terminée (PR #104, puis #128 à #130 : 35 pages, `doc/aperox/`) ; reste à répéter la démo. Dernière PR et chiffres de santé : `git log` et `scripts/metrics.py`, pas écrits en dur ici.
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
