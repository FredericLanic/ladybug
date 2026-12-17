---
name: ladybug-modernisation
description: État, décisions et plan de la modernisation du jeu Ladybug (Java/Swing/Spring, jeu de labyrinthe). À utiliser quand on travaille sur ce projet : refactoring, patterns, fantômes, niveaux, labyrinthe, tests, réseau, documentation.
---

# Ladybug — modernisation (version courte)

Les règles de travail sont dans `CLAUDE.md`. Ce fichier ne donne que l'état et les pointeurs : **ne lisez une référence que si la tâche en a besoin**, et seulement la partie utile.

## Le projet
`com.kycox.game` (nombre de classes et de lignes : `scripts/metrics.py`). Écrit par Frédéric pour se perfectionner en Java ; niveau qu'il estime « moyen ». Objectif : un code qu'un développeur extérieur (Jeff) comprend vite, avec des patterns que Frédéric comprend lui-même.

## État (à tenir à jour en une ligne)
- Étapes 0 à 8 et idée I20 terminées (7, 7 bis et 8 closes le 08/12/2026). **Cadrage du 08/12 : quatre objectifs (LAN, back + front web, Android, FPS avec plan du labyrinthe), libGDX commun, WebSocket partout. Ordre : nouvelle version → prototype FPS en raycasting Swing → 8.5 (cœur sans Spring, rouverte) → I17 → I27 → étape 9 → I18 → I26** → `references/plan/15-etape-10.md`. **En cours : 8.5 ; 8.5a, 8.5b et 8.5c terminées le 09/12 (PR #159 à #174) : le futur cœur n'a plus ni AWT, Swing, `javax.sound` ni Spring, registre gelé supprimé (`CoreIndependenceTest`, règle ordinaire), paquet `spring` pour les assemblages. Rangement fait (PR #176). Prochaine : 8.5d (trois modules Maven : `ladybug-core`, `ladybug-spring`, `ladybug-desktop`), 8.5d faite (PR #178, #180, #182, #184 : frontière, pom parent, `modules/ladybug-core` sans Spring ni Swing, `modules/ladybug-spring` avec le XML commun)  ; 8.5e faite (PR #186 : vérifications, CodeQL sans analyse pour la doc), **étape 8.5 terminée**. I24 terminée le 09/12 (partie A : `lastLevel`, victoire au niveau 30, PR #190). Prochaine : I17 (client libGDX), cadrée le 09/12 : socle `ladybug-desktop`, modules `ladybug-swing` et `ladybug-libgdx`. I17a terminée le 10/12 (PR #193, 1198 tests). PR #195 (10/12) : tests du cœur, PIT 87 %, 1383 tests. Serveur web (I26) cadré le 10/12 et avancé avant I17b : W1 faite (PR #201, module `ladybug-protocol`), W2a faite (boucle commune, joueurs connectés, visibilité et sons dans le cœur), W2b faite (module `ladybug-server`, partie complète sans écran), W3 faite (WebSocket, une partie), W4a faite (PR #206, front web jouable, `doc/serveur-web.md`), W4b faite (PR #209, front fluide, mode debug, `ladybug.startLevel`), W4c faite (PR #211), W4 terminée, W6a faite (PR #214, salle d’attente à une salle, avant les comptes ; W5 remise à plus tard), W6b faite (PR #218, bouton « Prêt », essai à deux PC réussi), W9a faite (PR #220, lampe filtrée par le serveur), bannières de démarrage (PR #221), salle d’attente allégée faite (PR #223), menu et sessions web (S1 à S8, avant W7) : S1 faite (PR #226, plusieurs parties sur le serveur), S2 faite (PR #228, protocole 3), S3 faite (PR #230, solo, sessions à code, réglages par partie), S4 faite (PR #232, partie commune permanente hors limite, lecture seule reportée en S5), S5 faite (PR #234, menu web, Paramètres, Crédits ; la salle reste sous « Multijoueur »), S6 faite (PR #237, Solo, « Rejouer » et « Quitter » ; jar du serveur, PR #236), S7 faite (PR #239 à #241, Multijoueur, partie commune en lecture seule, écran retouché ; essai à deux PC réussi), S8 faite, menu et sessions terminés ; menu d’accueil retouché le 14/12 (PR #247 et #248 : menu centré et animé, masqué en jeu, Échap pour quitter, lampe par la case à plusieurs et au hasard dès le niveau 4 en solo, Ladybug en relief) ; images dans le cœur (PR #251), sons du web (PR #252), niveau affiché dès le clic et menu centré (PR #253) ; jeu en anglais (par défaut) et en français, web et bureau (PR #255) ; prochaine : plusieurs Ladybug à l'écran (questions puis plan), puis le reste de W7, `references/plan/15b-i26-serveur-web.md` ; I17b en attente.** Étape 8 : D29 soldée (registre ArchUnit à 0 boucle, paquets `maze` et `body.action`), `ARCHITECTURE.md` et `package-info.java`, README à jour, graphe Graphify final comparé à l'étape 0. Bilan de 7 : 7A à 7F-3 (générateur `LevelGeneratorTool`, niveaux inventés, téléporteurs) ; 7 bis : socle 7 bis.0 (branché par les portes), portes 7 bis.1, chemins cachés 7 bis.5 ; 7 bis.2 (murs mobiles) mise de côté, le labyrinthe qui change en pleine partie devient l'idée I29. Marathon des téléporteurs : **chaque nuit sur GitHub** (`marathon.yml`, PR #135) ; 20 parties sur 20 OK le 07/12. Ouverts : rayons IA et vue non unifiés, D27 (test Windows), D35 (robot dépendant du hasard), D36 (son de téléportation joué hors partie, à confirmer). Présentation aperOX terminée (PR #104, puis #128 à #130 : 35 pages, `doc/aperox/`) ; reste à répéter la démo. **Plusieurs Ladybug : tranches 1 à 5 fusionnées (PR #258 à #272, le 15/12) : salle sans choix de couleur, Ladybug sans joueur à l'ordinateur, pilote, vies de tous au bandeau, protocole 8 ; prochaine : tranche 6, le bureau Swing (voir `references/plan/15c-plusieurs-ladybug-tranche-5.md`). Le 16/12 : sons libres CC0 (PR #276, #277), vies réservées aux personnages des joueurs, protocole 10 (PR #278), tags `functional`, `integration`, `architecture` sur les tests (PR #279).** Dernière PR et chiffres de santé : `git log` et `scripts/metrics.py`, pas écrits en dur ici. **Mise à jour du 17/12/2026 : W8 (mise en ligne sur Render) terminée (PR #281 à #287) ; en cours : W10, images en différence (piste B), branche `etape-w10-delta`, B1 faite, B2 à faire (`references/plan/15b-i26-serveur-web.md`).**
- SonarQube Cloud actif (secret `SONAR_TOKEN` créé le 21/11/2026), Quality Gate : couverture du nouveau code ≥ 80 %.

## Pédagogie (à chaque refactoring)
Nommer le pattern, dire pourquoi, montrer un avant / après avec le vrai code. Chaque nouveau pattern a sa fiche `doc/patterns/<pattern>.md` (modèle : `references/pattern-sheet.md`), chaque outil de qualité sa fiche dans `doc/qualite/`.

## Pièges connus
- Builds en Java 21 (voir `CLAUDE.md`).
- Les vues ne lisent que le `GameSnapshot` : pour afficher une info, l'ajouter dans `GameSnapshotFactory`.
- Les vues doivent savoir se dessiner avant le premier battement (fond noir).
- Règle ArchUnit « aucune boucle entre packages » : plus de registre (dette D29 soldée le 08/12/2026). Ne jamais la geler ni l'assouplir pour faire passer une boucle ; déplacer le code.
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
