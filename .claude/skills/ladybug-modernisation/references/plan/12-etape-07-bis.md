## Étape 7 bis : labyrinthe dynamique (idée de Hammed, 18/11/2026)
**Étape 7 bis terminée le 08/12/2026** (décision de Frédéric, avec l'étape 7) : socle 7 bis.0, portes 7 bis.1 et chemins cachés 7 bis.5 faits ; 7 bis.2 mise de côté (idée I29) ; 7 bis.3 close (couverte par 7F-3) ; murs déclenchés par les joueurs repris en 9.6 (réseau).
Idée proposée par Hammed après une démo : le labyrinthe change pendant la partie. Frédéric retient **les quatre variantes** : A. portes, B. murs mobiles, C. murs déclenchés par les joueurs, D. labyrinthe généré.

**Constats dans le code (`develop`)** :
- les fantômes s'adapteraient d'eux-mêmes : `Dijkstra.getShorterWay` reconstruit son graphe depuis `ScreenData` à chaque appel ;
- l'affichage est figé : les bordures sont calculées une seule fois par niveau (`checkViewBlockBorder`), avec la double liste `dataScreenBlocks` / `viewScreenBlocks`. L'étape 7 (`MazeBorderCalculator`, source de vérité unique, image pré-rendue) est donc un **prérequis**.

**7 bis.0 Socle commun** (**fait le 03/12/2026, PR #91** ; temps en millisecondes de jeu, `MazeChangeScheduler` en plus pour appliquer les changements ; branché dans le jeu par les portes en 7 bis.1 (`Doors` crée le `MazeChangeScheduler`, `DoorController` lui envoie les changements) ; la vue redessine toute l'image des murs via `layoutVersion`, redessin partiel à voir si besoin) :
- `MutableMaze` : seul point d'entrée pour changer un mur (`setWall(case, bool)`) ;
- `MazeChangeEvent` (**Observer**) : prévient la vue (redessiner seulement la zone touchée de l'image pré-rendue), les fantômes et, plus tard, le réseau ;
- `MazeChange` (**Command**) : un changement décrit comme un objet daté, par exemple « fermer (12,5) à t+30 s » ;
- `ReachabilityChecker` : refuse tout changement qui rendrait une gomme inaccessible (parcours en largeur, testé unitairement) ;
- `OccupancyRule` (**Strategy**) : que faire si un mur se ferme sur un personnage. Par défaut, attendre que la case soit libre (à confirmer).

Les variantes ne diffèrent que par **qui décide** du changement, sur le même principe que `PlayerInput` (étape 5).

7 bis.1 **A. Portes** (**faite le 03/12/2026, PR #93**) : `door: x,y` dans le fichier du niveau (case écrite `#`, fermée au départ ; raccourci secret ou zone-labyrinthe fermée). Pas de période : la porte s'ouvre quand un personnage qui a le pouvoir est à 1,75 case ou moins à vol d'oiseau (murs ignorés, distance mesurée en pixels), clignote entre 1,75 et 2,5 cases, et se referme quand il s'éloigne. Pouvoir par niveau (`DoorPowerPolicy`) : personne avant le 4, Ladybug de 4 à 8, puis des fantômes tirés au sort. Reste possible : une hystérésis (fermer seulement au-delà d'un rayon plus grand) contre le battement à la limite du rayon. Les zones cachées derrière une porte (invisibles de l'extérieur) et le clignotement sont faits dans le chantier « chemins cachés » ci-dessous.
7 bis.2 **B. Murs mobiles** (**mise de côté le 07/12/2026** par Frédéric, rien codé, reprise dans l'idée I29 de `plan/15-etape-10.md`) : une `MazeMutationStrategy` (planifiée ou aléatoire), réglable en XML. Conception proposée : un mur qui bascule entre deux cases voisines (`move: x,y <-> x,y`, la clé `slide:` étant déjà prise), clignotement 1,5 s avant, à partir du niveau 6, composant `MovingWalls` sur le modèle de `Doors`.
7 bis.3 **D. Labyrinthe généré** (**close le 07/12/2026**) : déjà couverte par 7F-3 (`LevelGenerator`, validé par `LevelValidator`, niveaux inventés chargés par `ManageLevel` après le dernier fichier). Le validateur garde son propre parcours (il gère les murs glissants entre deux cases, ce que `ReachabilityChecker` ne fait pas). Ajout : le **Builder** de `GeneratorSettings` (fiche `doc/patterns/builder.md`). Le labyrinthe qui change en pleine partie devient l'idée I29 (`plan/15-etape-10.md`).
**C. Murs déclenchés par les joueurs** : traitée par les portes (7 bis.1) et le chantier « chemins cachés » (ex-6.7 + 7F-2, fusionnés le 03/12/2026, voir `plan/10-etape-06.md`) puis en 9.6 (réseau), une fois les capacités et les entrées par personnage en place.

**Ce que le pouvoir demande au socle** :
- `MazeChange` décrit le cycle d'un mur glissant : ouvrir maintenant, rester ouvert un certain temps, refermer ; le passage n'est plus possible à mi-fermeture.
- `OccupancyRule` : un mur ne se referme pas sur un personnage qui le traverse (il attend que la case soit libre).
- `ReachabilityChecker` : ne vérifie que les gommes **normales** (les gommes d'un couloir caché sont un bonus) ; il vérifie aussi qu'un mur glissant s'ouvre des deux côtés.
- `Dijkstra` reçoit les capacités du personnage qui calcule (coût de 2 cases pour un mur glissant).

**Vérification** : une porte s'ouvre et se ferme, les fantômes changent de chemin, aucune gomme ne devient inaccessible ; capture avant/après.
7 bis.5 **Chemins cachés** (branche `etape-7bis-porte-vol-oiseau`, PR en fin d'étape) : zone cachée déguisée en murs pleins vue de l'extérieur, cercle de vision de `hiddenZoneRadius` autour d'un personnage dans la zone, gommes cachées en bonus, portes en pointillés (rendu en traits) ou teintées sur les seules pierres (rendu en tuiles, masque tiré du labyrinthe déguisé), clignotement à l'approche. **Générateur** : `GeneratorSettings.secretDoors` (raccourcis secrets, par paires symétriques) et `hiddenPockets` (cachettes d'une case avec gomme cachée, dans un bloc de mur), 0 par défaut ; options de lancement `-Dladybug.generator.secretDoors=N` et `-Dladybug.generator.hiddenPockets=N`. Marathon avec 2 portes et 2 cachettes : 10 parties sur 10 OK (niveaux 9 à 20). Non couvert : le robot ne cherche pas les gommes cachées. Bug antérieur, à part : ping-pong des téléporteurs aux niveaux 21 et plus (journal du 03/12).
