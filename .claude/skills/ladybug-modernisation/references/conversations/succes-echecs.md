# Succès, échecs et leçons

## Succès
- **Version 0.8.0 publiée** (20/11) : essai à blanc d'abord, puis vraie publication.
- **Filet de tests** : de 0 test à plus de 950, golden master, robot qui joue seul, marathon 20 × 50 niveaux.
- **Qualité outillée** : ArchUnit, JaCoCo (65,7 % au départ), SonarQube Cloud, PIT.
- **Étapes 4, 5, 5 bis et 6 terminées** sans changement de comportement (refactorings purs vérifiés).
- **Rendu** : autotiling, image pré-rendue, lampe en cercle lisse, personnages en volume.
- **Générateur de niveaux** en treillis (7F-1) et chemins cachés (7 bis.5).
- **aperOX** : premier jeu de diapositives en JSON et PDF (04/12).

## Échecs et pièges
- **Ping-pong dans un tunnel** (22/11 puis 04/12) : Ladybug (ou le robot) fait demi-tour sans fin entre deux téléporteurs. Un premier correctif en laissait apparaître un autre au niveau 21 ; la règle a dû être assouplie. Parties 2 à 20 du marathon encore à rejouer.
- **Écran figé pendant une nuit de démo** (22/11) : cause trouvée dans le journal du jeu (téléportation), jeu pourtant vivant.
- **Quality Gate Sonar en échec** (28/11) : couverture du nouveau code 79,5 % pour 80 % demandés. Ajout de 7 tests.
- **Le robot s'interrompt** au scénario Échap quand Ladybug perd ses 3 vies pendant les tests de touches. Pas un bug du jeu.
- **Flèches qui pilotent Ladybug alors que le salon donne une manette** (26/11) : partie lancée depuis la présentation, sans table de répartition.
- **Fusion de `master` dans `release-0.8.0`** : `--theirs` désigne `master` dans ce sens, et `master` ajoutait un second `<scm>` au `pom.xml`.
- **Manette Xbox sans fil KO sous Windows** (seule la filaire marche), dette D27.
- **Critère de test faux** : « nombre de couleurs » remplacé par l'écart type de la luminosité.
- **Fins de ligne CRLF** perdues lors d'un renommage par script, rétablies après coup.
- **Chrome via l'extension refuse `file://`** ; le PDF veut des chemins absolus.

## Leçons
- Vérifier la cause dans le journal du jeu avant de conclure à un bug.
- Un refactoring pur se prouve avec le golden master, pas à l'œil.
- Une conception difficile (générateur) a gagné à être refaite avec Opus après une première version avec Sonnet.
- Un correctif qui en fait apparaître un autre signale une règle trop stricte : l'assouplir plutôt que d'empiler.

## Ajouts du 05/12
- **Succès** : dépôt privé créé, 33 sessions et 17 fiches de mémoire sauvegardées, scripts Mac et PC.
- **Échec** : accents illisibles dans le script PowerShell (sans BOM) ; `git add -A` qui embarque des fichiers non suivis étrangers. Leçon : ajouter les fichiers par chemin ; un `.ps1` avec accents s'enregistre en UTF-8 avec BOM.
- **Succès** : audit des règles sous Opus (contradictions, noms d'outils périmés, dépendances au Mac), tout corrigé en une PR (#118) et testé dans le scratchpad.
- **Reste** : premier essai sous Windows.
- **Succès (PC)** : premier essai sous Windows réussi (build, sauvegarde, accents) ; mémoire commune échangée dans les deux sens (PR #120), scripts `.ps1` et `.sh` testés sur 5 cas.
- **Pièges (PC)** : Windows refuse `powershell -File` sans `-ExecutionPolicy Bypass` ; `python3` y est un faux raccourci vers le Microsoft Store (PR #121) ; le compte Claude du PC ne voit pas les pages claude.ai.
- **Succès** : les deux postes travaillent en parallèle sans se gêner (PR #120 à #122 du PC reprises sur le Mac sans conflit) ; la mémoire est commune.
- **Échec évité** : le faux `python` de Windows (Microsoft Store) avait été anticipé puis corrigé côté PC (PR #121).
- **Échec évité (PC)** : la mémoire d'un autre projet (par exemple professionnel) aurait pu partir dans le dépôt privé si le script était lancé hors de ladybug ; garde-fou ajouté (PR #124).
- **Succès (07/12)** : article REX « Moderniser Ladybug avec Claude Code » rédigé par Claude (Claude Doc, PDF, HTML), avec trois images faites à partir de captures du jeu à jour.
- **Piège (07/12)** : le robot de captures ne tourne que sur Mac (osascript) ; sous Windows, un petit outil `java.awt.Robot` a suffi. Le site d'OXiane bloque la lecture automatique (403).
- **Succès (07/12)** : aperOX complétée sur le PC (PR #128 à #130) : vraies images de la lampe et des portes dessinées hors écran par le code du jeu, captures de Claude Code (pages 3, 7, 12), page « plan B », commande de démo Windows testée telle qu'affichée.
- **Piège (07/12)** : Claude ne peut pas piloter sa propre fenêtre ; les captures de l'application se font par PowerShell, au bon moment (capture différée pour une question). Le générateur PDF d'OX Slides veut le Chrome installé (`PUPPETEER_EXECUTABLE_PATH`).
- **07/12, échecs** : durée du marathon mal estimée (2 min annoncées, 25 à 50 min réelles sur PC : chiffre repris d'un marathon Mac interrompu) ; commit poussé sur une PR déjà fusionnée (#134), rattrapé par #135. Leçon : vérifier qu'une PR est ouverte avant de pousser dessus.
- **07/12, succès** : 5 parties du marathon sur 5 OK (50/50 niveaux, aucun ping-pong) ; essais GitHub verts du premier coup.
- **08/12, succès** : marathon complet sur GitHub, 20 parties sur 20 OK (50 niveaux chacune), lancé à la main.
- **08/12, leçon** : une planification GitHub toute neuve peut sauter ou retarder son premier lancement (ici ~10 h) ; regarder `gh run list --event schedule` avant de chercher une panne.
- 08/12/2026 succès : D29 résolue en petites PR (53 → 22 → 5 → 2 → 0), golden master inchangé. Échecs évités : `sed -i` retire les CRLF (utiliser `perl -pi`) ; `graphify-out/` refusé en lecture, copie manuelle par Frédéric.
- 08/12/2026 succès : prototype FPS en Swing (raycasting DDA) jugé « vraiment bien » après trois retours de test (minimap, FOV 90°, fantômes vectoriels). Leçon : publier depuis develop (pas de master, develop protégée) avec -DpushChanges=false ; Sonar a trouvé S6218 et S3078 sur du code neuf.
- 09/12/2026 échec : Sonar a refusé #162 puis #163 (classe déplacée = nouveau code, `catch` non testé). Leçon : script `couverture-branche` avant chaque push ; changer la liste des paquets d'une règle ArchUnit gelée crée un nouveau registre (retirer l'ancien).
- 09/12/2026 succès : 8.5d en trois PR (#178 à #185) puis 8.5e : le cœur compile sans Spring ni Swing, 1152 tests, PIT 65/85/88 % par module, Marathon 20/20. Frédéric a limité l'exception de couverture « classe déplacée » au rendu visuel ; le rapport JaCoCo agrégé a évité de perdre la couverture du cœur.
- 09/12/2026 échec : 4 mesures PIT pour comprendre l'échec du desktop (`MazeBordersGoldenTest` lisait la photo par chemin relatif) ; Frédéric : « je consomme des tokens ». Leçon : lire la cause dans le journal PIT avant de relancer. CodeQL avancé refusé tant que la configuration par défaut est active.
- 10/12/2026 succès : mutation du cœur 65 → 87 % en une session à part, cibles tirées du rapport PIT (`mutations.xml`) et non du code ; les journaux d'événements du jeu sont maintenant vérifiés par des tests.
- 10/12/2026 échec : amélioration « minuteur du super-pouvoir » proposée sans vérifier qui utilisait `SimpleTimer` ; fausse, corrigée en PR #199. Leçon : un `grep` des usages avant de proposer.
- 10/12/2026 leçon : un module dont `ladybug-swing` ne dépend pas manque au rapport JaCoCo agrégé, et `couverture-branche` passait sans le signaler ; repéré à la préparation de W1, avant la PR. À refaire pour `ladybug-server` (propriété Sonar).
- 10/12/2026 leçon : avec TypeScript, « n'envoyer que quand la touche change » (ignorer la répétition) perdait une flèche tenue à chaque début de niveau ; repéré à la relecture, un test le fige.
- 10/12/2026 leçon : une CI qui ne construit pas le front partout (`-Dskip.npm`) doit être essayée en local avec la même option avant de pousser ; le build complet ne voyait pas l'échec Windows.
- 11/12/2026 leçon : les tests avec un faux PixiJS ne voient ni un `.gif` illisible ni des traits mal raccordés ; c’est l’œil de Frédéric qui a trouvé les coins doublés et le couloir caché. Faire jouer le navigateur à une scène précise avant de conclure.
- 11/12/2026 succès : mesurer avant de coder a évité d’écrire un envoi des différences entre images, la compression faisait déjà le travail.
- 11/12/2026 leçon : certains Wi-Fi isolent les appareils ; le partage de connexion d’un téléphone a permis de jouer entre le PC et le Mac.
- 12/12/2026 leçon : l’essai à deux postes a révélé un défaut que les tests ne pouvaient pas voir (3 s pour choisir un personnage).
- 13/12/2026 : la page web est embarquée dans le jar du serveur (reconstruire pour voir un changement) ; un Vite resté ouvert fait échouer `npm ci` (EPERM).
- 13/12/2026 : contexte Spring enfant réussi avec le XML existant, à condition d’exclure le paquet serveur du scan et d’y remettre un résolveur de `${…}`.
- 13/12/2026 : des doublures de test cachaient un appel à une partie déjà fermée ; seul l’essai de bout en bout l’a montré.

## Ajouts du 14/12
- Réussi : des remarques notées une à une pendant le test, puis un seul « vas-y » et des commits séparés par sujet.
- Piège : le serveur lancé par Frédéric verrouille le jar ; vérifier dans une copie temporaire (`git worktree`) sans l'arrêter.
- Piège : un salon annoncé avant la première image de la partie fait sauter le menu (`countdownEnded`).
- Leçon : essayer à l'écran la fin du décompte et la fin de partie, pas seulement les états stables.
- Piège : après le décompte web, le serveur attendait encore 2,5 s en présentation avant la musique ; une première explication l'avait manqué.
- Piège : deux tables de traduction aux mêmes clés comptent comme du code dupliqué pour Sonar ; une seule table `[anglais, français]` évite cela.
- Piège : avec plusieurs beans `Ladybug` dans le XML, le serveur ne démarre pas (injections d'un seul bean) ; seul un essai réel l'a montré, comme le bandeau coupé en fenêtre étroite.

## Idées à mettre dans l'aperOX (demandées par Frédéric, 15/12)
- **Modification du calcul du plus court chemin** : `Dijkstra` (récursif, copie le labyrinthe, 3 à 250 µs) remplacé par `DistanceMap` (parcours en largeur, tableaux d'entiers, 0,4 à 9 µs) ; un seul calcul sert à tous ceux qui visent la même cible ; le journal de partie est resté identique, preuve que le comportement n'a pas changé.
- **Analyse par l'IA** : l'IA a mesuré avant de décider (peur du « lag » : 1 % d'un battement seulement) et a trouvé un défaut de conception par la mesure (demi-tour des fantômes partout : solo trop dur, niveau 2 atteint 11 fois sur 20 au lieu de 20 sur 20, d'où le demi-tour réservé aux parties à plusieurs). Pour le Ladybug de l'ordinateur, l'analyse d'une partie en boucle (téléporteurs) a montré un défaut qu'aucun test unitaire ne voyait.
- **Test** : un parcours indépendant sert de référence (jamais le code testé recopié) ; golden masters du solo et à deux ; robot sur 20 graines ; test sur les 8 niveaux.
- **Mesures des temps** : mesurer avant d'optimiser ; un battement dure 40 000 µs, un calcul de carte 3 µs ; comparaison avant et après sur plusieurs graines.
- **Explication Dijkstra → DistanceMap (pour l'aperOX)** : Dijkstra cherchait un chemin d'un fantôme vers Ladybug, en recopiant le labyrinthe et en repassant plusieurs fois sur les mêmes cases ; il fallait le relancer pour chaque fantôme. `DistanceMap` renverse le problème : on part de la cible (Ladybug) et on « verse de l'eau » case par case (0, 1, 2…), chaque case n'est vue qu'une fois ; tous les fantômes lisent ensuite la même carte (le plus petit numéro voisin donne le pas), et le même calcul sert à fuir, à décider un demi-tour ou à viser une gomme. Comme tous les pas coûtent 1, le parcours en largeur donne le même résultat que Dijkstra, en plus simple et 10 à 100 fois plus vite.
- **L'IA détecte des cas d'usage et les corrige (idée de Frédéric, 15/12)** : en faisant jouer le Ladybug de l'ordinateur sur 20 graines, l'IA a repéré un cas que les tests unitaires ne voyaient pas, le passage par le téléporteur : le pilote fuyait par un tunnel, retrouvait un fantôme à l'autre bout, repartait par le même tunnel, et chaque passage rapportait 15 points (76 vies gagnées dans une partie). Elle a aussi vu que la distance de danger comptait les tunnels, que les fantômes ne prennent pas. Corrigé : on regarde qui attend à la sortie avant de s'y jeter, et le danger se mesure sur le chemin du fantôme. Un test est ajouté pour chaque cas.
- **Vérifier un lot de sons avant de le prendre (idée de Frédéric, 16/12)** : demandé à l'IA de contrôler longueur, poids et autres caractéristiques d'un pack de 16 sons. Longueur et format identiques, aucun fichier plus lourd, mais un volume très différent (sirènes plus fortes d'environ 12 dB), des clics possibles et aucune licence jointe : des noms et des durées conformes ne suffisaient pas. Rééquilibrage proposé, pas encore fait.
- **Jar sans page web (16/12)** : des tests lancés avec `-Dskip.npm` ont laissé un jar sans le front, d'où une page 404 chez Frédéric ; reconstruction complète, et la leçon est notée.
- **Mesure faussée par mon propre script (17/12)** : le script de joueurs simulés répondait à chaque « welcome » par `playSolo`, et le serveur renvoie un « welcome » après chaque changement de partie : boucle, débit annoncé 4 fois trop haut. Trouvé en voyant 679 « welcome » pour 1 frame. Leçon : compter les types de messages reçus avant de publier un chiffre.
- **Le navigateur intégré ignore la politique de sécurité (17/12)** : l'écran noir du jeu venait de la CSP (PixiJS : `eval` et worker `blob:`), visible seulement dans Chrome avec un écouteur `securitypolicyviolation`.
- **Compression WebSocket (17/12)** : active en local, absente derrière le proxy de Render ; vérifié par `ws.extensions` dans le vrai Chrome, pas supposé.
- **Golden master FPS, deux échecs de suite en CI (19/12)** : `Math.cos/sin` oubliés dans `RayCaster` (Mac, ARM), puis `dispose()` appelé par le ramasse-miettes sur les faux `Graphics2D` (Windows). Le build local ne voyait ni l'un ni l'autre.

- 22/12/2026 : piège LADYBUG_ACCESS_CODE défini pendant le build (6 tests serveur en échec) : retirer la variable avant mvn, la remettre pour jouer.
- 26/12/2026 : collage essayé à la main dès la première version. En revanche, le marathon de nuit était coupé depuis le 21/12 sans que personne ne le voie : à la clôture, regarder `gh run list --workflow marathon.yml`.
- 28/12/2026 : la police du bureau dessine des figures à la place des chiffres, vu seulement à l’essai ; les tests avec faux texte ne le montraient pas.
- 29/12/2026 : l'intro livrée au bureau seulement a surpris Frédéric, qui l'attendait aussi sur le web : prévoir toutes les versions dès le plan.
- 30/12/2026 : une gomme cachée sur le web venait de l’ordre des calques ; le bureau avait le bon ordre. Des builds complets répétés ont ralenti la tâche : préférer les tests ciblés.
- 31/12/2026 : les jars Maven marchent tels quels sur Android, du premier coup. En revanche, des captures noires (téléphone verrouillé) ont d'abord été attribuées à tort à la capture : vérifier l'état du téléphone avant de conclure.
- 01/01/2027 : le logo OX seul comme icône et le glissement au doigt n'ont pas plu à l'essai : montrer des aperçus et essayer sur le téléphone avant de figer.
- 02/01/2027 : des essais de sons écoutés un par un ne permettaient pas de juger ; l'enchaînement complet (intro, menu, départ, niveau) et le style des musiques du jeu ont débloqué le choix.
