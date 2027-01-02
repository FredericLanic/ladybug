# Journal : sommaire

Un fichier par jour (`AAAA-MM-JJ.md`). Cherchez avec `grep -rn "mot" journal/` plutôt que de lire un fichier entier.

## 2026-11-17-18.md
- 2026-11-17 / 18 : session de cadrage
- Découverte du projet
- Pourquoi ce projet existe
- La configuration XML
- Méthode de travail
- Objectifs exprimés par Frédéric
- Mode lampe et visibilité
- Le style d'affichage du labyrinthe
- Accessibilité et pédagogie
- Documents produits
- Graphify
- Context7
- Dashboard
- Sauvegarde dans Documents/Claude
- Branche de travail : découverte de `develop`
- Avant l'étape 1, et ajustement de l'étape 0
- Étape 0 lancée (18/11/2026, feu vert : « vas-y, lance l'étape 0 »)
- Divers
- 18/11/2026 (après-midi) : partie de Frédéric et idée de Hammed
- 18/11/2026 (soir) : test T3, Graphify sans IA
- 18/11/2026 (soir) : tests T11, T13 et T7
- 18/11/2026 (soir) : test T4, Context7
- 18/11/2026 (soir) : premier essai du robot (T9), échoué
- 18/11/2026 (soir) : robot relancé (T9), résultat partiel ; pause, Frédéric rentre chez lui
- 18/11/2026 (soir, reprise après « continue ») : T9 et T12 terminés
- 18/11/2026 (soir, dans le train) : partie T10 et /doctor
- 18/11/2026 (soir) : étape 0 terminée (T15, T16)
- 18/11/2026 (soir) : une branche par étape
- 18/11/2026 (soir) : tests unitaires d'abord, ou l'étape prévue ?
- 18/11/2026 (soir, à la maison) : lancement de l'étape 1
- 18/11/2026 (nuit) : écran du jeu et labyrinthe coupé
- 18/11/2026 (nuit) : partie « après étape 1 » et sondes de log

## 2026-11-19.md
- 2026-11-19 (suite de la session de cadrage)
- 19/11/2026 (nuit) : IntelliJ IDEA Ultimate activé
- 19/11/2026 (nuit, suite) : analyse détaillée de 3.1, 3.2 et 3.4 (lecture seule)
- 19/11/2026 : réponses de Frédéric et commit 3.1
- 19/11/2026 : sondes de log (3.4), robot et doc « Stratégie de tests autonomes »
- 19/11/2026 : dashboards locaux
- 19/11/2026 : PR #16, premier lot de l'étape 3
- 19/11/2026 : analyse de 3.5.1 (lecture seule)
- 19/11/2026 : 3.5.1a commité, 3.5.1b (planificateur en battements)
- 19/11/2026 : 3.5.1c (super-pouvoir en battements)
- 19/11/2026 : 3.5.1d (messages en battements)
- 19/11/2026 : 3.5.1e, fin de 3.5.1
- 19/11/2026 : analyse de l'étape 2 (lecture seule)
- 19/11/2026 : étape 2 avec Spring Boot, 2.1
- 19/11/2026 : 3.5.2 (golden master), analyse et décisions
- 19/11/2026 : préparation de 3.5.3 (touches, manette, son)
- 19/11/2026 : 3.5.4 (CI sur trois systèmes)
- 19/11/2026 : 3.5.5 (PIT)

## 2026-11-20.md
- 20/11/2026 (suite) — résumé des choix techniques, GitHub, workflow de release revu en avance
- 20/11/2026 (suite) — étape 4 : analyse, puis 4.1 (boucle hors du modèle)
- 20/11/2026 (suite) — étape 4, deuxième PR : 4.4 (couper `ScreenData`)
- 20/11/2026 (suite) — 4.5 (état du niveau / préférences locales)
- 20/11/2026 (suite) — 4.6 (`GameSnapshot`), en trois commits
- 20/11/2026 (suite) — fin de l'étape 4 : robot, Graphify, PR 2
- 20/11/2026 (suite) — D25 (effet de la vie gagnée)
- 20/11/2026 (suite) — mode debug : destination des fantômes
- 20/11/2026 (suite) — test sous Windows
- 20/11/2026 (suite) — publication de la 0.8.0
- 20/11/2026 (suite) — étape 5 : analyse, 5.1, D26

## 2026-11-21.md
- 21/11/2026 — étape 5 bis en autonomie (ArchUnit, JaCoCo, SonarQube Cloud)

## 2026-11-22.md
- 22/11/2026 — démo du bot, bug du téléporteur
- 22-23/11/2026 — I20 : le salon (20.1 à 20.3)

- 26/11/2026 — I20 : 20.3 ter, 20.4 (appareil → personnage, bandeau), 20.5.1-2
- 27/11/2026 — I20 : 20.5.3, règle C57 (manette perdue en partie)
- 28/11/2026 — I20 : bilan, démo du bot, PR #40 fusionnée
- 28/11/2026 — Étape 6 PR A : tests de vitesse (6.0), stratégies de déplacement (6.1), PR #44 fusionnée
- 28/11/2026 — Étape 6 PR B : politique de vitesse (6.2a), PR #46 fusionnée
- 29/11/2026 — Étape 6 PR C : I24 (maxDifficultyLevel), rage 6.2b, dette D34, PR #48 fusionnée
- 29/11/2026 — Dette D34 résolue : sensibilité des fantômes par niveau (20 → 70 %), PR #50 fusionnée
- 29/11/2026 — Étape 6 PR D : Perception et VisibilityRule (6.3 + 6.4), rayons non unifiés, PR #52 fusionnée
- 29/11/2026 — Étape 6 PR E (fantômes en XML) : étape 6 terminée, fiches de patterns Strategy, Decorator, Composition, Specification, Null Object
- 29/11/2026 — Conception du pouvoir « glisser un mur » (6.7) : cycle, coût de 2 cases, couloirs cachés, debug
- 29/11/2026 — Derniers ajustements de la documentation : mutation 74 %, robot 177 statuts, tableau de bord et pages à jour
- 01/12/2026 — Tour guidé du code, mesure des tests (499 tests, mutation 78 %) et PR #65 : tests de Score et GhostsGroup, CheckLevelMap supprimée ; décision : 4 documents à jour à chaque PR
- 02/12/2026 — Étape 7D : autotiling de LinesRendering en table de règles (PR #69), golden des 4 rendus, 551 tests
- 02/12/2026 — Étape 7E-1 : thème du labyrinthe réglable en XML (PR #71) ; lampe en cercle lisse décidée pour 7E-3
- 02/12/2026 — Étape 7E-2 : image pré-rendue des murs (PR #73) ; dégradé de la lampe proposé pour 7E-3
- 02/12/2026 — Étape 7E-3 : lampe en cercle lisse avec dégradé (PR #75) ; 7E terminée, reste 7F
- 02/12/2026 — Étape 7F : conception du générateur (treillis, 21 × 15, outil + niveaux en partie) ; affichage du mur glissant pour 6.7
- 02/12/2026 — CI : build rapide pour les PR de documentation (PR #78 et #79)
- 02/12/2026 — Clôture : PR #81 (7F-0) et #82 (volume des personnages et des murs) fusionnées
- 02/12/2026 — Rendu des sprites : lumière fixe, fruits et gommes en volume (PR #84)
- 02/12/2026 — Étape 7F-1 : générateur de niveaux en treillis (PR #87)
- 03/12/2026 — 7F-3 : niveaux inventés, téléporteurs, bug des fantômes au niveau 16 (à reprendre)
- 03/12/2026 — Clôture 7F-3 : bug du niveau 16 corrigé (PR #89 fusionnée)
- 03/12/2026 — 7 bis.0 : socle du labyrinthe dynamique (PR #91 fusionnée)
- 03/12/2026 — Étape 7 bis.1 : portes (distance par couloir, affichage discret, fantômes jamais bloqués), idée zone cachée derrière porte gardée
- 03/12/2026 — Clôture 7 bis.1 : portes et corrections du mode lampe (PR #93)
- 03/12/2026 — Clôture 7 bis.5 : chemins cachés, générateur avec portes et cachettes (PR #97)
- 04/12/2026 — Idée I28 (plusieurs Ladybug, Ladybug rouge, coopération) et règle des fonctions désactivables par cible (PR #101)
- 04/12/2026 — Présentation aperOX de février 2027 : 34 pages, Claude Code en retour d'expérience, code avant/après (PR #104)
- 04/12/2026 — Voile de la lampe dès « Niveau I » (PR #107)

## 2026-12-05.md
- 05/12/2026 — Sauvegarde et partage des conversations (PR #110 et #111)
- 05/12/2026 (suite) — Sauvegarde des sessions, PR #112 à #116
- 05/12/2026 (fin) — Parité Mac et PC, PR #117 et #118
- 05/12/2026 — PC : audit des instructions, mémoire commune, Python (PR #120 et #121)
- 05/12/2026 (fin de soirée) — Mac : reprise des PR du PC (#119 à #122)
- 05/12/2026 (nuit) — PC : garde-fou des scripts de mémoire (PR #124)

## 2026-12-07.md
- 06-07/12/2026 — PC : article REX « Moderniser Ladybug avec Claude Code » et images
- 07/12/2026 — PC : aperOX, vraies images de la lampe et des portes
- 07/12/2026 — PC : aperOX, captures de Claude Code et plan B de la démo
- 07/12/2026 — PC : aperOX, commande de la démo pour Windows
- 07/12/2026 — PC : clôture complète de la session aperOX
- 07/12/2026 — PC : fin de 7 bis (7 bis.2 mise de côté, 7 bis.3 close + Builder, idée I29)
- 07/12/2026 — PC : marathon des téléporteurs, scripts en parallèle Mac/PC, marathon de nuit sur GitHub
- 07/12/2026 — PC : documents republiés sur le compte perso, clôture complète
- 08/12/2026 — PC : marathon manuel 20/20 OK, aide-mémoire des commandes, doc/_archives, /doctor et CLAUDE.md allégé
- 08/12/2026 — PC : étape 8 terminée (D29 soldée, paquets maze et body.action, ARCHITECTURE.md, package-info, README, graphe Graphify final), 8.5 reportée ; clôture complète
- 08/12/2026 — PC : cadrage 4 objectifs, 0.9.0 publiée depuis develop, prototype FPS en raycasting (PR #156), fiche raycasting (PR #157)
- 08/12/2026 — PC : 8.5a et 8.5b (AWT et son sortis du futur cœur), PR #159 à #162 ; erreur de comptage des tests à corriger (1026, pas 1144)
- 09/12/2026 — PC : 8.5b terminée (PR #163), script couverture-branche et règle « Sonar à chaque PR » (PR #164) ; clôture complète, 1038 tests
- 09/12/2026 — PC : 8.5c-5 à 8.5e (PR #174 à #188) : cœur sans Spring, modules `ladybug-core` / `ladybug-spring` / `ladybug-desktop`, XML commun, CodeQL sans analyse pour la doc, Marathon 20/20 ; étape 8.5 terminée ; clôture complète, 1152 tests
- 09/12/2026 — PC : I24 partie A (PR #190, victoire au niveau 30), 1164 tests ; Swing après I17 à confirmer ; clôture complète
- 10/12/2026 — PC : mutation du cœur 65 → 87 % (PR #195), clôture complète, 1383 tests
- 10/12/2026 — PC : serveur web (I26) cadré, avancé avant I17b et conçu (PR #197 à #199) ; clôture complète, 1383 tests
- 10/12/2026 — PC : W1, module `ladybug-protocol` (PR #201), clôture légère, 1416 tests
- 10/12/2026 — PC : W2a à W3 (PR #202 à #205), puis W4a commencée (3 commits sur branche) ; clôture complète
- 10/12/2026 — PC : W4a terminée (PR #206), doc du serveur web, clôture légère, 1482 tests
- 10/12/2026 — PC : clôture complète après W4a (PR #207), 1482 tests
- 11/12/2026 — PC : W4b terminée (PR #209), mode debug, `ladybug.startLevel`, couloir caché corrigé, clôture légère, 1489 tests
- 11/12/2026 — PC : W4c (PR #211), réseau mesuré, W4 terminée, clôture légère
- 11/12/2026 — PC : clôture complète après W4 (develop 70159ae)
- 11/12/2026 — PC : W6a salle d’attente web (PR #214) et nouveaux noms des fantômes (PR #215), réseau local validé, comptes remis à plus tard, clôture légère

## 2026-12-12.md
- 12/12/2026 — PC : essai à deux PC, W6b bouton « Prêt » (PR #218), clôture légère
- 12/12/2026 — PC : lampe filtrée par le serveur (PR #220), bannières bureau et serveur (PR #221), clôture légère
- 13/12/2026 — PC : salle d’attente allégée, cadre au centre (PR #223), clôture légère
- 13/12/2026 — PC : plan du menu et des sessions (PR #225), S1 plusieurs parties (PR #226), clôture légère
- 13/12/2026 — PC : S2 protocole version 3 (PR #228), clôture légère
- 13/12/2026 — PC : S3 solo, sessions à code et réglages (PR #230), clôture légère
- 13/12/2026 — PC : S4 partie commune permanente (PR #232), clôture légère
- 13/12/2026 — PC : S5 menu web (PR #234), clôture légère
- 13/12/2026 — PC : S6 Solo et « Quitter » (PR #237), jar du serveur (PR #236), clôture légère
- 13/12/2026 — PC : S7 Multijoueur web (PR #239, #240, #241), clôture légère
- 13/12/2026 — PC : S8, fin de « menu et sessions », essai à deux PC réussi
- 13/12/2026 — PC : README en anglais (PR #243), noms des fantômes (PR #244), clôture complète, 1555 tests
- 14/12/2026 — PC : menu d'accueil web animé (PR #247), retours de test (PR #248), clôture complète
- 14/12/2026 — PC : images dans le cœur (#251), sons du web (#252), démarrage au clic et menu centré (#253), clôture légère
- 14/12/2026 — PC : jeu en anglais (par défaut) et en français, web et bureau (#255, #256), clôture légère
- 14/12/2026 — PC : plusieurs Ladybug, tranche 3 réseau et web (#260), clôture légère
- 15/12/2026 — PC : plusieurs Ladybug, tranches 4 et 5 (#262 à #274), sons du web
- 16/12/2026 — PC : sons libres CC0 (#276, #277), vies des joueurs (#278), tags des tests (#279), clôture complète
- 17/12/2026 — PC : mise en ligne sur Render (W8, #281 à #287), débit mesuré, piste B (images en différence) cadrée
- 19/12/2026 — PC : images en différence (#288), tampon de lecture (#291), scan du projet terminé (#292 à #303), clôture complète, plus de Pac-Man ni des anciens noms de fantômes
- 20/12/2026 — PC : tranche 6, règles de la salle dans le cœur (6b)
- 22/12/2026 — PC : menu du bureau et salles comme la page web (#328, #329), clôture légère
- 22/12/2026 — PC : menu dès le lancement, Paramètres sous le menu (#331 à #335), clôture complète
- 26/12/2026 — PC : menus à la souris (#337 à #339), coller le code (Ctrl+V, Cmd+V), marathon coupé depuis le 21/12, clôture complète
- 29/12/2026 — PC : départ commun web et bureau (#347, protocole 12), salle « Prêt », code requis (#341 à #347), clôture complète
- 29/12/2026 — PC : manette sur le web, intro C'hoari Kylo au bureau et sur le web (#349 à #352), clôture complète
- 30/12/2026 — PC : menu du bureau (#362 à #365), essai du bureau sur Render (#366), clôture complète
- 31/12/2026 — PC : Android, le jeu sur l’A06 puis au doigt avec pause (#374, #375), A4d reportée, clôture complète
- 01/01/2027 — PC : finitions Android A5 (#379 à #385) : sons, vibration, icône, intro ; clôture d'A5g
- 02/01/2027 — PC : nouvelles musiques toutes versions (#388), musique d'ambiance (#387), clôture complète
