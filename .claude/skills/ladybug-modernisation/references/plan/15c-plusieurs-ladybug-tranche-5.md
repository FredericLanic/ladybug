# Plusieurs Ladybug, tranche 5 : Ladybug de l'ordinateur et vies des fantômes humains

Plan conçu sous Opus le 15/12/2026, décisions de Frédéric le même jour (détail : `journal/2026-12-15.md`).
Tranches 1 à 5 faites (PR #258 à #272). Tranche 6 (bureau Swing) ensuite.

## Ce qui existe déjà
- Les « régénérations » voulues sont les **vies des fantômes humains** (`Body.leftLifes`) : 3 au départ (`initGame`), gardées d'un niveau à l'autre, affichées dans le bandeau.
- Règle C50 : un fantôme humain à 0 vie est rendu à l'ordinateur, sauf le dernier, qui termine la partie (`GameModelGhostIsDead`).
- Manque : le +1 à la capture d'un Ladybug (`TODO` de `GameModelGameIsPlaying`), le retour au joueur, le message.
- Un Ladybug suit `playerInput.requested()` : un pilote ordinateur écrit dans cette boîte aux lettres.
- `maze/path/Dijkstra` : recherche récursive qui repasse sur les cases et copie le labyrinthe à chaque appel (coût mal borné).

## Décisions (15/12/2026)
- Pas de plafond de vies (à ajouter si nécessaire). Chaque fantôme qui attrape un Ladybug gagne +1.
- À 0 vie, l'ordinateur reprend le fantôme humain, le dernier compris, avec un message. Le fantôme repris **revient à son joueur s'il regagne une vie** (capture faite par l'ordinateur), avec un second message ; pas de retour si le joueur est parti.
- La partie se termine quand **aucun humain** n'est plus en jeu (ni Ladybug humain, ni fantôme humain).
- Ladybug ordinateur : voit tout (même en mode lampe) ; carte des distances avec tunnels ; danger à 4 cases (constante) ; demi-tour aussi entre deux cases.
- Fantômes de l'ordinateur : demi-tour entre deux cases, **tous, solo compris** (golden master solo à refaire), quand le plus court chemin vers leur cible part dans l'autre sens ; recalcul seulement quand la cible change de case.
- Joueur Ladybug déconnecté : l'ordinateur reprend son Ladybug. Au moins un humain dans la salle pour lancer.
- Messages : « Plus de vie : l'ordinateur reprend ton fantôme. Attrape un Ladybug pour le récupérer ! » et « Ton fantôme a regagné une vie : tu reprends la main ! ».
- Bureau Swing (places ordinateur, messages) : tranche 6.

## Sous-étapes (une branche et une PR chacune)
- **5a vies des fantômes humains (cœur)** : +1 à la capture, reprise du dernier fantôme, retour au joueur, fin de partie sans humain. Fichiers : `Ghost`, `GhostsGroup`, `GameModelGameIsPlaying`, `GameModelGameIsInGame`. Golden master solo inchangé.
- **5b carte des distances (cœur)** : `maze/path/DistanceMap`, parcours en largeur, tunnels compris, tableaux réutilisés ; remplace `Dijkstra` pour les fantômes ; demi-tour des fantômes entre deux cases (golden master solo refait).
- **5c pilote du Ladybug (cœur)** : `LadybugPilot`, drapeau `computed` sur `Ladybug`, `InputSource.COMPUTER` ; fuite, méga-gomme, chasse, gommes non visées par un autre ; sans hasard.
- **5d places de l'ordinateur et messages (protocole 7, serveur, web)** : `LadybugSeat.computer`, `SetLadybugPilot`, `Notice` ; reprise d'un Ladybug déconnecté. Remplacé en 5f : les places de l'ordinateur se déduisent au lancement.
- **5e essai à l'écran, mesure du temps par battement, réglages, documentation** (faite en quatre morceaux) :
  - 5e-1 mesure du temps par battement (PR #269) : 0,33 à 0,50 ms en moyenne, 8 ms au pire pour 40 ms ;
  - 5e-2 boucles de tunnel du pilote (PR #270) : niveau 2 atteint 20 parties sur 20, téléportations de 1 493 à 181 ;
  - 5e-3 essai dans le navigateur (PR #271) : deux Ladybug de l'ordinateur ne visent plus la même gomme, les fantômes ne poursuivent plus un Ladybug qui clignote ;
  - 5e-4 documentation (fiche `doc/patterns/pilote-ordinateur.md`, protocole 8 dans `doc/serveur-web.md`).
- **5f nouvelle salle (protocole 8, PR #272)** : le nombre de Ladybug reste choisi par l'organisateur ; les Ladybug sont dans la liste des personnages ; plus de choix de couleur ni de pilote ; un Ladybug sans joueur passe à l'ordinateur au lancement ; lancement avec au moins un joueur sur un Ladybug ; la partie s'arrête quand un camp qui avait des joueurs n'en a plus ; le bandeau montre les vies de tous (`Frame.ghostLives`).

Ordre : 5a, 5b, 5c, 5d, 5e, 5f. Restent : tranche 6 (bureau Swing) et les Ladybug de l'ordinateur superposés qui fuient dans la même direction. Les sons CC0 sont faits (PR #276, #277).

**Ajout du 16/12/2026 (PR #278, protocole 10)** : les vies ne comptent que pour les personnages des joueurs (`countsLives`) ; un Ladybug de l'ordinateur revient toujours, et la partie finit quand les Ladybug des joueurs n'ont plus de vie. Cela remplace, pour l'ordinateur, la règle « vies de tous » de 5f. Vérification : `mvn -q verify` des modules touchés, puis `couverture-branche`.
