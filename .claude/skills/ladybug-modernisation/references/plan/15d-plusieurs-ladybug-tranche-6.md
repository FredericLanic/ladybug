# Plusieurs Ladybug, tranche 6 : le bureau Swing, avec l'accueil et la salle du web

Plan conçu sous Opus le 19/12/2026, décisions de Frédéric le même jour (détail : `journal/2026-12-19.md`).
Suite de `15c-plusieurs-ladybug-tranche-5.md` (tranches 1 à 5 faites, PR #258 à #272, puis #278).

## Les trois modes de jeu
| Mode | Serveur | Personnes par poste |
|---|---|---|
| Solo | non | 1 |
| Multijoueur sur un seul poste (**cette tranche**) | non | plusieurs (claviers et manettes) |
| Multijoueur sur plusieurs postes (web) | oui | 1 aujourd'hui ; plusieurs plus tard (idée I36) |

Le menu du bureau propose **les trois modes**. « Multijoueur web » : le bureau se connecte lui-même au serveur ; l'entrée est grisée (« bientôt ») en tranche 6 et branchée en **tranche 7**.

## Ce que j'ai trouvé
- Salon du bureau (`Lobby`, cœur) : Cox fixe en première ligne, fantômes ensuite ; pas de nombre de Ladybug ; `startFromLobby` ne règle pas `LadybugsGroup.setActiveCount`.
- Accueil du bureau : touches S (solo), 2 (salon), Échap ; puis question « reprendre l'ancien niveau ? ».
- Écrans Swing : 9 appels à `snapshot.ladybug()` (un seul Ladybug, sans couleur) : `BodiesDrawing`, `PageEndView`, `PageLeftView`, `CentralView`, `GamePopups`, `GameScreens`, `FirstPersonView`, `FpsMinimap`, démarrage de niveau. Aucun usage de `LadybugColor` dans Swing.
- Messages de reprise d'un fantôme : repérés seulement dans le serveur (`WaitingRoom.tellGhostsTakenOverOrReturned`) ; le bureau applique C50 sans prévenir.
- Règles de la salle web (places, nombre de Ladybug, Ladybug sans joueur à l'ordinateur, départ, camp sans humain) : dans `WaitingRoom` (serveur, 466 lignes).
- `ladybug-desktop` et `ladybug-swing` ne dépendent que de `ladybug-core` et `ladybug-spring`.
- Sans tests aujourd'hui (80 % à atteindre s'ils sont touchés) : `BodiesDrawing`, `CentralView`, `GamePopups`, `GameScreens`, `FirstPersonView`, `FpsMinimap`, `LobbyScreen`.

## Décisions (Frédéric, 19/12/2026)
1. Plusieurs personnes devant le même écran (claviers flèches, ZQSD, IJKL, manettes).
2. Les **rendus à tuiles** du bureau restent : écrans organisés comme le web, dessinés en Swing.
3. Repris du web : **l'accueil et la salle** seulement ; les écrans entre deux niveaux ne changent pas.
4. La salle du bureau suit **les mêmes règles** que le web ; elles passent **dans le cœur** (une seule version).
5. On rejoint la salle **en appuyant sur Espace ou A** sur son appareil, puis on choisit son personnage ; pas de « Prêt ».
6. **Le premier arrivé** organise : lui seul règle et lance.
7. Un humain peut prendre **n'importe quel Ladybug ou fantôme** ; ceux sans joueur vont à l'ordinateur.
8. Solo : **niveau de départ dans Paramètres**, la question « reprendre l'ancien niveau ? » disparaît (golden master vérifié avant).
9. Solo : **plusieurs Ladybug possibles**, les autres à l'ordinateur.
10. Touches **F1 à F8 gardées** en jeu.
11. État du menu dans **`ladybug-desktop`** (socle commun Swing et futur libGDX).
12. **Crédits** : même texte que le web, une seule source.
13. Fuite des Ladybug de l'ordinateur superposés : **branche à part, après 6e**.
14. Un seul poste : **pas de serveur**. Garde-fou ArchUnit : `ladybug-desktop` et `ladybug-swing` ne dépendent jamais de `ladybug-server` (le futur client réseau sera un module à part, dépendant de `ladybug-protocol`).
15. Menu du bureau : **Solo, Multijoueur sur ce poste, Multijoueur web**, Paramètres, Crédits (pas de « Quitter » : Échap/B quitte). « Multijoueur web » : le bureau Swing se connecte au serveur (pas d'ouverture du navigateur), en **tranche 7**, juste après ; grisé en tranche 6.
16. Tranche 7 : **une personne par poste** d'abord ; I36 ensuite, pour le bureau et le navigateur ensemble.

## Sous-étapes (une branche et une PR chacune)

### 6a : reprise d'un fantôme repérée dans le cœur
- Fichiers : `GhostTakeoverWatch` (nouveau, cœur, reçoit un `Predicate<String>`), `WaitingRoom` (lit la classe au lieu de comparer lui-même) ; `ConnectedPlayers` inchangé.
- Tests : passage à 0 vie, retour après capture, une annonce par passage, joueur parti ; tests de `WaitingRoom` verts.
- Clean Code : nom d'intention ; rend la liste des changements, n'envoie rien (pas d'effet caché) ; comparaison écrite une fois.
- Clean Architecture : règle vers le cœur ; aucune nouvelle dépendance ; `CoreIndependenceTest` vert.
- Refactoring : « Extract Class » puis « Move Function », sans changement de comportement web.

### 6b : règles de la salle dans le cœur
- Fichiers : `Room` (nouveau, cœur) ; `WaitingRoom` garde sessions, compte à rebours et envoi des messages.
- Un membre est un identifiant : compte (web) ou appareil (bureau).
- `WaitingRoom` garde aussi les appels à `GameModel` : `Room` ne le connaît pas, et `adaptToLadybugCount()` s'appelle après `chooseLadybugCount`.
- Tests : tests de `WaitingRoom` comme filet, `RoomTest` dans le cœur. Web inchangé.
- Clean Code : fonctions déjà nommées (`fillSeats`, `canStart`…) déplacées telles quelles, sans doublon.
- Clean Architecture : règle vers le cœur, réseau au serveur. Coupée en deux PR si elle grossit trop.
- Refactoring : « Extract Class », « Move Function ».

### 6c : menu d'accueil du bureau
- Fait en deux PR : le menu, puis le retrait de la question « reprendre l'ancien niveau ? ». Lampe : mêmes règles que le web. Langue et Crédits partagés : plus tard.
- Écrans : Solo, Multijoueur sur ce poste, Multijoueur web (grisé, « bientôt »), Paramètres (lampe, niveau de départ, langue), Crédits (« Quitter » retiré : Échap/B quitte) ; clavier et manette (flèches, Entrée/A, Échap/B). Remplace l'accueil S / 1 / 2 et la question « reprendre l'ancien niveau ? ».
- Fichiers : `DesktopMenu` (`ladybug-desktop`), `MenuScreen` (Swing), `KeyboardController`, `XboxOneController` ; textes des Crédits partagés avec le web.
- Répartition : **Swing dessine, `ladybug-desktop` décide.** `MenuScreen` dessine l'état donné par `DesktopMenu` ; `KeyboardController` et `XboxOneController` traduisent les touches en commandes (ligne suivante, valider, retour). `DesktopMenu` tient l'état (ligne, écran ouvert, entrée grisée), reçoit les commandes et décide de l'action via l'interface `MenuActions` (`ladybug-desktop`) : solo, salle sur ce poste, Multijoueur web (tranche 7), paramètre, quitter (Échap/B). L'implémentation de `ladybug-desktop` appelle `GameModel`. Même découpage que `menu.ts` (web) et que `LobbyCommand` / `Outcome`. libGDX réutilisera `DesktopMenu` ; la tranche 7 ajoutera une action, sans changer le menu.
- Tests : navigation de `DesktopMenu`, rendu de `MenuScreen` sur une image hors écran, niveau de départ appliqué.
- Clean Code : le menu ne dessine pas, l'écran ne décide pas ; plus de `switch` de touches éparpillés.
- Clean Architecture : navigation hors du cœur (pas une règle du jeu) ; ArchUnit : bureau sans `ladybug-server`.

### 6d : salle Multijoueur du bureau sur `Room`
- But : plusieurs personnes devant le même écran rejoignent la salle avec leur groupe de touches ou leur manette et choisissent leur personnage ; la première arrivée règle le nombre de Ladybug et lance ; pas de serveur.
- Décisions (Frédéric, 20/12/2026) : rejoindre par une première touche de son groupe (flèches, ZQSD, IJKL ; Espace pour les flèches, A pour une manette) ; gauche / droite changent de personnage, haut / bas le nombre de Ladybug (organisateur), Entrée / Start lance, Échap revient au menu en gardant la salle ; « je me retire » parmi les personnages, B à la manette ; pas de « Prêt » (confirmation automatique) ; nombre de Ladybug en solo dans Paramètres, 1 par défaut ; manette débranchée dans la salle : elle perd sa place, en partie rien ne change.
- **6d-1 (fait)** : limite des fantômes humains dans `ConnectedPlayers`, ordres envoyés à chaque Ladybug (`PlayerInputs`), nombre de Ladybug réglable dans la salle, `LocalRoom` (`ladybug-desktop`, paquet `engine.controller` pour éviter une boucle), `GameModel.startLocalGame`.
- **6d-2 (fait, essayé à la main le 20/12)** : `RoomScreen` (remplace `LobbyScreen` et `LobbyDrawing`), `KeyboardController`, `XboxOneController`, `GameMenuActions` ; suppression de `Lobby`, `LobbyCommand`, `LobbySnapshot`, `startFromLobby` (règles encore valables couvertes par `RoomTest`, `ConnectedPlayersTest`, `LocalRoomTest`) ; nombre de Ladybug en solo ; garde-fou ArchUnit (bureau sans `ladybug-server`).
- **Arrêt pour un essai à la main** après 6d-2, avec un seul Ladybug (les autres ne sont dessinés qu'à partir de 6e).

### 6e : tous les Ladybug dessinés, en couleur, vies au bandeau
- **Fait le 20/12** : `BodiesDrawing`, `InGameScreen` (chaque Ladybug selon son état), `LadybugImages` (quatre couleurs), `LadybugCommun`, `LadybugView`, `LadybugDyingView` (une agonie par Ladybug), `ProtectionBlink` (nouveau, comme sur le web), `RoomScreen`, `PageEndView`, `StatusGameView` (score à droite quand les joueurs arrivent au milieu).
- `LadybugColor` ajoutée aux énumérations que les vues peuvent lire (`ArchitectureTest`), comme `GhostColor`.
- Clean Architecture : les vues ne lisent que le `GameSnapshot`.
- Ajouté à la demande (20/12) : dans la salle, boutons ronds « + » et « − » (touches + et −) qui font entrer le groupe de touches suivant ou retirent le dernier arrivé ; `LocalRoom`, `KeyboardController`, `RoomScreen`.

### 6f : le Ladybug du joueur (FPS, minicarte, panneau de gauche, vibrations) — faite le 20/12/2026
- `GameSnapshot.playerLadybug()` : premier Ladybug d’un joueur encore en jeu, sinon le premier d’un joueur, sinon le premier. Fichiers : `GameSnapshot`, `FirstPersonView`, `FpsMinimap`, `PageLeftView`, `CentralView`, `GamePopups`.
- Vue à la première personne seulement pour un joueur seul sur un Ladybug (`GameSnapshot.allowsFirstPersonView()`) : `CentralView` et `KeyboardController` (flèches relatives au regard).
- Vibrations : `XboxOneController` cherche le Ladybug de la manette par son nom.
- `GameSnapshot.ladybug()` supprimée (commit à part) : `VisibilityRule` lit `ladybugs().getFirst()`.

### 6g : messages de reprise sur le bureau, essai, documentation — code fait le 20/12/2026
- Les deux messages (anglais et français) dans la **barre du bas** (`GameMessaging`), et non en popups au-dessus du labyrinthe ; `LocalRoom` les déclenche avec `GhostTakeoverWatch`.
- Essai à la main : clavier et manette, 1 à 3 Ladybug, solo et multijoueur ; doc (`ARCHITECTURE.md` si besoin), journal.

### Tranche 7 (esquisse, plan détaillé à faire) : le bureau rejoint une partie du serveur
- Module client à part (par exemple `ladybug-client`), qui dépend de `ladybug-protocol` ; `ladybug-swing` en dépend, jamais de `ladybug-server`.
- Connexion WebSocket, code d'accès, création ou entrée dans une session par son code, la salle affichée depuis le `LobbySnapshot` du serveur, images reçues dessinées avec les rendus à tuiles.
- Une personne par poste ; I36 ensuite.

### À part, après 6e : Ladybug de l'ordinateur superposés qui fuient ensemble (cœur, `LadybugPilot`, profite aussi au web).

## Ordre et vérification
Ordre : 6a, 6b, 6c, 6d (essai à la main), 6e, 6f, 6g ; puis la fuite.
Chaque sous-étape : Clean Code, boy-scout en commits `[Nettoyage]` (en-têtes GPL), `mvn -q verify` des modules touchés, `couverture-branche` (80 % par classe modifiée, écrans Swing compris), golden master solo identique (sauf décision 8, vérifiée avant), contrôle d'écart avec ce fichier. Après fusion de 6a et 6b : rapport PIT.
