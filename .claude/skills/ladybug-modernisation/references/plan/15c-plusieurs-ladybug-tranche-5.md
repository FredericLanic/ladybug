# Plusieurs Ladybug, tranche 5 : Ladybug de l'ordinateur et vies des fantômes humains

Plan conçu sous Opus le 15/12/2026, décisions de Frédéric le même jour (détail : `journal/2026-12-15.md`).
Tranches 1 à 4 faites (PR #258 à #264). Tranche 6 (bureau Swing) ensuite.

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
- **5d places de l'ordinateur et messages (protocole 7, serveur, web)** : `LadybugSeat.computer`, `SetLadybugPilot`, `Notice` ; `WaitingRoom.canStart` (un joueur ou l'ordinateur par Ladybug, au moins un humain) ; reprise d'un Ladybug déconnecté.
- **5e essai à l'écran, mesure du temps par battement, réglages, documentation.**

Ordre : 5a, 5b, 5c, 5d, 5e. Vérification : `mvn -q verify` des modules touchés, puis `couverture-branche`.
