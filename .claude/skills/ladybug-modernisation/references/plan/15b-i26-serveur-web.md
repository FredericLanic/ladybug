## I26 : serveur web, jouable depuis internet (cadrage validé le 10/12/2026)

**Objectif** : jouer à Ladybug dans un navigateur, depuis internet, après connexion par identifiant et mot de passe. Entre proches, à 0 €/mois, sans rien administrer (ni Linux, ni certificat, ni nom de domaine).

### Choix de Frédéric
- **Ordre** : le web maintenant. La partie serveur de l'étape 9 et I26 passent devant ; I17b, I27 et I18 attendent. Remplace l'ordre du 08/12 sur ce point.
- **Parties** : une seule à la fois, 4 ou 5 personnes ; les connectés en trop regardent. Ladybug et fantômes humains, comme dans le salon actuel.
- **Comptes** : créés par Frédéric seulement, sans e-mail ; un joueur change son mot de passe en le demandant à Frédéric. Ni scores ni niveau gardés au début.
- **Hébergement** : Render, offre gratuite.
- **Front** : TypeScript, PixiJS, Vite ; même apparence que le jeu actuel ; ordinateur d'abord (pas de tactile), sans vue FPS.
- **Qualité** : TypeScript testé et suivi par Sonar dès le début ; aucune date imposée.
- **Plus tard** : `--host` / `--join` depuis l'application de bureau, découverte LAN (9.7), scores par joueur, tactile, FPS web.

### Architecture
- `modules/ladybug-protocol` : les messages (records, JSON, numéro de version).
- `modules/ladybug-server` : Spring Boot, WebSocket, boucle de jeu, connexion. Réutilise `ladybug-core` et `ladybug-spring` (autre `SnapshotPublisher`). Aucune dépendance vers `desktop` ou `swing`.
- `modules/ladybug-web` : front, construit par un plugin Maven (donc Node dans `build.yml`) et servi par le jar du serveur : une seule chose à déployer.

### Protocole
- JSON sur WebSocket, version annoncée à la connexion.
- Navigateur → serveur : touches et choix du salon, jamais d'état de jeu.
- Serveur → navigateur : `GameSnapshot` à chaque battement (40 ms) ; le labyrinthe seulement quand `layoutVersion` change, et à la connexion. Sons joués par le front (Web Audio) d'après le snapshot.
- Dans le cœur : `PlayerInputs` et `Lobby` sont indexés par `InputSource` (appareils physiques) ; ajouter l'association joueur connecté → personnage, golden master identique.
- **Un seul fil pour le jeu** : les messages arrivent sur d'autres fils, ils sont mis en file et lus par la boucle (Swing faisait tout sur son fil d'affichage).
- Boucle : `BeatPacer` (déjà dans le cœur) et un exécuteur planifié ; horloge et exécuteur remplaçables dans les tests.

### Connexion et sécurité (dépôt public : aucun secret dedans)
- **Remplacé le 16/12/2026 (W8b)** : un code d'accès commun dans les réglages secrets de Render, à la place des comptes BCrypt (W5 abandonnée). Filtre servlet, cookie signé (HMAC) de 30 jours, `SameSite=Lax` (le lien d'invitation vient d'un autre site), 30 codes faux par minute au total (pas de blocage par adresse IP : derrière le proxy, elle n'est pas fiable avant W8d).
- Connexion WebSocket protégée par le même filtre, pas seulement les pages ; le contrôle de l'`Origin` reste à vérifier en W8d.
- HTTPS fourni par Render (adresse `onrender.com`).

### Hébergement : Render gratuit (recherche web du 10/12/2026, à revérifier avant W8)
- Conteneur Docker (pour Java), reconstruit depuis GitHub.
- Mise en veille après 15 minutes sans message entrant, réveil d'environ une minute ; la partie en cours est perdue.
- Disque non conservé : rien à écrire sur le serveur (le niveau sauvegardé est perdu).
- 750 heures gratuites par mois. Puissance et bande passante à mesurer avec 25 messages par seconde et par joueur.

### Limites de la première version
- Pas de prédiction côté navigateur : chaque touche fait l'aller-retour.
- Le snapshot contient les zones cachées (`hiddenCells`, `disguisedCells`) : un joueur curieux peut les lire jusqu'à W9.

### Sous-étapes (une branche et une PR chacune ; 80 % par classe modifiée)
| Étape | Contenu | Vérification |
|---|---|---|
| W1 | module `ladybug-protocol` | tests aller-retour des messages |
| W2a | cœur : `GameLoop` et file de commandes, joueurs connectés, `VisibilityRule`, durées des sons | tests, golden master identique |
| W2b | module `ladybug-server` sans web : assemblage d'une partie, boucle planifiée, `Layout` et `Frame` | une partie jouée avec une horloge simulée |
| W3 | serveur WebSocket, une partie | client Java de test, taille des messages mesurée |
| W4 | front : dessin du snapshot et clavier, tests TypeScript, Sonar, `build.yml` | partie jouée en local |
| W5 | comptes et connexion | tests des refus |
| W6 | salon à plusieurs, spectateurs, joueur déconnecté (reprendre la règle C57 des manettes, à confirmer) | deux navigateurs |
| W7 | sons et écrans | essai à la main |
| W8 | mise en ligne : Dockerfile, Render, revue de sécurité (vérifier que ni `ladybug.debug` ni `LADYBUG_DEBUG` ne sont définis) | partie depuis l'extérieur |
| W8 (faite le 17/12/2026 : W8a fruits et ménage, W8b code d'accès, W8c limites, W8d conteneur et en-têtes ; W8e mise en ligne faite le même jour : Render, revue de sécurité, mémoire mesurée ; débit brut de 0,3 Mo/s par partie car la compression des messages ne passe pas le proxy de Render : suite en W10) | voir `doc/deploiement.md` | |
| W9 | filtre anti-triche par perception (9.4) ; réduire alors `lamp.ts`, copie de `VisibilityRule` dans le front (W9a, mode lampe filtré par le serveur, faite le 12/12/2026) | tests de perception |

### À régler en route
- Versions (vérifiées le 10/12) : PixiJS 8.23, Vite 8.4, Vitest 5.1, TypeScript 6.0.3, Node v26.15.0 téléchargé par `frontend-maven-plugin` (construit sur les trois systèmes, pas seulement Ubuntu).
- W4a (jouable) puis W4b (mouvement fluide, états des fantômes, mesure du réseau et compression).
- Les trois rendus à tuiles : étape à part, avant la mise en ligne.
- Branche que Render déploie (`develop` ou versions publiées) : à décider en W8.

### Réflexions de conception (10/12/2026, après la PR #197)
Propositions à valider au début de chaque sous-étape. Décidé : les sons et les fruits, et les trois points de W1 ci-dessous (« Oui, vas-y » du 10/12).

#### W1 : les messages
- **Fait** (PR #201, fusionnée le 10/12) : `LobbyState` (le nom `Lobby` est pris dans le cœur), `Frame.contents` (seulement les cases qui portent quelque chose), lecture stricte, référence `src/test/resources/protocol/contract-v1.json` (relisible par les tests du front, W4).
- Couverture : le rapport agrégé de swing ignore les modules dont swing ne dépend pas. Le rapport du protocole est ajouté à `sonar.coverage.jacoco.xmlReportPaths` et lu par `couverture-branche` ; **même chose à prévoir pour `ladybug-server`** (W3).
- Réutiliser les records du cœur (`GhostSnapshot`, `LadybugSnapshot`, `Position`, enums). Un test de contrat compare le JSON à un fichier de référence : s'il change, la version du protocole augmente.
- `CellSnapshot` mélange la forme de la case (bordures, mur, résurrection, téléportation) et son contenu (`point`, `megaPoint`, `idRefFruit`). Les séparer : `Layout` (formes, à la connexion et à chaque changement de `layoutVersion`) et `Frame` (à chaque battement, gommes et fruits en entier ; différences seulement si la taille mesurée en W3 l'impose).
- Navigateur → serveur : `Hello`, `Move` (enum de direction propre au protocole), messages du salon. Serveur → navigateur : `Welcome` ou `Rejected`, `Layout`, `Frame`.
- `MessageCodec` (Jackson, version de Spring Boot) ; toute erreur lève `ProtocolException`, avec un test par erreur.
- Commits : module et pom (rapport JaCoCo agrégé, règle ArchUnit « ni Spring, ni Swing, ni desktop ») ; messages et codec ; test de contrat et `ARCHITECTURE.md`.

#### W2a : fait (10/12/2026)
- `GameLoop` (cœur, `engine.model`) : horloge remplaçable, `submit(Runnable)` vidée avant chaque battement. Clavier et manettes restent sur le fil Swing, sans passer par la file.
- `ConnectedPlayers` donne le personnage et sa boîte aux lettres (`inputOf`) ; **le contrôleur réseau (serveur, paquet `engine.controller`) écrit la direction** (règle `onlyControllersWritePlayerInputs`). `InputSource` et `Lobby` inchangés (salon à plusieurs : W6).
- `GameModel.startWithHumanGhosts` : départ au niveau 1.
- `VisibilityRule` : paquet `visibility` du cœur.
- Sons : WAV et `WavSoundDurations` (sans `javax.sound`) dans le cœur ; remplace le report à W7.
- Reste en W2b : `revealedCells`, boucle planifiée, JaCoCo de `ladybug-server` (`sonar.coverage.jacoco.xmlReportPaths`, `couverture-branche`) ; le serveur ne doit jamais appeler `programForceExit`.

#### W2b : fait (10/12/2026)
- `modules/ladybug-server` (sans web) : `ServerApplication` (même XML), `ScheduledGameLoop`, `NetworkController` (paquet `engine.controller`), `MessageFactory`, `GameBroadcaster`, `MessageSink`. `ladybug.server.autostart=false` coupe la boucle dans les tests.
- Filtré dès maintenant : murs, gommes, téléporteurs, fantômes et portes enfouies d'une zone non révélée. Reste en W9 : mode lampe, données de l'ordinateur dans `GhostSnapshot`.
- Pour W3 : implémenter `MessageSink` ; envoyer le dernier `Layout` à chaque nouvel arrivant ; sauvegarde dans le dossier temporaire `ladybug-server`.

#### W3 : fait (10/12/2026)
- WebSocket sur `/game` : `GameWebSocketHandler`, `ClientSessions` (le `MessageSink`), `ClientConnection` (file d'envoi bornée à 100 messages, un fil virtuel ; remplace le décorateur de Spring, qui laisse le fil du jeu bloqué).
- Sans comptes : noms `joueur-N`, serveur limité à `localhost` (**à ouvrir en W5 / W8**, avec le port de Render). `ChooseCharacter` et `Start` minimaux, `Ready` ignoré, `LobbyState` en W6.
- Déconnexion : personnage libéré, rien de plus (C57 en W6).
- Mesuré au niveau 1 : `Layout` 31,5 ko (une fois), `Frame` 12,3 ko, soit environ 307 ko/s et 1,1 Go par heure et par joueur. C'est du JSON brut (le client Java ne compresse pas) ; les fantômes n'en font que 1,2 ko, les données de l'ordinateur ne pèsent donc pas lourd. Mémoire : 98 Mo (serveur et client de test, sur PC). **À décider** après avoir mesuré en W4, dans le navigateur, ce qui passe vraiment : la compression `permessage-deflate` (à vérifier avec Tomcat) peut suffire, sinon différences entre deux `Frame`. Mémoire et processeur sur Render : reportés à W8.
- La partie complète reste testée dans `ServerGameTest` (horloge simulée).

#### Zones cachées et portes secrètes
- Aujourd'hui, la règle « qui voit quoi » est dans la vue Swing (`ScreenBlockView#displayRevealed`, `DoorPainter`) et le `GameSnapshot` contient le vrai labyrinthe.
- Proposition : règle de révélation déplacée dans le cœur (W2, golden master inchangé) ; `Layout` n'envoie que le labyrinthe déguisé ; chaque `Frame` ajoute `revealedCells` (vraies cases révélées, gommes comprises) ; `hiddenCells` jamais envoyé. La limite « lisibles jusqu'à W9 » disparaît alors pour les zones cachées.
- **Décidé** (10/12) : révélation partagée, comme aujourd'hui. `revealedCells` est défini en W1, rempli en W2.

#### Améliorations pour les autres modules (golden master identique)
| Amélioration | Où | Quand |
|---|---|---|
| `GameLoop` commune dans le cœur, horloge remplaçable ; Swing, serveur, libGDX et Android ne font que la réveiller | cœur, swing | W2 |
| File de commandes appliquée au début de chaque battement, sur un seul fil ; clavier, manettes et réseau la remplissent | cœur, swing, desktop | W2 |
| Contrôleur indépendant de l'appareil (`InputSource` ou joueur connecté) | cœur | W2 |
| Forme et contenu des cases séparés aussi dans le cœur | cœur, vues | plus tard |

#### Salon, durée des sons
- `LobbySnapshot` n'a qu'un curseur (`activeRow`, `activeColumn`), inutilisable à cinq navigateurs. **Décidé** (10/12) : chacun choisit son personnage, un « organisateur » lance la partie ; messages `ChooseCharacter`, `Ready`, `Start`.
- Durées des sons : réglé en W2a (WAV et lecture dans `ladybug-core`). Reste en W7 : une seule source pour les images et les sons, servie au navigateur.

#### À prévoir en route
- W3, W8 : mémoire et processeur de Render gratuit à mesurer tôt ; page « serveur en cours de réveil ».
- W3, W4 : le client Java de test joue une partie complète (attention à D35) ; front testé avec Vitest ; construction du front sur Ubuntu seulement.
- W4 : interpoler entre deux images (25 par seconde reçues, 60 affichées) ; vérifier que la direction demandée est gardée jusqu'au croisement ; choisir lequel des quatre rendus le front reproduit.
- W5, W6 : rôle « organisateur » (lancer, arrêter, exclure) ; un compte reconnecté retrouve son personnage, sinon l'ordinateur pilote le fantôme (C57) ; pause à décider si Ladybug se déconnecte.
- W3, W9 : `GhostSnapshot` envoie aussi des données de l'ordinateur (`target`, `maximumAttackDist`, `moveStyle`, `speedIndex`) : poids à mesurer, avantage possible à un joueur curieux.
- W7 : un bouton à cliquer avant la partie (le navigateur bloque le son sinon).

#### Images et sons
- Les sons sont ceux du jeu d'arcade d'origine (classicgaming.cc), les fruits viennent d'un visuel Dribbble retouché ; les autres images sont de Frédéric.
- **Décidé** : Frédéric refera les sons et les fruits (mêmes noms de fichiers, même taille d'image : aucun code à changer).
- En attendant, W8 : images et sons servis seulement aux comptes connectés.

#### W4b : cadrage validé le 11/12/2026, **faite** (PR #209)
- **W4b** (branche `etape-15b-w4b-front-fluide` ; front seul, puis le mode debug ajouté en route, avec `debugHiddenCells` dans `Layout`) : 1. boucle de rendu et dessins conservés ; 2. interpolation ; 3. bouche de Ladybug, clignotement des fantômes, agonie ; 4. portes qui pulsent, murs dorés, voile du mode lampe.
- **Interpolation avec une image de retard** (jusqu'à 40 ms) plutôt que deviner la suite. Saut sans glisser : téléportation, nouveau labyrinthe, réapparition, sortie d'une zone cachée, plus d'un pas (12 pixels). Le mouvement n'est exact que si les images arrivent à l'heure : une image en avance dans un virage coupe le coin (à remesurer en W4c).
- L'agonie reproduit la cadence du bureau telle quelle (finie vers la moitié, calculée pour 19 images).
- **W4c, fait le 11/12** : `permessage-deflate` est déjà actif (Tomcat), environ 12,4 ko par image en texte, 0,2 ko estimés une fois compressée avec les précédentes, soit 5 ko/s au lieu de 309. **Pas de différences entre images.** À revérifier sur Render (W8).
- Arrivée des images mesurée sur PC (500 images) : 40 ms en moyenne, de 12 à 66 ms, 8 % sous 25 ms et 8 % au-delà de 55 ms (sans doute la précision de l’horloge de Windows, non vérifié). Rien de changé tant que cela ne se voit pas ; à remesurer sur Render.
- Réglé en W4c : les pages sont servies avec `Cache-Control: no-cache` (le navigateur ne garde plus un ancien `index.html`).

#### W6a : salle d'attente, avant W5 (décidé le 11/12/2026)
- Une seule salle, sans compte : le premier arrivé choisit le nombre de joueurs, chacun reçoit un personnage libre, décompte de 3 s, « Lancer maintenant », les autres regardent.
- Au plus 4 humains (C52 : un fantôme reste à l'ordinateur).
- Remis à plus tard : comptes (W5), base et Flyway, plusieurs salles, prénoms, reconnexion (C57).

#### W6b : bouton « Prêt » (décidé le 12/12/2026, après l'essai à deux PC)
- L'arrivant recevait un fantôme et n'avait que 3 s pour en changer.
- Chaque joueur confirme avec « Prêt » ; départ au clic de l'organisateur seulement (quand tous les présents sont prêts et que Ladybug est tenue), puis décompte 3, 2, 1. Remplace le départ automatique de W6a.
- Salle allégée (13/12/2026, PR #223) : petit nom retiré, une ligne par joueur avec image, coche et « Changer » ; cadre au milieu du niveau. Protocole 2 inchangé.

### Menu et sessions (validé le 13/12/2026, avant W7)
Menu à gauche (Solo, Multijoueur, Paramètres, Crédits, Quitter), jeu de présentation à droite ; il remplace la salle d'attente actuelle. Web seulement, joueurs anonymes.
- Solo : partie privée, le joueur est Ladybug, fantômes à l’ordinateur, départ direct avec 3, 2, 1.
- Multijoueur : hôte ou invité. L’hôte choisit le nombre de joueurs puis « Créer » : code de 4 à 6 caractères (sans O/0 ni I/1), lien `?session=CODE`, salle (Prêt, icônes), « Lancer » avec décompte. L’invité saisit le code ou ouvre le lien. Pas de liste des sessions.
- Hôte : choisit son personnage ou « Regarder » ; s’il part, le plus ancien le remplace. Nombre, lampe et niveau modifiables jusqu’au lancement.
- Session pleine ou partie lancée : l’arrivant est spectateur. Fin de partie : retour dans la salle de la même session.
- Paramètres : mode lampe et niveau de départ, par partie (plus par serveur). « Quitter » : quitte la partie ou la salle.
- Limite : 3 parties en même temps par défaut (`ladybug.maxGames`), la vitrine ne compte pas.

| Étape | Contenu | Vérification |
|---|---|---|
| S1 | serveur : fabrique et registre de parties, un contexte Spring par partie (option A), limite, fermeture quand le dernier joueur part ; écran inchangé | deux parties sans se gêner, refus au-delà |
| S2 | protocole 3 : `playSolo`, `createSession`, `joinSession`, `leave`, `settings`, `sessionCreated`, refus | tests aller-retour |
| S3 | réglages par partie, hôte transmis, spectateurs, retour dans la salle | tests de `WaitingRoom` |
| S4 | vitrine : une partie de présentation partagée | tourne sans joueur |
| S5 | web : menu, vitrine, Paramètres, Crédits ; la salle d’attente reste sous « Multijoueur » | Vitest, essai à l’écran |
| S6 | web : Solo, « Quitter » | partie jouée |
| S7 | web : Multijoueur ; partie commune en lecture seule (reportée de S4 et S5) | essai à deux PC |
| S8 | doc, plan, clôture | – |

**Chantier terminé le 13/12/2026** (PR #226 à #242, puis S8), essai à deux PC réussi. Écarts par rapport au cadrage : « Rejouer » à la fin d'un solo (au lieu d'un retour) ; code et lien vus de l'organisateur seul, avant le lancement ; « Paramètres » bloqués pour les invités et en jeu ; largeur du jeu fixe, bandeau niveau, score et vies sous le labyrinthe.

**Retouches du 14/12/2026** (PR #247 et #248, demandes de Frédéric, elles remplacent le menu à gauche) : hors partie, menu au centre avec une poursuite animée et sans labyrinthe ; en jeu, pas de menu, Échap propose de quitter ; la case « Mode lampe » ne vaut qu’à plusieurs, le solo tire la lampe au hasard dès le niveau 4 ; Ladybug en relief.

**Suite du 14/12/2026** : les images sont passées dans `ladybug-core` (PR #251) ; la page joue les sons (PR #252, la partie « sons » de W7) ; au lancement, le niveau et sa lampe s'affichent aussitôt, le décompte se fait pendant la musique et ne s'annule plus (PR #253).

Ensuite : plusieurs Ladybug (rouge, vert, violet) en même temps, questions puis plan ; puis le reste de W7 (écrans).

### W10 : images en différence (piste B, décidée le 17/12/2026)
Objectif : passer d'environ 12 Ko à environ 2,3 Ko par image (0,3 à 0,06 Mo/s par partie). Branche `etape-w10-delta`, un commit par sous-étape, une PR à la fin.
- **B1** (faite) : mesure par champ ; `contents` 84 % du poids, change dans 4 % des images ; `ghosts` 11 %, change dans 79 % des images.
- **B2** (faite le 17/12/2026) : `ServerMessage.FrameDelta` (champs `null` = inchangés, `@JsonInclude(NON_NULL)`, `layoutVersion` toujours présent), `Protocol.VERSION` 11, `contract-v11.json` (renommer le v10, recopier `target/protocol-contract-actual.json`), `SampleMessages`, `messages.ts` et `PROTOCOL_VERSION`, imports de `contract-v10.json` dans `sample-frame.ts` et `contract.test.ts`. Le décodeur (`FAIL_ON_MISSING_CREATOR_PROPERTIES`) refuse un delta à champs absents : tester par arbres JSON.
- **B3** (faite le 17/12/2026) : `FrameDiffer` (classe pure), `GameBroadcaster` (dernière image envoyée, par partie ou par personnage en mode lampe), `ClientSessions`/`ClientConnection` (image complète pour un nouveau client, après `layout`, toutes les 50 images) ; **écart décidé en cours de route : la différence est calculée dans `ClientSessions`, base par connexion, `GameBroadcaster` inchangé** ; `sounds` et `scoreMessages` repartent à chaque image non vide.
- **B4** (faite le 17/12/2026) : le navigateur garde la dernière image complète et recolle les deltas dans `connection.ts` (ou `frame-assembler.ts`) ; `session.ts`, `page.ts` et `stage.ts` ne changent pas.
- **B5** (faite le 17/12/2026) : mesure avant/après (script `fields.mjs`), essai à la main dans Chrome (solo, multijoueur, mode lampe, changement de niveau), docs (`doc/serveur-web.md`, `decisions.md`), déploiement Render après fusion. Résultat mesuré en local : 12,1 Ko → 1,65 Ko par image (solo), 0,3 → 0,04 Mo/s ; essai solo fait dans le navigateur intégré, multijoueur et changement de niveau couverts par les tests Java seulement ; déploiement Render à faire après la fusion.
- **B6** (19/12/2026, branche `etape-w10-fluidite`) : saccades vues seulement sur Render. Cause : glissement de 40 ms compté depuis l'arrivée de chaque image, alors que par Internet elles arrivent par à-coups. Remède : tampon de lecture dans le navigateur (`net/playout.ts`, trois images d'avance, battement ajusté de ±10 %, rattrapage au-delà de huit), glissement compté depuis l'heure prévue (`stage.ts`), état du tampon dans le mode debug. Pas de numéro de battement dans `Frame` (protocole inchangé). Vérification finale sur Render après fusion.
