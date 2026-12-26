# Plusieurs Ladybug, tranche 7 : le bureau Swing rejoint une partie du serveur

Plan rédigé le 20/12/2026, décisions de Frédéric le même jour, relu sous Opus. Suite de `15d-plusieurs-ladybug-tranche-6.md`.

## Ce que j'ai trouvé

**Ce qui est déjà prêt**
- `ladybug-protocol` (Java + Jackson + cœur) : messages, `MessageCodec.decodeFromServer`, version 11. Un client Java le réutilise tel quel.
- Le serveur a tout : sessions à code, salle (`Room`), images complètes et en différence, messages de reprise.
- Le WebSocket est dans le JDK (`java.net.http`) : aucune bibliothèque nouvelle.
- Les vues ne lisent que le `GameSnapshot` : si on le reconstruit côté client, les rendus à tuiles sont réutilisés.

**Ce que l'esquisse ne disait pas**
1. **Code d'accès** : sans cookie, `/game` répond 401. Le client fait d'abord `POST /access` (champ `code`), lit `Set-Cookie`, et envoie l'en-tête `Cookie` à la connexion. `AttemptLimiter` est global (30 codes faux par minute pour tout le monde).
2. **Images en différence** : `FrameDelta` omet les champs inchangés, or `MessageCodec` exige tous les champs (`FAIL_ON_MISSING_CREATOR_PROPERTIES`). Très probablement, Java ne sait pas lire une différence aujourd'hui (seul le web en lit ; le seul aller-retour testé est une différence complète). À prouver par un test rouge.
3. **La boucle locale continue de battre** (`SwingGameLoop`) et publierait ses photos par-dessus celles du serveur.
4. **Manettes** : `XboxOneController` n'est lu qu'à l'arrivée d'un `EventGameModel` dont la source est le modèle local. En ligne, elles ne seraient plus lues.
5. **Clavier et manettes** interrogent le modèle local (`isInGame`, `isProgramLobby`) et écrivent dans `PlayerInputs`.
6. **Statut** : en salle, le serveur est en `PROGRAM_PRESENTATION`, donc `GameScreens` afficherait le menu par-dessus la salle.
7. **Lampe** : le serveur envoie la lumière dans `Frame.lamps` ; le bureau la recalcule à partir des personnages visibles (`VisibilityRule.of`). Le résultat serait faux.
8. **Personnages cachés** : avec la lampe, `Frame.ladybugs` peut être vide. `playerLadybug()` et `VisibilityRule` planteraient (`getFirst`), `InGameScreen` ne dessinerait plus les fantômes, et les vies des personnages cachés disparaîtraient du bandeau (le serveur les envoie à part : `team`, `ghostLives`).
9. **Zones cachées** : `hiddenCells` n'est pas envoyé ; les cases dévoilées arrivent à part (`revealedCells`, `revealedWalls`). `MazeWallsImage` garde son image tant que `layoutVersion` ne change pas.
10. **Salle** : le serveur attend `Ready` et `ExpectPlayers`. Sur le bureau il n'y a pas de « Prêt » (décision du 20/12).
11. **Police du jeu** : ni chiffres ni ponctuation. Les codes de session contiennent 2 à 9.
12. **Partie commune** : après `hello` on y arrive et on reçoit ses images ; le bureau doit les ignorer.
13. **Limite** : plus de 60 messages par seconde, et le serveur coupe.
14. **Internet** : le web a un tampon de lecture (`playout.ts`) ; le bureau en aura besoin avec Render. Render endort le serveur (environ 1 minute au réveil).

## Règles communes à toutes les sous-étapes
- Une branche et une PR par sous-étape depuis `develop` à jour, diff montré avant chaque commit.
- Clean Code puis boy-scout (commits `[Nettoyage]` à part, en-têtes GPL 2026), tests écrits avec le code, `mvn -q verify` des modules touchés, `couverture-branche` (80 % par classe touchée, `catch` compris), contrôle d'écart.
- Textes affichés en anglais et en français. Golden master solo inchangé.
- L'entrée « Multijoueur web » reste grisée jusqu'à 7f : `develop` ne contient jamais une fonction à moitié visible.

## Sous-étapes

### 7a — module `ladybug-client` : se connecter et comprendre le serveur (sans écran)
- **Fichiers** : `modules/ladybug-client` (nouveau, pom, paquet `com.kycox.game.client`) : `AccessGate` (code → cookie), `GameTransport` (interface) et `WebSocketTransport`, `FrameAssembler` (portage de `frame-assembler.ts`), `OnlineSession` (bonjour, état de salle, code, refus, avis), `ClientArchitectureTest`. `pom.xml` racine. `MessageCodec` (lecture d'une différence).
- **Tests** : différence partielle relue (rouge d'abord) ; `sounds` et `scoreMessages` vides quand absents ; différence sans image de base ignorée ; nouveau plan = on oublie la base ; code faux (401), trop d'essais (429), serveur muet, connexion coupée, `OUTDATED_PAGE`, message illisible. Bout en bout dans les tests de `ladybug-server` (client en portée test : pas de boucle) : accès, bonjour, créer, rejoindre.
- **Clean Code** : une classe par rôle (accès, transport, assemblage, état) ; résultat d'accès nommé plutôt qu'un code HTTP qui circule ; pas de `null` pour « pas d'image ».
- **Clean Architecture** : client → protocole → cœur. Ni Spring, ni AWT, ni serveur (test ArchUnit). Le réseau reste un détail derrière `GameTransport`. Ajuster `MessageCodec` touche le protocole, pas la forme du JSON : la version reste 11.
- **Refactoring** : aucun, code neuf.

**Fait le 20/12/2026.** Écarts :
- les images en différence sont recollées par le client, sur le JSON (`FrameAssembler`) : `MessageCodec` n'est pas modifié, la lecture des messages des navigateurs reste stricte. Constat n° 2 confirmé par un test ;
- les fils du réseau mettent les messages à la file, `OnlineSession.drain()` les lit : la règle « un seul fil » (7f) est déjà dans le client ;
- à deux joueurs attendus, la salle donne d'office un personnage au second, qui doit confirmer : en 7e, `Ready` part aussi pour un personnage attribué, pas seulement choisi.

### 7b — la photo de la partie reconstruite
- **Fichiers** : `SnapshotAssembler` (client : `Layout` + `Frame` → `GameSnapshot`) ; cœur : `GameSnapshot`, `GameSnapshotFactory`, `VisibilityRule` ; vues : `PageEndView`, `InGameScreen`, `GamePopups`, `PageLeftView`, `CentralView`, `FpsMinimap`, `FirstPersonView` si `playerLadybug()` change.
- **Contenu** : la photo porte les lampes (liste vide = la règle les calcule, comme aujourd'hui) et les vies des joueurs (même cachés) ; plus aucun `getFirst` sur une liste qui peut être vide ; les cases dévoilées sont fondues dans le labyrinthe, avec un numéro de plan propre au client qui change quand elles changent ; mon Ladybug est placé en tête.
- **Tests** : traduction champ par champ ; aller-retour « photo du cœur → `MessageFactory` → traducteur » (dans les tests serveur) comparé à la photo de départ, avec lampe, zone cachée et porte ; aucun Ladybug visible ; vies d'un joueur caché.
- **Clean Code** : traducteur découpé (labyrinthe, personnages, vies) ; `seenFrom` et sa règle ne sont pas recopiés côté client.
- **Clean Architecture** : le cœur gagne deux données, sans rien savoir du réseau ; les vues lisent toujours seulement la photo. `CoreIndependenceTest` inchangé.
- **Refactoring** : « Introduce Parameter Object » si la construction de `GameSnapshot` devient trop longue ; filet : golden master et tests des vues d'abord.

### 7c — refactoring : d'où viennent les ordres (aucun changement de comportement)
- **Fichiers** : `ladybug-desktop` : `ControlTarget` (nouveau : où en est-on, déplacer, valider, quitter), `LocalControlTarget` ; `XboxOneController`, `KeyboardController`, `SwingGameLoop`.
- **Contenu** : clavier et manettes parlent à `ControlTarget` au lieu du modèle ; la lecture des manettes est appelée par la boucle, les vibrations restent sur l'événement.
- **Tests** : tests actuels des deux contrôleurs et de la boucle comme filet, complétés avant de toucher.
- **Clean Code** : les deux longs `switch` traduisent une touche en intention, une seule fois ; plus de `instanceof`.
- **Clean Architecture** : interface du côté des contrôleurs, implémentations derrière (inversion de dépendance).
- **Refactoring** : « Extract Interface », « Move Function », « Replace Conditional with Polymorphism ». Tests verts à chaque pas.

### 7d — se connecter, créer ou rejoindre
- **Fichiers** : `DesktopMenu` (écran « en ligne » : créer, rejoindre, saisir le code, état de la connexion), `MenuActions`, `GameMenuActions`, `MenuScreen`, réglages `ladybug.online.url` et code d'accès, textes.
- **Contenu** : saisie du code au clavier, et à la manette avec une molette de lettres (haut/bas la lettre, gauche/droite la case) ; messages « serveur en cours de réveil », « code refusé », « mettez le jeu à jour » ; connexion hors du fil d'affichage.
- **Tests** : navigation de `DesktopMenu` avec de faux `MenuActions` ; code incomplet ; chaque erreur ; rendu hors écran.
- **Clean Code** : si `DesktopMenu` grossit trop, la saisie du code part dans sa propre classe (`CodeEntry`).
- **Clean Architecture** : `ladybug-desktop` → `ladybug-client` ; Swing dessine, desktop décide ; `ladybug-swing` ne voit jamais le serveur.

### 7e — la salle distante
- **Fichiers** : `OnlineRoom` (desktop, pendant de `LocalRoom`), `OnlineRoomScreen` (Swing), aides de dessin reprises de `RoomScreen`, `GameScreens`, `LocalControlTarget` / `OnlineControlTarget`.
- **Contenu** : mode du client (menu, salle, partie) indépendant du statut reçu ; code de session affiché avec une police qui a des chiffres ; gauche/droite = personnage, haut/bas = nombre de Ladybug, `+`/`−` = nombre de joueurs ; `Ready` envoyé tout seul après le choix ; décompte en chiffres romains ; Échap = `Leave`.
- **Tests** : `OnlineRoom` avec un faux transport (organisateur ou non, refus, personnage pris, décompte) ; rendu hors écran.
- **Clean Code** : dessin d'une ligne de joueur écrit une fois pour les deux salles ; aucune règle de salle recopiée (le serveur décide).
- **Clean Architecture** : la salle distante ne fait qu'afficher et demander.
- **Refactoring** : « Extract Class » (dessin des sièges) depuis `RoomScreen`, en commit séparé, avec son test d'abord.

### 7f — la partie distante, et l'entrée s'allume
- **Fichiers** : `OnlineGame` (file d'attente des messages, tampon de lecture, publication de la photo), `FrameBuffer` (client, portage de `playout.ts`), `SwingGameLoop`, `OnlineControlTarget`, `GameMessaging` (avis de reprise), `DesktopMenu.isAvailable`.
- **Contenu** : le fil réseau dépose dans une file, le minuteur Swing la vide : un seul fil touche l'écran. En ligne, le modèle local ne bat plus. Une image en retard garde ses sons. Tous les claviers et manettes pilotent mon personnage ; un ordre n'est envoyé que quand la direction change. Échap demande confirmation (écran actuel), puis quitte. F6, F7 et la pause sont sans effet ; son, apparence et vue FPS restent. Connexion perdue : message puis retour au menu.
- **Tests** : tampon avec une horloge factice (régulier, en retard, en rafale) ; pas d'ordre répété ; aucun battement local en ligne ; retour au menu relance le local ; sons joués une seule fois.
- **Clean Code** : une fonction par message reçu ; pas de booléen « en ligne » semé partout, le mode est un objet.
- **Clean Architecture** : `EventGameModel` reste la seule porte vers vues, sons et vibrations.

### 7g — essai réel et documentation
- Essai à la main : serveur local, deux PC sur le Wi-Fi (bureau + navigateur dans la même session), puis Render ; clavier et manette ; lampe, zone cachée, reprise d'un fantôme, coupure du réseau.
- `ARCHITECTURE.md` (module et schéma), `doc/serveur-web.md`, `README.md`, `package-info.java`, plan, journal, décisions. Lire le rapport PIT après les fusions de 7b et 7f.

## Décisions (Frédéric, 20/12/2026 : les huit recommandations validées)
| # | Question | Recommandation |
|---|---|---|
| D1 | Où vont l'adresse du serveur et le code d'accès ? | Dans un réglage local du poste (`ladybug.online.url`, variable `LADYBUG_ACCESS_CODE` ou fichier à côté du jar, jamais dans le dépôt). Seul le code de session se tape à l'écran. |
| D2 | « Prêt » en ligne ? | Envoyé tout seul après le choix du personnage, comme sur le poste. L'organisateur lance. |
| D3 | Échap en partie ? | Confirmation puis quitter ; la partie continue pour les autres. |
| D4 | Lampe et vies des cachés : changer le cœur, ou accepter un affichage faux ? | Changer le cœur (deux données dans la photo). |
| D5 | Zones cachées ? | Première version : la case dévoilée apparaît en entier, sans le cercle progressif du jeu local. |
| D6 | Police pour code et messages à chiffres ? | Une police du système, pour ces champs seulement. |
| D7 | Tampon de lecture tout de suite ? | Oui, en 7f : sans lui, l'essai sur Render serait saccadé. |
| D8 | Serveur en `http://` ? | Accepté seulement si l'adresse le dit (Wi-Fi privé) ; `https` sinon, comme le navigateur. |

## Écarts avec l'esquisse de `15d`
- Le client dépend aussi du cœur ; c'est `ladybug-desktop` qui en dépend (et `ladybug-swing` à travers lui), pour que libGDX le réutilise.
- « La tranche 7 ajoute une action sans changer le menu » (6c) n'est pas tenable : il faut des écrans de connexion.
- Le cœur et le protocole (`MessageCodec`) changent un peu.

## Ordre et vérification
7a → 7b → 7c → 7d → 7e → 7f → 7g. 7c ne dépend pas de 7a ni de 7b et peut passer en premier. À la fin de chaque sous-étape : `mvn -q verify` des modules touchés, `couverture-branche` ; en 7a, vérifier aussi que le nouveau module apparaît dans le rapport agrégé lu par Sonar. Publication : le serveur en ligne et le jar du bureau doivent avoir la même version de protocole (redéployer Render après un changement de protocole).

## Relecture sous Opus (20/12/2026) : ajouts au plan
- **7a, cookie** : poser l'en-tête `Cookie` à la main, sans `CookieManager`. Celui-ci ne renverrait pas un cookie `Secure` vers une adresse `http://` (décision D8).
- **7a, origine** : le serveur ne règle aucune origine autorisée. Spring laisse passer une connexion sans en-tête `Origin` (cas du `HttpClient` Java) : le confirmer dans le test de bout en bout. Ne jamais envoyer de fausse origine.
- **7a, couverture** : tant que `ladybug-desktop` ne dépend pas du client, le rapport agrégé de swing ne le voit pas. Ajouter `modules/ladybug-client/target/site/jacoco/jacoco.xml` à `sonar.coverage.jacoco.xmlReportPaths`, comme le protocole et le serveur.
- **7b, mon personnage** : le client connaît son personnage par la salle (`Player.character`). C'est ce nom, et non l'ordre de la liste, qui désigne le Ladybug du joueur ; `GameSnapshot` reçoit le nom plutôt qu'une réorganisation de la liste.
- **7c, source des photos** : l'événement `EventGameModel` garde sa forme ; le test `instanceof GameModelForController` disparaît au profit de `ControlTarget`. C'est le point le plus risqué : filet de tests sur les manettes avant le premier pas.
- **7f, un seul fil** : la photo distante est publiée depuis le minuteur Swing, jamais depuis le fil du WebSocket. Un test vérifie qu'aucune publication ne part d'un autre fil.
- **Ordre** : 7a reste premier (son test rouge lève la plus grosse inconnue). 7c peut être faite à part, en parallèle, puisqu'elle ne touche ni le client ni le cœur.
- Rien d'autre à changer : le sens des dépendances (swing → desktop → client → protocol → core) et les décisions D1 à D8 tiennent.

## Pour plus tard (hors tranche 7)
I36 (plusieurs personnes par poste en réseau), reconnexion automatique, Ladybug de l'ordinateur superposés.

### 7b — fait le 20/12/2026, écarts au plan
- `GameSnapshot` gagne `lives` (les vies des joueurs) et `viewpoint` (scellé : `Local` ou `Remote`, avec le personnage et les lampes) plutôt qu'une liste de lampes et un nom séparés.
- `GameSnapshotFactory` inchangée : le constructeur à onze arguments déduit les vies.
- `playerLadybug()` rend un `Optional`.
- En ligne, un spectateur n'a jamais la vue à la première personne, et les fantômes restent dessinés même si la lampe ne montre aucun Ladybug en jeu.

### 7b bis — vue à la première personne pour tout personnage de poste (21/12/2026)
Ajoutée avant la 7c à la demande de Frédéric : la vue est permise à une personne seule à son poste, Ladybug ou fantôme, en solo, en local ou en ligne. Voir `decisions.md`. Les autres Ladybug n'y sont pas dessinés (écart, à revoir en 7e).

### Contrôle ajouté (21/12/2026) : le pont Swing / libGDX
En 7c et en 7d, aucun type `java.awt` ou `javax.swing` ne doit entrer dans `ladybug-desktop` pour les parties partagées (`ControlTarget`, saisie du code, états du menu). Voir la décision « Swing et libGDX côte à côte » dans `decisions.md`.

### 7c — fait le 21/12/2026, écarts au plan
- `ControlPhase` (enum) remplace les quatre questions sur le modèle ; `PadPolling` est la petite interface que `SwingGameLoop` appelle.
- Le cœur change un peu : `GameLoop` gagne un crochet « avant chaque battement » (une commande qui se redépose ne marche pas : la file est vidée jusqu'au bout).
- La table des touches (`DirectionKeys`) reste dans `ladybug-swing` ; la traduction commune à libGDX attend I17b.
- `ladybug-desktop` n'a aucun type `java.awt` / `javax.swing` : déjà vérifié par `SocleSansSwingTest`.

### 7d — fait le 21/12/2026, écarts au plan
- Écrans `ONLINE`, `ONLINE_CODE`, `ONLINE_STATUS` dans `DesktopMenu` ; `CodeEntry`, `OnlineProgress`, `OnlineConnector`, `OnlineSettings` (`com.kycox.game.online`) ; `MenuScreen` dessine les trois écrans. L'entrée reste grisée jusqu'à 7f.
- `OnlineConnector` crée la session avec 1 joueur attendu : la salle distante (7e) change ce nombre.
- La constante du code (4 cases, alphabet) est dupliquée serveur/bureau (voir `decisions.md`).

### 7e — fait le 21/12/2026, écarts au plan
- Nouveaux types non prévus : `RoomControls`, `ClientMode`, `ModeControlTarget`, `ModeRoomControls`, `OnlinePolling`, `OnlineRoomWatcher`, `RoomPicture`. `OnlineRoom` rapproche l'état (confirmation automatique) au lieu d'envoyer `Ready` après chaque choix. Voir `decisions.md`.
- `OnlineSession.clearRejection()` ajouté au client.

### 7f — fait le 21/12/2026, écarts au plan
- Commits : 7f-1 `ControlTarget.move` (refactoring), 7f-2 `FrameBuffer` (client), 7f-3 `OnlineGame` + `RemoteGames` + `ClientMode` (salle et partie d'une même session), 7f-4 boucle (le jeu local ne bat plus en partie distante), 7f-5 entrée allumée.
- Nouveaux types non prévus : `OnlineGames` (fabrique de partie, pour tester `ClientMode`), `RemoteGames`, `GameSnapshot.withStatus`.
- Écarts : pas de découpage de `ControlTarget` (salle / partie), pas de mode debug du tampon. Retour à la salle : le statut `PROGRAM_PRESENTATION` suffit, aucun nouveau message du serveur n'est lu.
- À l'essai réel (7g) : fluidité sur Render, fin de partie et retour à la salle, question « quitter ? ».

### Après la tranche 7 : menus du bureau à la souris (22 au 26/12/2026, hors plan)
- PR #328, #329, #331 à #334, #337, #338 et #339 : menu et salles au rendu de la page web, parties ouvertes sous leur entrée, souris partout, code de session collé au clavier.
- Reste : 7g (essai réel contre Render) ; marathon de nuit coupé à 2 h 30 depuis le 21/12.
