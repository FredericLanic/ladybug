# Le serveur web de Ladybug

État décrit : étapes W4a, W6b, W9a, menu et sessions S1 à S8, plusieurs Ladybug (protocole version 12).

## 1. Vue d'ensemble

```
Navigateur                                Serveur (un seul jar)
┌────────────────────┐   HTTP : la page   ┌─────────────────────────────┐
│ FRONT (TypeScript) │ ◄───────────────── │ Tomcat intégré, port 8080   │
│  dessin PixiJS     │                    ├─────────────────────────────┤
│  clavier           │ ◄═══ WebSocket ══► │ BACK (Spring, Java)         │
└────────────────────┘      /game         │  la partie, les fantômes    │
                                          └─────────────────────────────┘
```

| Module | Rôle |
|---|---|
| `ladybug-server` | back : fait tourner la partie, tient le WebSocket |
| `ladybug-web` | front : affiche ce qu'il reçoit, envoie les demandes |
| `ladybug-protocol` | les messages échangés |
| `ladybug-core`, `ladybug-spring` | les règles du jeu et leur assemblage |

**Le serveur décide de tout.** Le navigateur envoie des demandes (« je veux aller à gauche »), jamais un état du jeu.

## 2. Lancer

Après `mvn clean verify` :

```
java -jar modules/ladybug-server/target/ladybug-server-0.10.0-SNAPSHOT.jar
```

- La page est sur http://localhost:8080, depuis ce poste seulement.
- **Code d'accès** (W8b) : avec `--ladybug.access.code=<code d'au moins 10 caractères>` (ou la variable d'environnement `LADYBUG_ACCESS_CODE`), le navigateur doit d'abord donner ce code : sans lui, ni page, ni image, ni son, ni WebSocket. Il reçoit alors un cookie de 30 jours (`HttpOnly`, `Secure`, `SameSite=Lax`) ; un changement de code déconnecte tout le monde. Au total, 30 codes faux par minute sont acceptés, puis la porte reste fermée jusqu'à la minute suivante. Sans code, le serveur reste ouvert (jeu en local) ; avec `--ladybug.access.required=true` (serveur en ligne), il refuse de démarrer sans code. Le cookie étant `Secure`, ce mode demande HTTPS ou `localhost` : il ne marche pas en Wi-Fi sur `http://192.168…`, sauf avec `--ladybug.access.secureCookie=false` : le cookie passe alors en clair, à réserver à un Wi-Fi privé (le serveur en ligne le refuse). Le code ne se met jamais dans le dépôt.
- Pour jouer à plusieurs sur le même Wi-Fi, ajouter `--server.address=0.0.0.0` ; les autres ouvrent `http://<adresse du poste>:8080`. Certains Wi-Fi empêchent les appareils de se voir : le partage de connexion d'un téléphone passe alors. L'adresse du poste : `ipconfig` sur PC, `ipconfig getifaddr en0` sur Mac.
- Avec `0.0.0.0`, **toute personne du même réseau peut jouer** (pas de compte) : seulement sur un Wi-Fi privé, et sans jamais ouvrir de port sur la box.
- **Salle d'attente** (une par session) : le créateur de la session, l'organisateur, choisit le nombre de joueurs et le nombre de Ladybug (de 1 à 4) ; les autres attendent ce choix. Chacun a alors sa ligne : un personnage libre, Ladybug ou fantôme (modifiable), et « Prêt ». La couleur d'un Ladybug dépend de son nom. Après « Prêt », le nom du personnage remplace la liste, avec une coche verte et le bouton « Changer ». Chacun voit les autres et s'ils sont prêts ; l'image de chaque personnage accompagne son nom, le tout dans un cadre du menu. Rien ne part tout seul : le bouton « Lancer », sous les joueurs et visible de l'organisateur seul, reste grisé puis s'active quand tous les joueurs présents sont prêts et que l'un d'eux tient un Ladybug, de n'importe quelle couleur. Au lancement, tout Ladybug que personne ne tient est piloté par l'ordinateur ; le niveau se charge aussitôt (sans l'attente « Prêt » du bureau), avec sa lampe ; « Niveau N », « Prêt ? » puis 3, 2, 1 s'affichent au milieu, une seconde chacun, et les personnages bougent à la fin. C'est le cœur qui dit l'étape (`OpeningStep`), portée par chaque image ; le bureau écrit les mêmes, en local comme en ligne, avec le niveau et le décompte en chiffres romains (sa police n'a pas de chiffres ordinaires). La partie ainsi lancée ne s'annule plus. Elle s'arrête quand un camp (les Ladybug ou les fantômes) qui avait des joueurs au lancement n'en a plus. Après une partie, l'ordinateur reprend tous les fantômes, qui bougent sur l'écran de présentation, et chacun confirme de nouveau.
- Le niveau sauvegardé va dans le dossier temporaire `ladybug-server`, à part de celui du bureau.
- Développement du front : `npm run dev` dans `modules/ladybug-web`, avec le serveur lancé à côté. Vite relaie `/game` vers le port 8080.

### Jouer depuis un autre ordinateur de la maison

Sur le poste qui fait serveur, lancer après `mvn clean verify` :

```
java -jar modules/ladybug-server/target/ladybug-server-0.10.0-SNAPSHOT.jar --server.address=0.0.0.0
```

**PC (Windows)** : le pare-feu peut bloquer le port, par exemple quand le Wi-Fi est classé « Privé » et que la règle de Java ne vaut que pour « Public ». Dans un PowerShell **administrateur**, une seule fois :

```powershell
New-NetFirewallRule -DisplayName "Ladybug 8080 LAN" -Direction Inbound -Protocol TCP -LocalPort 8080 -Profile Private -RemoteAddress LocalSubnet -Action Allow
```

Pour refermer l'accès :

```powershell
Remove-NetFirewallRule -DisplayName "Ladybug 8080 LAN"
```

**Mac** : si le pare-feu demande d'autoriser les connexions entrantes pour `java`, accepter.

Sur l'autre ordinateur, ouvrir `http://<adresse du poste>:8080`. Si la page ne s'affiche pas :

- tester le port depuis cet ordinateur : `Test-NetConnection <adresse du poste> -Port 8080` (PC) ou `nc -vz <adresse du poste> 8080` (Mac) ;
- vérifier sur le poste serveur que le programme écoute : `netstat -ano | findstr :8080` (PC) ou `lsof -iTCP:8080 -sTCP:LISTEN` (Mac) ;
- un antivirus qui a son propre pare-feu (Bitdefender) peut aussi bloquer : y classer le Wi-Fi en « Home/Office ».

## 3. Le back

Au démarrage, le serveur ne contient que le web. Chaque **partie** a son propre contexte Spring, enfant de celui du serveur, qui charge le même `application-context.xml` que le jeu de bureau, sans fenêtre, son ni manette. 3 parties au plus (`ladybug.maxGames`) ; une partie sans navigateur est fermée. La **partie commune** est à part : ouverte au démarrage du serveur, elle ne compte pas dans la limite et ne se ferme qu'à son arrêt. Elle se regarde seulement : le navigateur n'entre pas dans sa salle, il n'y obtient ni personnage ni rôle d'organisateur, et les demandes de salle y sont refusées. Un navigateur la rejoint d'abord. Il peut ensuite jouer seul (`playSolo`), créer une session et recevoir son code de 4 caractères (`createSession`), en rejoindre une (`joinSession`) ou revenir à la partie commune (`leave`). Le mode lampe et le niveau de départ se règlent par partie ; la page propose toutes ces actions. Chaque place a son dossier de sauvegarde (`game-1`, `game-2`…), la partie commune aussi (`game-0`).

| Classe | Rôle |
|---|---|
| `ServerApplication` | le point d'entrée |
| `WebSocketConfiguration` | relie `/game` au gestionnaire |
| `GameWebSocketHandler` | reçoit les messages des navigateurs |
| `GameRegistry` | les parties en cours et leur limite |
| `GameFactory` | fabrique une partie |
| `GameSession` | une partie et ses objets |
| `GameConfiguration` | les objets du serveur propres à une partie |
| `controller.NetworkController` | transforme une demande en ordre pour le jeu |
| `controller.WaitingRoom` | la salle d'attente : places, réglages et départ de la partie |
| `ScheduledGameLoop` | réveille le jeu à intervalle régulier |
| `GameBroadcaster` | à chaque battement, prépare les messages |
| `MessageFactory` | traduit la photo de la partie en message |
| `ClientSessions` | la liste des navigateurs accueillis |
| `ClientConnection` | la file d'envoi d'un navigateur |

### Les trois sortes de fils

C'est le point le plus important du serveur.

| Fil | Ce qu'il fait | Ce qu'il ne fait pas |
|---|---|---|
| fils réseau (Tomcat) | lisent les messages | toucher au jeu |
| **le fil du jeu** (un par partie) | exécute les ordres, fait battre le jeu, prépare les messages | attendre le réseau |
| un fil virtuel par file d'envoi | écrit vers un navigateur | toucher au jeu |

Comme un seul fil touche à chaque partie, aucun verrou n'est nécessaire dans le modèle.

### Le rythme

Un battement dure 40 ms, soit 25 par seconde. Le fil du jeu se réveille toutes les 20 ms. Après un retard, il rattrape 5 battements au plus. Une erreur pendant un réveil est notée dans les logs, sans arrêter la boucle.

## 4. Le front

| Dossier | Rôle |
|---|---|
| `src/main.ts` | point d'entrée |
| `src/ui` | la page et ses éléments |
| `src/net` | la liaison WebSocket |
| `src/protocol` | les messages, en TypeScript |
| `src/game` | ce que la page sait de la partie |
| `src/input` | le clavier et la manette |
| `src/render` | le dessin avec PixiJS |

La liste des personnages proposés contient Ladybug, puis les fantômes, tels que la salle d'attente les envoie.

Hors partie, le labyrinthe est caché et le menu (`src/ui/menu.ts`) est au centre de l'écran, à une place fixe. Comme au bureau, rien n'est ouvert à l'arrivée : « Multijoueur », « Paramètres » et « Crédits » ouvrent leur rubrique juste sous leur bouton, un second clic (ou Échap, ou B à la manette) la referme. Au lancement, le menu disparaît et le labyrinthe prend l'écran ; Échap propose alors de quitter la partie (« Oui » / « Non », le jeu continue pendant la question). Ladybug y est en relief comme au bureau : ses images (`src/assets/ladybug/`) sont composées d'avance, une par position de la bouche et par direction. Au-dessus du titre, Ladybug et les quatre fantômes se poursuivent, les fantômes en ondulant, avec entre eux un écart tiré au hasard à chaque traversée ; chacun accélère et ralentit aussi un peu (`src/ui/chase.ts` ; le reste en CSS, bandes d'images `src/assets/chase-*.png` composées comme au bureau ; immobile si l'appareil réduit les animations). Le titre est suivi de Ladybug (`src/assets/title-ladybug.png`, la vue fixe du bureau : `up2.png` et le logo, tournés vers la droite, éclairés par `BallLighting`). « Multijoueur » propose dans la partie commune de créer une session (2 joueurs et 1 Ladybug au départ, l'organisateur les change dans la salle) ou d'en rejoindre une par son code ; dans une session, tant que la partie n'est pas lancée, il montre à l'organisateur seul son code et son lien (`?session=CODE`, suivi une seule fois par chargement de la page), chacun avec une icône de copie (`src/ui/copy.ts`, qui marche aussi en `http` par l'adresse réseau), et la salle d'attente. Pendant la partie, un bandeau sous le labyrinthe donne le niveau, le score et les vies (un rond bleu par vie ; au-delà de 5, leur nombre et un seul rond). Entre deux écrans, un texte s'écrit au milieu du labyrinthe, comme au bureau : « Niveau N » au début d'un niveau (au départ d'une partie, les étapes du départ prennent sa place), « Prochain niveau » à la fin, « Fin du jeu » ou « Victoire ! » à la fin de la partie (`src/ui/announcement.ts`) ; le décompte et la perte de la liaison passent avant. Quand la partie est finie, le menu revient. Si la liaison avec le serveur se coupe, « Connexion perdue » s'affiche au milieu du labyrinthe. Les sons sont joués par la page (`src/audio/sounds.ts`, Web Audio) d'après la liste portée par chaque image, avec les `.wav` de `ladybug-core` et les règles du bureau ; le navigateur ne les permet qu'après un premier clic ou une première touche, et le bouton 🔊 en haut à gauche les coupe, choix retenu. « Paramètres » retient le mode lampe (à plusieurs : allumée à chaque niveau si la case est cochée, jamais sinon ; en solo la case ne compte pas, la lampe est tirée au hasard à partir du niveau 4) et le niveau de départ, envoyés au clic sur « Solo » ou « Créer ». « Solo » ouvre une partie privée et, la partie finie, devient « Rejouer ». Une session, même rejointe par son lien, garde « Multijoueur » ouvert : refermer cette rubrique ou en ouvrir une autre fait quitter la session ; depuis une partie solo finie, « Multijoueur » la quitte aussi. Le serveur ne dit pas dans quelle partie on est : la page le déduit de l’accueil (`welcome`) qui suit sa demande.

### La manette

La page lit une manette Xbox (`src/input/gamepad.ts`, « Gamepad API » du navigateur) ; `src/ui/pad-controls.ts` donne son rôle selon l'écran, `src/ui/pad-navigation.ts` déplace la sélection dans le menu et la salle.

| Bouton | Menu et salle | Partie |
|---|---|---|
| Sticks | le gauche choisit, comme la croix | déplacer |
| Croix | changer d'élément, ou la valeur d'une liste | vers le haut : couper le son |
| A / B | valider / revenir (ou quitter la salle) | oui / non à « Quitter ? » |
| ≡ | lancer la partie | rien : le serveur ne connaît pas la pause |
| ⧉ | tenu : l'aide | « Quitter ? » |

- Une seule manette par page. Le code de session se tape au clavier.
- Une page qui n'est pas au premier plan ignore la manette.
- Un stick tenu envoie sa direction dix fois par seconde : au-delà de 60 messages par seconde, le serveur coupe la liaison.
- Les navigateurs réservent la manette aux adresses sûres (`https`, ou `localhost`) : par `http://192.168…`, elle peut ne pas marcher.

### La langue

La page est en anglais, ou en français pour un navigateur en français ; le choix fait dans les Paramètres est retenu. Les textes sont dans `src/i18n/dictionary.ts`, et ceux de `index.html` portent un attribut `data-i18n`.

## 5. Le WebSocket

### Principe

Une connexion HTTP ordinaire : le navigateur demande, le serveur répond, c'est fini. Un WebSocket reste **ouvert**, et chacun envoie quand il veut. Le jeu en a besoin : les fantômes bougent même si le joueur ne fait rien.

La page se connecte à l'adresse qui l'a servie : `ws://` en HTTP, `wss://` (chiffré) en HTTPS.

### Les messages

Du texte JSON. La propriété `type` dit de quel message il s'agit.

**Du navigateur vers le serveur**

| `type` | Contenu | Quand |
|---|---|---|
| `hello` | `protocolVersion` | dès l'ouverture, obligatoire |
| `chooseCharacter` | `character` (`null` : regarder) | avant la partie |
| `start` | rien | pour lancer la partie |
| `move` | `direction` : `UP`, `DOWN`, `LEFT`, `RIGHT` | à chaque touche |
| `ready` | `ready` | avant la partie : confirmer son personnage, ou se dédire |
| `expectPlayers` | `count` | l'organisateur choisit le nombre de joueurs |
| `ladybugCount` | `count` (1 à 4) | l'organisateur choisit le nombre de Ladybug |
| `playSolo` | `settings` : mode lampe, niveau de départ | ouvrir une partie privée, à soi seul |
| `createSession` | `expectedPlayers`, `settings` | ouvrir une partie à code |
| `joinSession` | `code` | rejoindre une partie à code |
| `leave` | rien | revenir à la partie commune |
| `settings` | `settings` | l'organisateur change les réglages avant le lancement |

**Du serveur vers le navigateur**

| `type` | Contenu | Quand |
|---|---|---|
| `welcome` | version, nom provisoire `joueur-N` | après `hello` |
| `layout` | la forme du labyrinthe | à l'arrivée, puis quand elle change |
| `frame` | état, niveau, score, personnages, vies de tous les Ladybug (`team`) et de tous les fantômes (`ghostLives`), avec pour chacun si ses vies comptent (`countsLives` : seuls les personnages des joueurs), gommes, portes, messages, sons | à chaque battement |
| `frameDelta` | seulement les champs de la `frame` qui ont changé (`layoutVersion` toujours présent) ; sons et messages de score absents = aucun | à chaque battement, après la première `frame` |
| `rejected` | `reason` | refus |
| `sessionCreated` | `code` | la session demandée est ouverte |
| `lobby` | joueurs, personnages, « prêt », décompte, Ladybug de la partie (nom, couleur) | à chaque changement dans la salle |
| `notice` | `code` | un message pour un seul joueur : son fantôme repris par l'ordinateur, ou rendu |

Le labyrinthe est lourd et change rarement : il est séparé de la `frame`.

**Images en différence** (W10) : le contenu des cases pèse 84 % d'une image et ne change que dans 4 % d'entre elles. `ClientSessions` garde donc, pour chaque connexion, la dernière image reçue, et n'envoie que ce qui a changé (`FrameDiffer`). Une image complète part à l'arrivée, après chaque `layout`, quand `layoutVersion` change et toutes les 50 images. Dans le navigateur, `frame-assembler.ts` recolle chaque `frameDelta` sur la dernière image complète : le reste de la page ne voit que des `frame`. Le décodeur Java, strict, refuse un `frameDelta` aux champs absents : le client de test (`WebSocketGameTest`) le recolle aussi.

**Tampon de lecture** (W10-B6) : par Internet, les images n'arrivent pas toutes les 40 ms pile (une en retard, puis deux collées). Le navigateur les faisait glisser 40 ms à partir de leur arrivée : un retard arrêtait le personnage, une rafale le faisait sauter. `net/playout.ts` garde maintenant trois images d'avance (80 ms de retard à l'écran) et les rend une par battement, en accélérant de 10 % quand il déborde et en ralentissant de 10 % quand il se vide. Le glissement part de l'heure prévue, pas de l'heure du dessin. Les labyrinthes passent par le même tampon pour garder l'ordre ; les sons, le bandeau et le panneau debug suivent les images. Au-delà de huit images en attente (onglet en veille), le tampon rattrape d'un coup. Le mode debug (Entrée) affiche l'état du tampon et le pire écart entre deux arrivées sur la dernière seconde.

### Une partie, du début à la fin

```mermaid
sequenceDiagram
    participant N as Navigateur
    participant S as Serveur
    N->>S: ouverture sur /game
    N->>S: hello (version 4)
    S->>N: welcome (joueur-1)
    S->>N: layout
    Note over N,S: la partie commune se regarde seulement
    N->>S: createSession
    S->>N: welcome, sessionCreated (code)
    loop 25 fois par seconde
        S->>N: frame
    end
    N->>S: chooseCharacter (Ladybug)
    N->>S: ready
    N->>S: start
    N->>S: move (LEFT)
    N--xS: fermeture : le personnage est libéré
```

### Le trajet d'une touche

1. Le front envoie `{"type":"move","direction":"LEFT"}`.
2. `GameWebSocketHandler` le lit sur un fil réseau.
3. `NetworkController` dépose un ordre dans la `GameLoop` (pattern **Command**).
4. Au battement suivant, le fil du jeu exécute l'ordre, puis fait avancer le jeu.
5. `GameBroadcaster` écoute le battement (pattern **Observer**) et prépare la `frame`.
6. `ClientSessions` l'écrit en JSON **une seule fois** pour tous les navigateurs (en mode lampe, une fois par personnage joué, plus une pour les spectateurs).
7. `ClientConnection` la dépose dans la file de chaque navigateur ; un autre fil l'envoie ([producteur-consommateur](patterns/producteur-consommateur.md)).

Une direction n'est prise en compte que pendant une partie, et si le joueur a un personnage.

### Les refus et les erreurs

| Cas | Effet |
|---|---|
| message illisible, `hello` absent ou répété, mauvaise version | `rejected`, puis connexion fermée (`POLICY_VIOLATION`) |
| personnage pris, lancement impossible, « Prêt » sans personnage | `rejected`, le joueur reste connecté |
| navigateur trop lent (100 messages en attente, soit 4 s) | déconnecté (`SESSION_NOT_RELIABLE`) |
| échec d'un envoi | déconnecté (`SERVER_ERROR`) |

La lecture est stricte : champ manquant, type inconnu ou texte en trop, le message est refusé.

### La version du protocole

Elle augmente dès qu'un message change de forme. Une page restée sur l'ancienne version est alors refusée. Un refus ne porte qu’un code (`RejectionReason`) : la page écrit la phrase. Les messages Java et TypeScript sont comparés à la même référence JSON dans les tests.

### Jouer en Wi-Fi avec un code d'accès

Le cookie du code est `Secure` : il ne passe pas en `http://192.168…`. Sur un **Wi-Fi privé** (WPA2 ou WPA3, aucun port ouvert sur la box), on peut le laisser passer en clair :

```powershell
java -jar modules/ladybug-server/target/ladybug-server-0.10.0-SNAPSHOT.jar --server.address=0.0.0.0 --ladybug.access.code=<10 caractères ou plus> --ladybug.access.secureCookie=false
```

- Les autres ouvrent `http://<adresse du poste>:8080`, saisissent le code, et restent connectés 30 jours.
- Le code circule alors **en clair** sur le Wi-Fi : seuls les appareils de ce réseau peuvent le voir. Ne jamais utiliser ce réglage en ligne : un serveur lancé avec `--ladybug.access.required=true` refuse de démarrer avec `secureCookie=false`.
- Sans `--ladybug.access.secureCookie=false`, le code ne marche qu'en HTTPS ou sur `http://localhost`.
- Autre solution, plus lourde : servir en HTTPS sur le réseau local (certificat créé avec `mkcert`, installé sur chaque appareil, puis réglages `server.ssl`).

## 6. Sécurité et limites actuelles

- Le serveur n'écoute que sur `localhost` sauf réglage contraire (`--server.address`). Sans comptes : un code d'accès commun, facultatif en local, obligatoire en ligne (voir « Code d'accès » plus haut).
- Ce qui est dans une zone cachée n'est pas envoyé : un joueur curieux ne peut pas le lire. Seule exception : un serveur lancé avec `-Dladybug.debug=true` envoie les cases cachées et les données internes des fantômes ; ce réglage reste coupé en ligne.
- En **mode lampe**, chaque joueur reçoit sa propre image (`frame`) : sa seule lampe (`lamps`), et les personnages, gommes, fruits, portes et messages à 4 cases ou moins. Ladybug hors de vue n'a pas de position (`ladybugVisible` faux). Un spectateur, ou un fantôme éliminé, reçoit tout.
- Restent connus de tous : les murs (envoyés en entier, hors zones cachées), les sons, le score et les vies. Sans comptes, un joueur qui ouvre un second onglet en spectateur voit tout (choix assumé).
- Pas de prédiction côté navigateur : chaque touche fait l'aller-retour.
- **En-têtes de sécurité et proxy** (W8d) : chaque réponse porte une politique de sécurité (`Content-Security-Policy`) et les en-têtes habituels ; derrière un proxy HTTPS, `--server.forward-headers-strategy=framework` fait lire l'adresse publique (détail : [deploiement.md](deploiement.md)).
- 3 parties privées en même temps au plus (`ladybug.maxGames`), en plus de la partie commune, qui se regarde seulement.
- **Limites contre les abus** (W8c) : 30 navigateurs connectés en même temps au plus (`ladybug.maxConnections`) ; un navigateur qui envoie plus de 60 messages par seconde (`ladybug.maxMessagesPerSecond`), plus de 10 codes de session inconnus (`ladybug.maxUnknownCodes`) ou un message de plus de 4 096 caractères est déconnecté. Un message illisible n'écrit plus qu'une ligne dans les journaux.
