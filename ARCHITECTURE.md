# L'architecture de Ladybug

Ce document s'adresse à quelqu'un qui découvre le code. Il répond à trois questions : **où est quoi**, **que se passe-t-il pendant une partie**, et **qu'est-ce qui empêche l'architecture de se dégrader**. Il est volontairement court : chaque paquet a sa propre description dans son `package-info.java`, chaque technique a sa fiche dans [`doc/patterns/`](doc/patterns/README.md).

Ladybug est un jeu de labyrinthe en **Java 21**, avec **Swing** pour l'affichage et **Spring Boot 3.5** pour assembler les objets (package racine `com.kycox.game`).

Les « étapes » et les numéros d'idées (I18, I29) cités ici sont ceux du chantier de modernisation du projet ; leur détail est dans le journal (voir la fin du document).

## 1. Les paquets, du plus bas au plus haut

Les onze paquets de premier niveau forment un empilement : un paquet n'utilise que ceux qui sont **sous** lui. Les chiffres ci-dessous viennent d'un comptage des imports dans le code.

```
engine      le moteur : relie modèle, vues, sons, contrôleurs   (sommet)
  │
presentation  les calculs d'affichage, sans dessin (contour des murs, rayons)
  │
snapshot    la photo de la partie, lue par les vues et les sons
  │
body        Ladybug et les fantômes
  │
maze  input le labyrinthe ; les ordres des joueurs
  │     │
constant    images, sons, statuts, données des niveaux
  │
tools       Position, hasard, horloges, calculs                 (base)

launcher · preferences · properties : démarrage et réglages, sans dépendance
```

| Paquet | Rôle en une phrase | Utilise |
|---|---|---|
| `tools` | La boîte à outils : `Position`, hasard rejouable, horloges, vitesses. | (presque rien) |
| `constant` | Les données : images, sons, polices, statuts, format et générateur de niveaux. | `tools` |
| `input` | L'ordre d'un joueur pour un personnage (`PlayerInput`), d'où qu'il vienne. | `tools` |
| `maze` | La grille, ses cases, ses murs, ses portes, le passage d'un niveau à l'autre, le plus court chemin. | `constant`, `tools` |
| `body` | Ladybug, les fantômes, leurs stratégies de déplacement et leurs actions. | `maze`, `input`, `constant`, `tools` |
| `snapshot` | La photo figée de la partie (`GameSnapshot` et ses `record`). | `body`, `constant`, `tools` |
| `assembly` | Une partie assemblée sans Spring (`GameAssembly`), pour Android et libGDX. Aucune classe du jeu ne le connaît. | tout le cœur |
| `presentation` | Les calculs d'affichage communs aux interfaces : contour et traits des murs, vue à la première personne. | `snapshot`, `tools` |
| `engine` | Le modèle de jeu, les contrôleurs, les vues Swing, les sons, les messages, le score. | tous les autres |
| `launcher` | Le mode de lancement, les emplacements des fichiers de réglage. | aucun |
| `preferences` | Les réglages propres au poste (son, aides à l'écran, debug, manette). | aucun |
| `properties` | Les réglages de `application.properties` et les options de lancement. | aucun |

**Pourquoi cet empilement ?** Deux raisons. D'abord, le **cœur du jeu** (`maze`, `body`, `snapshot`, le modèle de `engine`) ne doit connaître ni Swing ni AWT : il tourne sans écran, dans les tests comme, demain, sur un serveur de jeu en réseau. Ensuite, un empilement sans boucle se lit de bas en haut : pour comprendre `body`, on n'a pas besoin d'avoir lu `engine`.

Le point d'entrée est `Application` (le `main`, qui démarre Spring Boot) ; `MainLadybug` ouvre ensuite la fenêtre et démarre la boucle du jeu.

## 2. Ce qui se passe pendant une partie

Un « battement » est un pas de temps du jeu : **25 par seconde**.

1. **La boucle** (`engine.loop.SwingGameLoop`) : un timer Swing se réveille deux fois par battement ; le `BeatPacer` (`tools.timer`) décide quand faire battre le modèle, et rattrape un retard éventuel sans emballer le jeu.
2. **Le modèle** (`engine.model.GameModel.beat()`) : il fait avancer la partie selon son état (une classe par état : `GameModelGameIsPlaying`, `GameModelLadybugIsDead`…). Il lit les ordres des joueurs, déplace Ladybug et les fantômes (`body`) dans le labyrinthe (`maze`), compte les points.
3. **La photo** : en fin de battement, le modèle publie un événement Spring, `EventGameModel`, qui contient un `GameSnapshot` fabriqué par `GameSnapshotFactory`.
4. **Les spectateurs** : `CentralView` (le dessin), `GameSounds` (les sons) et `XboxOneController` (les vibrations de la manette) écoutent cet événement. Ils ne lisent que la photo, jamais le modèle vivant.
5. **Les ordres** : `KeyboardController` et `XboxOneController` écrivent ce que veulent les joueurs dans des `PlayerInput` (via `PlayerInputs`, le tableau « qui joue quel personnage »). Le modèle les relit au battement suivant. Les ordres qui changent l'écran ou la partie (pause, quitter, retour au menu) passent par `ControlTarget` (`ladybug-desktop`, sans type Swing) : `LocalControlTarget` les renvoie au modèle du poste, `OnlineControlTarget` à la session en ligne. Ceux qui n'existent que pour le jeu du poste (pause, camouflage, lampe) sont dans `LocalGameControls`, donnée par `ControlTarget.localGame()` et vide en ligne. La boucle (`SwingGameLoop`) fait lire les manettes avant chaque battement par `PadPolling` ; les vibrations restent sur l'événement.

```
 clavier / manette ──► PlayerInput ──► GameModel.beat() ──► GameSnapshot
        ▲                                   │                    │
        │                                   ▼                    ▼
   joueur voit ◄────────── CentralView · GameSounds · manette ◄───┘
```

C'est le motif **Observer**, porté par les événements de Spring : le modèle prévient, il ne sait pas qui écoute. C'est ce qui permettra d'ajouter le réseau (étape 9) sans toucher au modèle : une photo se transporte, un objet vivant non. Voir les fiches [Game Loop](doc/patterns/game-loop.md) et [Snapshot](doc/patterns/snapshot.md).

## 3. Ce qui se règle sans recompiler

Beaucoup de choses sont des **données**, pas du code. On les change à côté du jar, sans recompiler :

| Quoi | Où | Pour en savoir plus |
|---|---|---|
| Les fantômes (couleur, stratégie, vitesse, pouvoirs), la difficulté (`application-context.xml`), les couleurs du labyrinthe (`maze.theme.*` dans `ladybug.properties`) | `application-context.xml`, `ladybug.properties` | [Configuration externalisée](doc/patterns/configuration-externalisee.md) |
| Les niveaux (grille, départ, téléporteurs, portes, zones cachées) | `levels/*.txt` | [`doc/format-niveau.md`](doc/format-niveau.md) |
| L'apparence, les options de lancement | `ladybug.properties`, `application.properties` | [`doc/outils-et-options.md`](doc/outils-et-options.md) |
| Les textes (français, anglais) | `messages*.properties` | |

Un fichier posé dans le dossier courant (ou son sous-dossier `config/`) l'emporte sur celui du jar (`launcher.ConfigLocations`).

Les **fantômes** ne sont pas des classes (`Krok`, `Fizz`…) : il n'y a qu'une classe `Ghost`, assemblée par le XML à partir d'une stratégie de déplacement et d'une politique de vitesse. Voir [Strategy](doc/patterns/strategy.md), [Decorator](doc/patterns/decorator.md) et [Composition plutôt qu'héritage](doc/patterns/composition-plutot-qu-heritage.md).

Les **niveaux** viennent de fichiers (`constant.level.file`), puis de niveaux inventés par un générateur (`constant.level.generator`) une fois les fichiers épuisés. Un même format décrit aussi les murs qui changent pendant la partie (portes, chemins cachés), pilotés par `maze.MazeChange` et `maze.MazeChangeScheduler`.

## 4. Ce qui protège l'architecture

Ces garde-fous tournent à chaque `mvn verify` et à chaque pull request.

| Garde-fou | Ce qu'il vérifie | Où |
|---|---|---|
| **ArchUnit** (`ArchitectureTest`) | Quatre règles : le cœur du jeu ne touche ni Swing ni AWT ; une vue ne lit que le `GameSnapshot` ; seuls les contrôleurs écrivent un `PlayerInput` ; **aucune boucle entre paquets de premier niveau**. | [`doc/qualite/archunit.md`](doc/qualite/archunit.md) |
| **Assemblage sans Spring** (`CoreIndependenceTest`, `GameAssemblyParityTest`) | Le cœur ignore `assembly`, qui ne touche ni Spring, ni écran, ni son ; la partie assemblée à la main et celle de Spring ont les mêmes réglages et donnent les mêmes photos. | `modules/ladybug-swing/src/test`, `modules/ladybug-spring/src/test` |
| **Protocole réseau** (`ProtocolArchitectureTest`, `ProtocolContractTest`) | `ladybug-protocol` ne touche ni AWT, ni Swing, ni le son, ni Spring ; la forme JSON des messages est comparée à une référence : si elle change, la version du protocole augmente. | `modules/ladybug-protocol/src/test` |
| **Présentation** (`PresentationArchitectureTest`) | `ladybug-presentation` ne touche ni Spring, ni AWT, ni Swing, ni le son, ni libGDX, ni Android : elle sert à toutes les interfaces. | `modules/ladybug-presentation/src/test` |
| **libGDX** (`LibgdxArchitectureTest`) | `ladybug-libgdx` ne touche ni Spring, ni AWT, ni Swing, ni le son de Java, ni un lanceur de plate-forme (LWJGL3, Android) : il sert au PC et à Android. La scène (`libgdx.scene`) se calcule sans libGDX, et aucune boucle entre ses paquets. | `modules/ladybug-libgdx/src/test` |
| **Client réseau** (`ClientArchitectureTest`) | `ladybug-client` ne touche ni écran, ni son, ni Spring, ni le serveur. | `modules/ladybug-client/src/test` |
| **Serveur** (`ServerArchitectureTest`) | `ladybug-server` ne touche ni écran ni son, seuls ses contrôleurs (`server.controller`) écrivent un ordre, et personne ne peut l'arrêter avec `programForceExit`. | `modules/ladybug-server/src/test` |
| **Front web** (Vitest, TypeScript strict) | `ladybug-web` : types vérifiés à la construction, au moins 80 % de couverture fichier par fichier ; les messages TypeScript sont comparés à la même référence JSON que ceux de Java. | `modules/ladybug-web/src` |
| **Golden master** | Le journal d'une partie de référence, au battement près : tout changement de comportement se voit. | [`doc/patterns/golden-master.md`](doc/patterns/golden-master.md) |
| **Robot** | Un joueur automatique qui joue des parties complètes ; il tourne chaque nuit sur GitHub (`marathon.yml`, 20 parties). | [`doc/qualite/robot.md`](doc/qualite/robot.md) |
| **Tests** | Près de 1 500 tests unitaires (`modules/<module>/src/test` depuis les modules Maven de 8.5d : le cœur se teste sans Spring), un dossier par paquet. | [Test unitaire](doc/patterns/test-unitaire.md) |
| **Mutation, JaCoCo, SonarQube Cloud** | La qualité des tests, la couverture, les défauts du code. | [`doc/qualite/`](doc/qualite/README.md) |

La règle « aucune boucle » mérite un mot : elle a été **gelée** pendant plusieurs étapes (53 boucles connues), puis la dette a été remboursée à l'étape 8 et la règle est devenue simple. Toute nouvelle boucle fait échouer le build. Si cela arrive, la bonne réaction est de **déplacer le code** vers le bon paquet, pas d'assouplir la règle.

## 5. Les techniques utilisées

Chacune a sa fiche, à trois niveaux de lecture (junior, confirmé, vétéran), avec le vrai code de Ladybug.

| Où dans le code | Technique | Fiche |
|---|---|---|
| `tools.Position` | Objet-valeur immuable | [Value Object](doc/patterns/value-object.md) |
| `snapshot` | Photo figée de la partie | [Snapshot](doc/patterns/snapshot.md) |
| `body.ghost` | Plusieurs façons de choisir où aller | [Strategy](doc/patterns/strategy.md) |
| `RageSpeed` | Un pouvoir qui emballe la vitesse standard | [Decorator](doc/patterns/decorator.md) |
| `body.ghost.Ghost` | Un seul fantôme assemblé, plutôt qu'une classe par fantôme | [Composition](doc/patterns/composition-plutot-qu-heritage.md) |
| `visibility.VisibilityRule`, `tools.Perception` | Une règle isolée, testable sans fenêtre | [Specification](doc/patterns/specification.md) |
| Replis d'images, de stratégies | Une valeur de secours plutôt qu'un plantage | [Null Object](doc/patterns/null-object.md) |
| `GeneratorSettings` | Régler par leur nom 8 paramètres | [Builder](doc/patterns/builder.md) |
| `engine.loop` | Une seule horloge | [Game Loop](doc/patterns/game-loop.md), [Command](doc/patterns/command.md) |
| `server.ClientConnection` | Envoyer sans faire attendre le jeu | [Producteur / consommateur](doc/patterns/producteur-consommateur.md) |
| `maze.Maze` | Couper une classe qui fait deux métiers | [Extract Class](doc/patterns/extract-class.md) |

## 6. Pour aller plus loin

- **Le réseau** (étape 9) : héberger ou rejoindre une partie. La photo de la partie et les ordres des joueurs sont déjà les deux seules choses qui devront voyager.
- **Des modules Maven** (étapes 8.5 et I17) : `ladybug-core` (Java pur, sans Spring ni Swing), `ladybug-protocol` (les messages JSON entre le serveur web et le navigateur), `ladybug-client` (le client réseau Java du futur jeu de bureau en ligne : accès, WebSocket, lecture des messages ; ni écran ni Spring), `ladybug-spring` (assemblage partagé avec le serveur), `ladybug-server` (une partie sans écran, que les navigateurs suivent et pilotent par WebSocket), `ladybug-web` (la page du navigateur, en TypeScript et PixiJS, servie par le serveur ; elle reprend les images du desktop), `ladybug-presentation` (la logique d'affichage commune, sans dessin : contour et traits des murs, rayons et caméra à la première personne ; paquet `presentation`), `ladybug-desktop` (socle des interfaces PC : lancement, menu, manette, sons), `ladybug-swing` (interface actuelle) ; `ladybug-libgdx` (l'interface libGDX, commune au PC et à Android : la scène, calculée sans libGDX dans `libgdx.scene`, puis son dessin ; elle reprend les images de Ladybug de la page web), `ladybug-libgdx-desktop` (la fenêtre Windows et Mac de cette interface, sans Spring : `DesktopLauncher`, un jar autonome). Hors de Maven, le dossier `android/` est le projet Gradle de l'application Android : il ne contient que le lanceur (`AndroidLauncher`) et lit les jars du jeu dans le dépôt Maven local. Ils préparent Android et le serveur.
- **Un labyrinthe qui change en pleine partie** (idée I29) : murs mobiles, régénération.

Le détail du chantier de modernisation, étape par étape, est dans le journal du projet (`.claude/skills/ladybug-modernisation/`).
