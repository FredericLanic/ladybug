# Graph Report - ladybug  (2026-12-08)

## Corpus Check
- 461 files · ~278,645 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 71 file(s) not represented in the graph (top: .xcf 35, .log 12, .properties 5)

## Summary
- 4314 nodes · 14109 edges · 198 communities (116 shown, 82 thin omitted)
- Extraction: 83% EXTRACTED · 17% INFERRED · 0% AMBIGUOUS · INFERRED: 2387 edges (avg confidence: 0.87)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `352dd0e1`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- Lobby
- Position
- Ghost
- LevelFile
- org.junit.jupiter.params.ParameterizedTest
- GameModel
- org.junit.jupiter.api.Test
- Ladybug
- SuperPowerTimer
- GameModelGameIsPlaying
- assertthat
- LevelStructure
- org.springframework.stereotype.Component
- org.junit.jupiter.api.DisplayName
- Maze
- CentralViewMazeTest.java
- SpeedFunction
- LevelFixtures.java
- LobbySnapshot
- GameStatus
- InputSource
- VisibilityRuleTest
- .getScreenBlock
- jakarta.annotation.PostConstruct
- StatusGameView
- GameSnapshot
- ScreenBlock
- LadybugRobot
- GameModelForController
- Communities (75 total, 43 thin omitted)
- XboxRequest
- CentralView.java
- Sounds
- GhostSpeedTest
- GameRandom
- with
- XboxOneControllerTest
- org.slf4j.Logger
- java.awt.Image
- java.awt.Graphics2D
- CentralView
- GhostsGroup
- MazeSnapshot
- KeyboardControllerTest
- Utils
- GameMessaging
- ArchitectureTest.java
- 2026-11-17 / 18 : session de cadrage
- Fruits
- LevelRendering
- .programBeat
- GhostSnapshot
- .defaults
- Les choix de Frédéric
- TimerView
- LocalPreferences
- .load
- lombok.Getter
- org.junit.jupiter.params.provider.CsvSource
- .setSoundRequests
- .buttonsAreCopied
- WallStroke
- .convertBlockPointToGraphicPoint
- DoorPainterTest
- .getHumanGhosts
- GhostsGroupDelegationTest
- LevelImages492
- LevelImages584
- LevelImagesRedLines
- XBoxOneControllerManager
- LadybugCommun
- ARCHITECTURE.md
- qualite/README.md
- .of
- DoorControllerTest
- LinesRenderingTest
- LevelRepository
- GuiComponent
- build.yml
- WallSpot
- PointSprites
- javax.swing.JPanel
- MazeOutline
- .drawDebugOutlines
- Border
- with
- java.awt.image.BufferedImage
- HiddenZone
- .start
- HiddenZoneDisguiseTest
- LampVeilTest
- SpringContextTest
- metrics.py
- .springXmlLocation
- Quelques mots sur le projet en tant que tel
- OutlineBlock
- FruitSwayTest
- Application
- 19/11/2026 : 3.5.2 (golden master), analyse et décisions
- LadybugImages
- 2026-12-03.md
- README.md
- Passage du robot du 18/11/2026 22:51
- Passage du robot du 19/11/2026 16:27
- Passage du robot du 19/11/2026 16:53
- Passage du robot du 19/11/2026 15:26
- Passage du robot du 19/11/2026 00:25
- Passage du robot du 19/11/2026 18:23
- Passage du robot du 20/11/2026 12:47
- Passage du robot du 20/11/2026 16:31
- Passage du robot du 20/11/2026 22:26
- Passage du robot du 21/11/2026 08:06
- Passage du robot du 29/11/2026 15:48
- Passage du robot du 18/11/2026 18:46
- steps
- .withBorders
- 2026-12-02.md
- LevelStateTest.java
- DoorsTest
- Aide-mémoire des commandes de Ladybug
- BallLightingTest
- ScreenBlockViewTest
- .assertMatches
- PourScroller
- Checklist : essai de Ladybug sous Windows
- build
- last
- GameDriver
- GhostsGroupTest
- FruitsImages
- .wallsImage
- ImageUtils
- .bearersAt
- LevelFileTest
- Snapshots
- Snapshot
- Journal : sommaire
- Outils et options de Ladybug
- env
- party
- BallLighting
- .spotAt
- How to Fetch Documentation
- Démarrer Ladybug sur un nouveau poste (PC Windows)
- with
- marathon.yml
- plan
- with
- FruitLighting
- MazeBorderCalculatorTest
- FruitLightingTest
- Ladybug : règles pour Claude
- Historique et outillage
- 2026-12-05.md
- Format d'un fichier de niveau
- steps
- GeneratedLevelsInGameTest.java
- Arrivée sur un poste
- Étape 0 : outillage et état de référence (Graphify, Context7, photo « avant »)
- XboxRequest.java
- GameImages
- StartupReport
- .maze
- .fileLevel
- L'architecture de Ladybug
- Clôture Ladybug
- .launchTheGame
- Fiche de design pattern : modèle validé
- HiddenDemoLevelTest
- first
- on
- .snapshot
- pareil
- marathon-parallele.sh
- LevelFormatException
- 00-vue-d-ensemble.md
- 02-regles-de-travail.md
- 16-questions-ouvertes.md
- 18-verification.md
- sauvegarde.sh
- .mcp.json
- com.kycox:ladybug

## God Nodes (most connected - your core abstractions)
1. `Position` - 496 edges
2. `Maze` - 141 edges
3. `Ghost` - 121 edges
4. `Ladybug` - 94 edges
5. `GhostsGroup` - 81 edges
6. `GameModel` - 81 edges
7. `GameMainConstants` - 80 edges
8. `MazeSnapshot` - 79 edges
9. `LevelRendering` - 68 edges
10. `GameSnapshot` - 68 edges

## Surprising Connections (you probably didn't know these)
- `Idées techniques` --references--> `Application`  [INFERRED]
  README.md → src/main/java/com/kycox/game/Application.java
- `Strategy : changer de comportement sans changer de classe` --references--> `Ghost`  [INFERRED]
  .claude/skills/ladybug-modernisation/references/pattern-sheet.md → src/main/java/com/kycox/game/body/ghost/Ghost.java
- `6. Rendus des niveaux` --references--> `LevelRendering`  [INFERRED]
  doc/checklist-jeu.md → src/main/java/com/kycox/game/constant/level/LevelRendering.java
- `Dans le code` --references--> `LevelFile`  [INFERRED]
  doc/format-niveau.md → src/main/java/com/kycox/game/constant/level/file/LevelFile.java
- `02/12/2026 — Étape 7F : conception du générateur (réflexion faite par Sonnet, pas par Opus), rien codé` --references--> `GeneratorSettings`  [INFERRED]
  .claude/skills/ladybug-modernisation/references/journal/2026-12-02.md → src/main/java/com/kycox/game/constant/level/generator/GeneratorSettings.java

## Import Cycles
- None detected.

## Communities (198 total, 82 thin omitted)

### Community 0 - "Lobby"
Cohesion: 0.07
Nodes (23): I20 : choisir son fantôme, plusieurs fantômes humains en local (décidée le 22/11/2026), Lobby, Column, BACK, CHARACTER, CONTROLS, PLAY, Outcome (+15 more)

### Community 1 - "Position"
Cohesion: 0.04
Nodes (16): Doors, DoorController, DoorTrigger, FileLevel, MazeBorderCalculator, MazeChangeScheduler, ProximityTrigger, ReachabilityChecker (+8 more)

### Community 2 - "Ghost"
Cohesion: 0.06
Nodes (21): 5. Les techniques utilisées, 20/11/2026 (suite) — étape 4 : analyse, puis 4.1 (boucle hors du modèle), 22/11/2026 — démo du bot, bug du téléporteur, 22-23/11/2026 — I20 : le salon (20.1 à 20.3), 28/11/2026 — Étape 6, PR A (#44 fusionnée), Étape 6 : fantômes 100 % configurables (assemblage de capacités), Null Object : une valeur de repli plutôt qu'un plantage, Fiches de patterns de Ladybug (+13 more)

### Community 3 - "LevelFile"
Cohesion: 0.07
Nodes (9): Étape 7A fusionnée (PR #58, 29/11), LevelFile, Header, LevelValidator, SlidingWall, TeleportPair, LevelGenerator, Crossing (+1 more)

### Community 4 - "org.junit.jupiter.params.ParameterizedTest"
Cohesion: 0.08
Nodes (8): 7 bis.2 et 7 bis.3 (07/12/2026), Étape 7 bis : labyrinthe dynamique (idée de Hammed, 18/11/2026), Builder : construire un objet en nommant chaque réglage, GeneratorSettings, Builder, LevelGeneratorTool, GeneratorSettingsTest, LevelGeneratorTest

### Community 5 - "GameModel"
Cohesion: 0.04
Nodes (5): CurrentProgramStatus, GameModel, LevelState, GroupMessages, Score

### Community 6 - "org.junit.jupiter.api.Test"
Cohesion: 0.06
Nodes (8): GhostUnreachableLadybugTest, LevelDoorsTest, LevelParserTest, LevelWriterTest, SwingGameLoopTest, ScreenTest, BeatPacerTest, SimpleTimerTest

### Community 7 - "Ladybug"
Cohesion: 0.09
Nodes (10): Ladybug, GhostStatus, AUTOGENERATED, DYING, FLASH, NORMAL, REGENERATED, SCARED (+2 more)

### Community 8 - "SuperPowerTimer"
Cohesion: 0.05
Nodes (20): 19/11/2026 : 3.5.1a commité, 3.5.1b (planificateur en battements), 19/11/2026 : 3.5.1c (super-pouvoir en battements), 19/11/2026 : 3.5.1d (messages en battements), 19/11/2026 : 3.5.1e, fin de 3.5.1, 19/11/2026 : 3.5.4 (CI sur trois systèmes), 19/11/2026 : analyse de 3.5.1 (lecture seule), 19/11/2026 : dashboards locaux, 19/11/2026 (nuit) : IntelliJ IDEA Ultimate activé (+12 more)

### Community 9 - "GameModelGameIsPlaying"
Cohesion: 0.07
Nodes (6): 19/11/2026 (nuit, suite) : analyse détaillée de 3.1, 3.2 et 3.4 (lecture seule), 19/11/2026 : sondes de log (3.4), robot et doc « Stratégie de tests autonomes », Test unitaire : vérifier une pièce du jeu sans lancer le jeu, LadybugActions, GameModelGameIsPlaying, ScoreTest

### Community 11 - "LevelStructure"
Cohesion: 0.08
Nodes (8): 19/11/2026 : réponses de Frédéric et commit 3.1, LevelStructure, GhostMovementTest, TeleportTest, LevelConsistencyTest, MazeBordersGoldenTest, DijkstraTest, LevelsHolder

### Community 12 - "org.springframework.stereotype.Component"
Cohesion: 0.10
Nodes (24): God Nodes (most connected - your core abstractions), LadybugStatus, DEAD, DYING, NORMAL, AbstratGameModel, GameModelAskKeepPreviousGameLevel, GameModelGameAskForceEndGame (+16 more)

### Community 13 - "org.junit.jupiter.api.DisplayName"
Cohesion: 0.08
Nodes (5): LevelValidatorTest, ProximityTriggerTest, LocalPreferencesTest, MazeSnapshotDisguisedTest, PerceptionTest

### Community 14 - "Maze"
Cohesion: 0.07
Nodes (7): Maze, Dijkstra, UnitDijkstra, GameSnapshotDoorsTest, HiddenGumsBonusTest, AimingBot, Paths

### Community 15 - "CentralViewMazeTest.java"
Cohesion: 0.08
Nodes (7): KeyboardController, LadybugMessagesBundle, GhostView, LadybugDyingView, LadybugView, LampVeil, ViewsBeforeFirstBeatTest

### Community 16 - "SpeedFunction"
Cohesion: 0.07
Nodes (21): 28/11/2026 — I20 : bilan avant PR, démo du bot, 28/11/2026 — Étape 6 : discussion sur les vitesses, idée I24, 28/11/2026 — Étape 6 : découpage en PR et perception (6.3, 6.4), 28/11/2026 — Étape 6, PR B (#46 fusionnée), 29/11/2026 — Étape 6, PR C (#48 fusionnée), Constats vérifiés (sur `develop`, revus le 18/11/2026 à l'étape 0.C.5), Contexte, Fil rouge : rendre le code accessible et compréhensible (+13 more)

### Community 17 - "LevelFixtures.java"
Cohesion: 0.10
Nodes (7): GameSnapshotFactory, LinesRendering, Rendering, TilesRendering492, TilesRendering584, TilesRenderingRedLines, LevelFixtures

### Community 18 - "LobbySnapshot"
Cohesion: 0.09
Nodes (7): LobbyDrawing, Letters, PadIcons, LobbySnapshot, RowSnapshot, LobbyDrawingTest, PadIconsTest

### Community 19 - "GameStatus"
Cohesion: 0.07
Nodes (19): GameStatus, ASK_FORCE_END_GAME, GAME_END, GAME_ENDING, GAME_START, GAME_STARTING, IN_GAME, LEVEL_END (+11 more)

### Community 20 - "InputSource"
Cohesion: 0.09
Nodes (13): PlayerInputs, Waiting, InputSource, KEYBOARD_ARROWS, KEYBOARD_IJKL, KEYBOARD_ZQSD, XBOX_PAD_1, XBOX_PAD_2 (+5 more)

### Community 21 - "VisibilityRuleTest"
Cohesion: 0.08
Nodes (9): 04/12/2026 — Présentation aperOX de février 2027 (PR #104), 04/12/2026 — Voile de la lampe dès « Niveau I » (PR #107), Idée I28 « plusieurs Ladybug » et fonctions désactivables par cible, Marathon : ping-pong des téléporteurs corrigé (branche correctif-marathon-teleporteurs), VisibilityRule, Perception, VisibilityRuleTest, FleeLimiter (+1 more)

### Community 22 - ".getScreenBlock"
Cohesion: 0.08
Nodes (12): 03/12/2026 — 7 bis.0 : socle du labyrinthe dynamique (PR #91 fusionnée), MazeChange, MazeChangeEvent, MazeChangeListener, OccupancyRule, Decision, APPLY, CANCEL (+4 more)

### Community 23 - "jakarta.annotation.PostConstruct"
Cohesion: 0.08
Nodes (4): MainGraphicStructure, PageEndView, MainFrame, Screen

### Community 24 - "StatusGameView"
Cohesion: 0.07
Nodes (13): 21/11/2026 — étape 5 bis en autonomie (ArchUnit, JaCoCo, SonarQube Cloud), 26/11/2026 — I20 : 20.3 ter, boutons du salon, 26/11/2026 — I20 : 20.4.1-2, table « appareil → personnage », SonarQube Cloud : une relecture automatique de chaque PR, StatusGameView, PlayerLives, SimpleTimer, WaiterTimer (+5 more)

### Community 25 - "GameSnapshot"
Cohesion: 0.08
Nodes (15): Étape 4 : découpler le modèle de l'affichage, Étape 9 : mode réseau (plus tard, progressivement), Ladybug — modernisation (version courte), Le projet, Où trouver le reste, Pièges connus, Pédagogie (à chaque refactoring), État (à tenir à jour en une ligne) (+7 more)

### Community 26 - "ScreenBlock"
Cohesion: 0.08
Nodes (3): ArchUnit : l'architecture vérifiée comme un test, UserBody, ScreenBlock

### Community 28 - "GameModelForController"
Cohesion: 0.10
Nodes (3): GameCommon, XboxOneController, GameModelForController

### Community 29 - "Communities (75 total, 43 thin omitted)"
Cohesion: 0.05
Nodes (42): Communities (75 total, 43 thin omitted), Community 0 - "Ladybug Status & Timed Actions", Community 10 - "Maven Release Workflow", Community 11 - "Ghost Accessory Images", Community 12 - "Image Resources & Views", Community 15 - "Xbox Controller Conditions", Community 16 - "Fruits & Lombok Entities", Community 17 - "Ghost Types & Status" (+34 more)

### Community 31 - "CentralView.java"
Cohesion: 0.07
Nodes (21): Étape 10 : optionnel, GhostColor, CYAN, ORANGE, PINK, RED, GhostsColorImages, GHOST_CAMOUFLAGE_COLOR (+13 more)

### Community 32 - "Sounds"
Cohesion: 0.06
Nodes (22): Sounds, COMMON_TELEPORT, GAME_BEGIN_LEVEL, GAME_SIREN_0, GAME_SIREN_1, GAME_SIREN_2, GAME_SIREN_3, GHOST_EATEN (+14 more)

### Community 34 - "GameRandom"
Cohesion: 0.07
Nodes (13): 1. Démarrage, 2. Partie en solo, 3. Les fantômes, 4. Mode 2 joueurs, 5. Touches de fonction, 6. Rendus des niveaux, Checklist de jeu : état de référence, Conditions du passage « avant » (18/11/2026) (+5 more)

### Community 35 - "with"
Cohesion: 0.05
Nodes (38): description, required, default, description, type, env, DEV_VERSION, DRY_RUN (+30 more)

### Community 38 - "java.awt.Image"
Cohesion: 0.10
Nodes (9): GhostHatImages, GHOST_HAT, GhostHeadbandImages, HEADBAND_DOWN, HEADBAND_LEFT, HEADBAND_RIGHT, HEADBAND_UP, BodyImg (+1 more)

### Community 39 - "java.awt.Graphics2D"
Cohesion: 0.13
Nodes (4): DoorPainter, MazeTheme, TubeLayer, DoorSnapshot

### Community 41 - "GhostsGroup"
Cohesion: 0.07
Nodes (4): 01/12/2026 — Tour guidé, mesure des tests et PR #65, Étape 5 : un contrôleur par personnage (`PlayerInput`), Fichiers critiques, GhostsGroup

### Community 42 - "MazeSnapshot"
Cohesion: 0.16
Nodes (7): 02/12/2026 — Étape 7E-2 : image pré-rendue des murs (PR #73), MazeWallsImage, Slot, DisplayRendering, MazeSnapshot, DoorTintOnScreenTest, MazeWallsImageTest

### Community 44 - "Utils"
Cohesion: 0.15
Nodes (3): ManageLevel, DoorPowerPolicy, Utils

### Community 45 - "GameMessaging"
Cohesion: 0.12
Nodes (3): 27/11/2026 — I20 : 20.5.3a-b, règle C57 (manette perdue en partie), GameMessaging, GameProperties

### Community 46 - "ArchitectureTest.java"
Cohesion: 0.07
Nodes (16): 4. Ce qui protège l'architecture, Décisions prises, 20/11/2026 (suite) — 4.6 (`GameSnapshot`), en trois commits, 20/11/2026 (suite) — D25 (effet de la vie gagnée), 20/11/2026 (suite) — fin de l'étape 4 : robot, Graphify, PR 2, 20/11/2026 (suite) — mode debug : destination des fantômes, 20/11/2026 (suite) — publication de la 0.8.0, 20/11/2026 (suite) — résumé des choix techniques, GitHub, workflow de release revu en avance (+8 more)

### Community 47 - "2026-11-17 / 18 : session de cadrage"
Cohesion: 0.06
Nodes (30): 18/11/2026 (après-midi) : partie de Frédéric et idée de Hammed, 18/11/2026 (nuit) : partie « après étape 1 » et sondes de log, 18/11/2026 (nuit) : écran du jeu et labyrinthe coupé, 18/11/2026 (soir, dans le train) : partie T10 et /doctor, 18/11/2026 (soir) : premier essai du robot (T9), échoué, 18/11/2026 (soir, reprise après « continue ») : T9 et T12 terminés, 18/11/2026 (soir) : robot relancé (T9), résultat partiel ; pause, Frédéric rentre chez lui, 18/11/2026 (soir) : test T3, Graphify sans IA (+22 more)

### Community 48 - "Fruits"
Cohesion: 0.09
Nodes (4): Fruit, Fruits, FruitsVolumeTest, GamePropertiesVolumeTest

### Community 49 - "LevelRendering"
Cohesion: 0.17
Nodes (7): LevelRendering, LINES_RENDERING, TILES_RENDERING_492, TILES_RENDERING_584, TILES_RENDERING_REDLINES, ScreenBlockView, CellSnapshot

### Community 51 - "GhostSnapshot"
Cohesion: 0.12
Nodes (7): 08/12/2026 — Clôture des étapes 7 et 7 bis, 08/12/2026 — PC : marathon de nuit, aide-mémoire des commandes, archives, /doctor, 08/12/2026 — Étape 8 : 8A, 8.1 close, D29-1, GhostDefaultView, GhostScaredView, GhostSnapshot, GhostTargetDrawingTest

### Community 53 - "Les choix de Frédéric"
Cohesion: 0.07
Nodes (23): Avancement et étapes ajoutées, Les étapes, Prochaines pistes, Étapes et sujets ajoutés en route, Architecture et outillage, Conversations (05/12), Jeu, Les choix de Frédéric (+15 more)

### Community 54 - "TimerView"
Cohesion: 0.10
Nodes (8): GhostEyesImages, GHOST_DOWN_EYES, GHOST_LEFT_EYES, GHOST_RIGHT_EYES, GHOST_UP_EYES, GhostDyingView, GhostFlashView, TimerView

### Community 55 - "LocalPreferences"
Cohesion: 0.13
Nodes (3): GameSounds, PageLeftView, LocalPreferences

### Community 56 - ".load"
Cohesion: 0.14
Nodes (6): 02/12/2026 — Étape 7F-1 : générateur de niveaux en treillis, Étape 7 : niveaux en fichiers, LevelLoader, LevelFilesTest, LevelLoaderTest, LevelGeneratorToolTest

### Community 57 - "lombok.Getter"
Cohesion: 0.10
Nodes (11): BodyActions, GhostActions, GameFunMessages, MSG1, MSG2, MSG3, MSG4, MSG5 (+3 more)

### Community 61 - "WallStroke"
Cohesion: 0.09
Nodes (19): Rule, WallStroke, ARC_LEFT_DOWN, ARC_LEFT_UP, ARC_RIGHT_DOWN, ARC_UP_RIGHT, DOWN_LEFT_HALF, DOWN_RIGHT_HALF (+11 more)

### Community 62 - ".convertBlockPointToGraphicPoint"
Cohesion: 0.19
Nodes (3): GhostTargetTest, HiddenCorridorPlayThroughTest, Frame

### Community 65 - "GhostsGroupDelegationTest"
Cohesion: 0.10
Nodes (9): 29/11/2026 — Conception du pouvoir « glisser un mur » (6.7), 29/11/2026 — Derniers ajustements de la documentation avant l'étape 7, 29/11/2026 — Dette D34 résolue (PR #50 fusionnée), 29/11/2026 — Étape 6, PR D (#52 fusionnée), 29/11/2026 — Étape 6, PR E (#54 fusionnée) : étape 6 terminée, Journal du 29/11/2026, Étape 7 : découpage et moteur de niveau (29/11), Étape 7B fusionnée (PR #61, 29/11) (+1 more)

### Community 66 - "LevelImages492"
Cohesion: 0.09
Nodes (19): LevelImages492, GOLD, MEGA_GOLD, NO_RIGHT_LEFT_NO_UP_DOWN, NO_RIGHT_LEFT_NO_UP_NO_DOWN, NO_RIGHT_LEFT_UP_DOWN, NO_RIGHT_LEFT_UP_NO_DOWN, NO_RIGHT_NO_LEFT_NO_UP_DOWN (+11 more)

### Community 67 - "LevelImages584"
Cohesion: 0.09
Nodes (19): LevelImages584, GOLD, MEGA_GOLD, NO_RIGHT_LEFT_NO_UP_DOWN, NO_RIGHT_LEFT_NO_UP_NO_DOWN, NO_RIGHT_LEFT_UP_DOWN, NO_RIGHT_LEFT_UP_NO_DOWN, NO_RIGHT_NO_LEFT_NO_UP_DOWN (+11 more)

### Community 68 - "LevelImagesRedLines"
Cohesion: 0.09
Nodes (19): LevelImagesRedLines, GOLD, MEGA_GOLD, NO_RIGHT_LEFT_NO_UP_DOWN, NO_RIGHT_LEFT_NO_UP_NO_DOWN, NO_RIGHT_LEFT_UP_DOWN, NO_RIGHT_LEFT_UP_NO_DOWN, NO_RIGHT_NO_LEFT_NO_UP_DOWN (+11 more)

### Community 69 - "XBoxOneControllerManager"
Cohesion: 0.15
Nodes (7): 18/11/2026 (soir, à la maison) : lancement de l'étape 1, 19/11/2026 : 3.5.5 (PIT), 19/11/2026 : préparation de 3.5.3 (touches, manette, son), Étape 1 : remettre le socle d'aplomb, PadState, XBoxOneControllerManager, BotGameTest

### Community 70 - "LadybugCommun"
Cohesion: 0.20
Nodes (4): 02/12/2026 — Personnages et murs en volume : fait (branche `etape-sprites-volume`, pas encore en PR), LadybugCommun, LadybugCommunVolumeTest, TestLadybug

### Community 73 - "qualite/README.md"
Cohesion: 0.16
Nodes (10): Test de mutation : tester les tests, CI GitHub Actions : chaque PR vérifiée sur trois systèmes, Dependabot : les failles connues des bibliothèques utilisées, Graphify : la carte du code, avant et après chaque étape, JaCoCo : ce que les tests exécutent vraiment, Le sabotage, règle commune, Les outils de qualité de Ladybug, Qui vérifie quoi (+2 more)

### Community 78 - "GuiComponent"
Cohesion: 0.18
Nodes (3): SwingGameLoop, GuiComponent, MainLadybug

### Community 79 - "build.yml"
Cohesion: 0.11
Nodes (18): outputs, permissions, runs-on, timeout-minutes, concurrency, cancel-in-progress, group, jobs (+10 more)

### Community 83 - "MazeOutline"
Cohesion: 0.20
Nodes (5): 20/11/2026 (suite) — étape 4, deuxième PR : 4.4 (couper `ScreenData`), Extract Class : une classe, un métier, MazeOutline, MazeOutlineTest, TilesRenderingGoldenTest

### Community 84 - ".drawDebugOutlines"
Cohesion: 0.22
Nodes (9): 06-07/12/2026 — PC : article REX « Moderniser Ladybug avec Claude Code » et images, 07/12/2026 — PC : aperOX, captures de Claude Code et plan B de la démo, 07/12/2026 — PC : aperOX, commande de la démo pour Windows, 07/12/2026 — PC : aperOX, page « Lampe, portes et chemins cachés » avec de vraies images, 07/12/2026 — PC : clôture complète de la session aperOX, 07/12/2026 — PC : documents republiés sur le compte perso, clôture complète, Marathon des téléporteurs (07/12/2026, après-midi), HiddenZoneMask (+1 more)

### Community 85 - "Border"
Cohesion: 0.18
Nodes (7): 30/11/2026 : étape 7C (PR #63, fusionnée), Border, DOWN, LEFT, RIGHT, UP, BorderTest

### Community 86 - "with"
Cohesion: 0.12
Nodes (17): jobs, mutation, runs-on, steps, timeout-minutes, if, name, run (+9 more)

### Community 88 - "HiddenZone"
Cohesion: 0.19
Nodes (3): HiddenZone, HiddenZoneTest, SlidingWallAndHiddenZoneTest

### Community 89 - ".start"
Cohesion: 0.20
Nodes (4): GameDriverTest, GameJournalTest, GeneratedMarathonTest, Outcome

### Community 92 - "SpringContextTest"
Cohesion: 0.14
Nodes (7): 19/11/2026 : étape 2 avec Spring Boot, 2.1, 20/11/2026 (suite) — test sous Windows, Étape 2 : nouveau démarrage (lanceur et XML externe), Composition plutôt qu'héritage : des fantômes qu'on assemble au lieu de les écrire, ExternalSpringXmlTest, SpringContextTest, MainLadybugTest

### Community 93 - "metrics.py"
Cohesion: 0.21
Nodes (3): pom_value(), main(), split_sections()

### Community 94 - ".springXmlLocation"
Cohesion: 0.21
Nodes (4): Configuration externalisée : régler le jeu sans le recompiler, ConfigLocations, ConfigLocationsTest, BotDemo

### Community 95 - "Quelques mots sur le projet en tant que tel"
Cohesion: 0.13
Nodes (15): Améliorations / Bugs détectés, Builder et exécuter Ladybug, Idées du jeu à approfondir, Idées techniques, L'apparence : `ladybug.properties`, Le reste : `application.properties` et options de lancement, Les branches sous GitHub, Les fantômes : `application-context.xml` (+7 more)

### Community 99 - "19/11/2026 : 3.5.2 (golden master), analyse et décisions"
Cohesion: 0.31
Nodes (5): 19/11/2026 : 3.5.2 (golden master), analyse et décisions, Golden master : figer le comportement d'aujourd'hui pour oser changer le code demain, DeterminismTest, GameScript, GoldenMasterGameTest

### Community 100 - "LadybugImages"
Cohesion: 0.14
Nodes (11): LadybugImages, LADYBUG_UP_1, LADYBUG_UP_2, LADYBUG_UP_3, LADYBUG_UP_4, LADYBUG_UP_5, LADYBUG_UP_6, LADYBUG_UP_7 (+3 more)

### Community 101 - "2026-12-03.md"
Cohesion: 0.15
Nodes (12): 03/12/2026 — 7F-3 : niveaux inventés, téléporteurs, bug des fantômes (à reprendre), 03/12/2026 — Clôture 7 bis.1 (PR #93), 03/12/2026 — Clôture 7F-3 (PR #89 fusionnée), Clôture 7 bis.5 « chemins cachés » (PR #97 fusionnée, merge `602dec5`), Fin de 7 bis.5 « chemins cachés » (branche etape-7bis-porte-vol-oiseau, PR à venir), Idées de plateformes (Frédéric, après 7 bis.5), Marathon 20 × 50 : ping-pong des téléporteurs (bug antérieur à 7 bis, à traiter à part), Sauvegarde de contexte (changement de session) — 7 bis, chemins cachés (+4 more)

### Community 102 - "README.md"
Cohesion: 0.19
Nodes (8): Archives, Allez, on joue !, C'est quoi le but du jeu ?, Ladybug, "encore" un autre Pacman., Les commandes du clavier, Les fantômes, Les élements importants du jeu, Remerciements

### Community 103 - "Passage du robot du 18/11/2026 22:51"
Cohesion: 0.15
Nodes (12): 1. Démarrage, 2.1 Déplacement de Ladybug, 4.1 Mode 2 joueurs, 5.6 Pause, 5.7 Échap, 5. Touches de fonction, 6. Rendus des niveaux (12 parties), Lancement (+4 more)

### Community 104 - "Passage du robot du 19/11/2026 16:27"
Cohesion: 0.15
Nodes (12): 1. Démarrage, 2.1 Déplacement de Ladybug, 4.1 Mode 2 joueurs, 5.6 Pause, 5.7 Échap, 5. Touches de fonction, 6. Rendus des niveaux (12 parties), Lancement (+4 more)

### Community 105 - "Passage du robot du 19/11/2026 16:53"
Cohesion: 0.15
Nodes (12): 1. Démarrage, 2.1 Déplacement de Ladybug, 4.1 Mode 2 joueurs, 5.6 Pause, 5.7 Échap, 5. Touches de fonction, 6. Rendus des niveaux (12 parties), Lancement (+4 more)

### Community 106 - "Passage du robot du 19/11/2026 15:26"
Cohesion: 0.15
Nodes (12): 1. Démarrage, 2.1 Déplacement de Ladybug, 4.1 Mode 2 joueurs, 5.6 Pause, 5.7 Échap, 5. Touches de fonction, 6. Rendus des niveaux (12 parties), Lancement (+4 more)

### Community 107 - "Passage du robot du 19/11/2026 00:25"
Cohesion: 0.15
Nodes (12): 1. Démarrage, 2.1 Déplacement de Ladybug, 4.1 Mode 2 joueurs, 5.6 Pause, 5.7 Échap, 5. Touches de fonction, 6. Rendus des niveaux (12 parties), Lancement (+4 more)

### Community 108 - "Passage du robot du 19/11/2026 18:23"
Cohesion: 0.15
Nodes (12): 1. Démarrage, 2.1 Déplacement de Ladybug, 4.1 Mode 2 joueurs, 5.6 Pause, 5.7 Échap, 5. Touches de fonction, 6. Rendus des niveaux (12 parties), Lancement (+4 more)

### Community 109 - "Passage du robot du 20/11/2026 12:47"
Cohesion: 0.15
Nodes (12): 1. Démarrage, 2.1 Déplacement de Ladybug, 4.1 Mode 2 joueurs, 5.6 Pause, 5.7 Échap, 5. Touches de fonction, 6. Rendus des niveaux (12 parties), Lancement (+4 more)

### Community 110 - "Passage du robot du 20/11/2026 16:31"
Cohesion: 0.15
Nodes (12): 1. Démarrage, 2.1 Déplacement de Ladybug, 4.1 Mode 2 joueurs, 5.6 Pause, 5.7 Échap, 5. Touches de fonction, 6. Rendus des niveaux (12 parties), Lancement (+4 more)

### Community 111 - "Passage du robot du 20/11/2026 22:26"
Cohesion: 0.15
Nodes (12): 1. Démarrage, 2.1 Déplacement de Ladybug, 4.1 Mode 2 joueurs, 5.6 Pause, 5.7 Échap, 5. Touches de fonction, 6. Rendus des niveaux (12 parties), Lancement (+4 more)

### Community 112 - "Passage du robot du 21/11/2026 08:06"
Cohesion: 0.15
Nodes (12): 1. Démarrage, 2.1 Déplacement de Ladybug, 4.1 Mode 2 joueurs, 5.6 Pause, 5.7 Échap, 5. Touches de fonction, 6. Rendus des niveaux (12 parties), Lancement (+4 more)

### Community 113 - "Passage du robot du 29/11/2026 15:48"
Cohesion: 0.15
Nodes (12): 1. Démarrage, 2.1 Déplacement de Ladybug, 4.1 Mode 2 joueurs, 5.6 Pause, 5.7 Échap, 5. Touches de fonction, 6. Rendus des niveaux (12 parties), Lancement (+4 more)

### Community 114 - "Passage du robot du 18/11/2026 18:46"
Cohesion: 0.15
Nodes (12): 1. Démarrage, 2.1 Déplacement de Ladybug, 4.1 Mode 2 joueurs, 5.6 Pause, 5.7 Échap, 5. Touches de fonction, 6. Rendus des niveaux (12 parties), Lancement (+4 more)

### Community 115 - "steps"
Cohesion: 0.18
Nodes (13): steps, steps, EVENT, GH_TOKEN, PR, REPO, SHA, env (+5 more)

### Community 117 - "2026-12-02.md"
Cohesion: 0.17
Nodes (11): 02/12/2026 — CI : build rapide pour les PR de documentation (PR #78 et #79), 02/12/2026 — Clôture : PR #81 et #82 fusionnées, 02/12/2026 — Clôture : PR #87 (7F-1) fusionnée, 02/12/2026 — Idée : Ladybug et fantômes plus « 3D » (essais hors dépôt, rien codé), 02/12/2026 — Rendu des sprites : lumière fixe, fruits, gommes (PR #84), 02/12/2026 — Étape 7D : autotiling de LinesRendering (PR #69), 02/12/2026 — Étape 7E-1 : thème du labyrinthe (PR #71), 02/12/2026 — Étape 7E-3 : lampe en cercle lisse avec dégradé (PR #75) (+3 more)

### Community 120 - "Aide-mémoire des commandes de Ladybug"
Cohesion: 0.18
Nodes (11): 1. Java 21, 2. Build et tests, 3. Lancer le jeu, 4. Fabriquer un niveau, 5. Qualité, 6. Marathon du robot, 7. Git et GitHub au quotidien, 8. Passer d'un poste à l'autre (+3 more)

### Community 125 - "Checklist : essai de Ladybug sous Windows"
Cohesion: 0.20
Nodes (9): 0. Préparation, 1. Démarrage (lire la console), 2. Affichage, 3. Son, 4. Clavier, 5. Manette Xbox filaire (USB), 6. Fichiers et configuration, 7. Sortie (+1 more)

### Community 127 - "build"
Cohesion: 0.20
Nodes (10): env, if, needs, runs-on, strategy, SONAR_TOKEN, build, os (+2 more)

### Community 128 - "last"
Cohesion: 0.20
Nodes (10): last, levels, default, description, required, default, description, required (+2 more)

### Community 131 - "FruitsImages"
Cohesion: 0.20
Nodes (8): FruitsImages, APPLE, BANANA, CHERRY, HEART, ORANGE, PEAR, STRAWBERRY

### Community 138 - "Journal : sommaire"
Cohesion: 0.22
Nodes (8): 2026-11-17-18.md, 2026-11-19.md, 2026-11-20.md, 2026-11-21.md, 2026-11-22.md, 2026-12-05.md, 2026-12-07.md, Journal : sommaire

### Community 139 - "Outils et options de Ladybug"
Cohesion: 0.22
Nodes (9): Avec le générateur (`LevelGeneratorTool`, étape 7F-1), Fabriquer un niveau, Java 21 obligatoire, Lancer le jeu, Options de lancement, Outils et options de Ladybug, Tests, Voir jouer le robot (`BotDemo`) (+1 more)

### Community 140 - "env"
Cohesion: 0.22
Nodes (9): BRANCH, FIRST, GH_TOKEN, LAST, LEVELS, PARTY, REPO, SHA (+1 more)

### Community 141 - "party"
Cohesion: 0.22
Nodes (9): party, party, name, needs, runs-on, strategy, timeout-minutes, fail-fast (+1 more)

### Community 144 - "How to Fetch Documentation"
Cohesion: 0.25
Nodes (7): Guidelines, How to Fetch Documentation, Step 1: Resolve the Library ID, Step 2: Select the Best Match, Step 3: Fetch the Documentation, Step 4: Use the Documentation, When to Use This Skill

### Community 145 - "Démarrer Ladybug sur un nouveau poste (PC Windows)"
Cohesion: 0.25
Nodes (7): 1. Les deux dépôts, côte à côte, 2. Claude Code, 3. La mémoire, 4. Build, 5. Sauvegarder les sessions du PC, Démarrer Ladybug sur un nouveau poste (PC Windows), Rappel

### Community 146 - "with"
Cohesion: 0.25
Nodes (8): with, cache, cache-dependency-path, distribution, fetch-depth, java-version, name, path

### Community 147 - "marathon.yml"
Cohesion: 0.25
Nodes (7): jobs, name, on, schedule, permissions, contents, cron

### Community 148 - "plan"
Cohesion: 0.25
Nodes (8): plan, levels, parties, actions, outputs, permissions, runs-on, timeout-minutes

### Community 149 - "with"
Cohesion: 0.25
Nodes (8): with, cache, cache-dependency-path, distribution, java-version, name, path, retention-days

### Community 153 - "Ladybug : règles pour Claude"
Cohesion: 0.29
Nodes (6): Build, Choix du modèle (règle de Frédéric, 26/11/2026), Conversations (Mac et PC), Ladybug : règles pour Claude, Règles de travail, Économie de tokens (demandé par Frédéric)

### Community 154 - "Historique et outillage"
Cohesion: 0.29
Nodes (6): Base de travail : `develop`, pas `master`, Context7 (documentation à jour des bibliothèques), Graphify (cartographie du code), Historique et outillage, Ordre des étapes, Pédagogie : la raison d'être du chantier

### Community 155 - "2026-12-05.md"
Cohesion: 0.29
Nodes (6): 05/12/2026 (fin de soirée) — Mac : reprise des PR du PC (#119 à #122), 05/12/2026 (fin) — Parité Mac et PC, PR #117 et #118, 05/12/2026 (nuit) — PC : garde-fou des scripts de mémoire (PR #124), 05/12/2026 — PC : audit des instructions, mémoire commune, Python (PR #120 et #121), 05/12/2026 — Sauvegarde et partage des conversations (PR #110 et #111), 05/12/2026 (suite) — Sauvegarde des sessions, PR #112 à #116

### Community 156 - "Format d'un fichier de niveau"
Cohesion: 0.29
Nodes (7): Dans le code, En-tête, Format d'un fichier de niveau, Grille, Portes (étape 7 bis.1), Règles de jeu (contrôlées par `LevelValidator`), Zones cachées et cachettes (chemins cachés)

### Community 157 - "steps"
Cohesion: 0.33
Nodes (7): steps, steps, id, if, name, run, uses

### Community 159 - "Arrivée sur un poste"
Cohesion: 0.33
Nodes (5): 1. Vérifier le dépôt `ladybug`, 2. Mettre à jour `ladybug`, 3. Mettre à jour le dépôt privé et la mémoire, 4. Point rapide à Frédéric, Arrivée sur un poste

### Community 160 - "Étape 0 : outillage et état de référence (Graphify, Context7, photo « avant »)"
Cohesion: 0.33
Nodes (5): 0.0 Création de la branche (juste avant l'outillage), 0.A Graphify : la carte du code, 0.B Context7 : la documentation à jour des bibliothèques, 0.C Photographier l'état « avant », Étape 0 : outillage et état de référence (Graphify, Context7, photo « avant »)

### Community 162 - "GameImages"
Cohesion: 0.33
Nodes (4): GameImages, EMPTY, LADYBUG_PLUGIN_OX_UP, TELEPORTATION

### Community 163 - "StartupReport"
Cohesion: 0.40
Nodes (3): LaunchMode, LOCAL, StartupReport

### Community 166 - "L'architecture de Ladybug"
Cohesion: 0.40
Nodes (5): 1. Les paquets, du plus bas au plus haut, 2. Ce qui se passe pendant une partie, 3. Ce qui se règle sans recompiler, 6. Pour aller plus loin, L'architecture de Ladybug

### Community 167 - "Clôture Ladybug"
Cohesion: 0.40
Nodes (4): Clôture complète (`/ladybug-cloture complete`), Clôture Ladybug, Clôture légère (par défaut, fin de session), Dashboard

### Community 169 - "Fiche de design pattern : modèle validé"
Cohesion: 0.40
Nodes (4): Exemple validé par Frédéric : Strategy, Fiche de design pattern : modèle validé, Strategy : changer de comportement sans changer de classe, Structure

### Community 172 - "first"
Cohesion: 0.50
Nodes (4): default, description, required, first

### Community 173 - "on"
Cohesion: 0.50
Nodes (4): on, schedule, workflow_dispatch, cron

## Knowledge Gaps
- **206 isolated node(s):** `com.kycox:ladybug`, `MOVE_TO`, `MOVE_SCARED`, `MOVE_DEFAULT`, `MOVE_REGENERATING` (+201 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 1033 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **82 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Position` connect `Position` to `GameDriver`, `Ghost`, `LevelFile`, `org.junit.jupiter.params.ParameterizedTest`, `org.junit.jupiter.api.Test`, `Ladybug`, `SuperPowerTimer`, `GameModelGameIsPlaying`, `assertthat`, `LevelStructure`, `org.springframework.stereotype.Component`, `LevelFileTest`, `Maze`, `CentralViewMazeTest.java`, `org.junit.jupiter.api.DisplayName`, `LevelFixtures.java`, `Snapshot`, `GameStatus`, `InputSource`, `VisibilityRuleTest`, `.getScreenBlock`, `MazeBorderCalculatorTest`, `GameSnapshot`, `ScreenBlock`, `GameModelForController`, `GeneratedLevelsInGameTest.java`, `CentralView.java`, `GhostSpeedTest`, `.maze`, `org.slf4j.Logger`, `L'architecture de Ladybug`, `java.awt.Graphics2D`, `MazeSnapshot`, `HiddenDemoLevelTest`, `Utils`, `Snapshots`, `ArchitectureTest.java`, `LevelRendering`, `GhostSnapshot`, `.defaults`, `LocalPreferences`, `lombok.Getter`, `.convertBlockPointToGraphicPoint`, `DoorPainterTest`, `GhostsGroupDelegationTest`, `LadybugCommun`, `.displayScreenBlock`, `.of`, `DoorControllerTest`, `WallSpot`, `MazeOutline`, `.drawDebugOutlines`, `HiddenZone`, `HiddenZoneDisguiseTest`, `LampVeilTest`, `OutlineBlock`, `.withBorders`, `DoorsTest`, `ScreenBlockViewTest`?**
  _High betweenness centrality (0.203) - this node is a cross-community bridge._
- **Are the 13 inferred relationships involving `Position` (e.g. with `1. Les paquets, du plus bas au plus haut` and `5. Les techniques utilisées`) actually correct?**
  _`Position` has 13 INFERRED edges - model-reasoned connections that need verification._
- **What connects `com.kycox:ladybug`, `MOVE_TO`, `MOVE_SCARED` to the rest of the system?**
  _206 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Lobby` be split into smaller, more focused modules?**
  _Cohesion score 0.06617192331478046 - nodes in this community are weakly interconnected._
- **Why does `Ghost` connect `Ghost` to `Lobby`, `Position`, `GhostsGroupTest`, `Ladybug`, `GameModelGameIsPlaying`, `assertthat`, `LevelStructure`, `org.springframework.stereotype.Component`, `SpeedFunction`, `LevelFixtures.java`, `InputSource`, `GameSnapshot`, `ScreenBlock`, `CentralView.java`, `GhostSpeedTest`, `org.slf4j.Logger`, `L'architecture de Ladybug`, `.launchTheGame`, `Fiche de design pattern : modèle validé`, `GhostsGroup`, `Utils`, `ArchitectureTest.java`, `lombok.Getter`, `.convertBlockPointToGraphicPoint`, `.getHumanGhosts`, `GhostsGroupDelegationTest`, `XBoxOneControllerManager`, `SpringContextTest`, `DoorsTest`?**
  _High betweenness centrality (0.035) - this node is a cross-community bridge._
- **Are the 24 inferred relationships involving `Ghost` (e.g. with `3. Ce qui se règle sans recompiler` and `5. Les techniques utilisées`) actually correct?**
  _`Ghost` has 24 INFERRED edges - model-reasoned connections that need verification._
- **Should `Position` be split into smaller, more focused modules?**
  _Cohesion score 0.04342105263157895 - nodes in this community are weakly interconnected._