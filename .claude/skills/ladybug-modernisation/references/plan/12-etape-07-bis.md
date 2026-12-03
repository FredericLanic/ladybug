## Étape 7 bis : labyrinthe dynamique (idée de Hammed, 18/11/2026)
Idée proposée par Hammed après une démo : le labyrinthe change pendant la partie. Frédéric retient **les quatre variantes** : A. portes, B. murs mobiles, C. murs déclenchés par les joueurs, D. labyrinthe généré.

**Constats dans le code (`develop`)** :
- les fantômes s'adapteraient d'eux-mêmes : `Dijkstra.getShorterWay` reconstruit son graphe depuis `ScreenData` à chaque appel ;
- l'affichage est figé : les bordures sont calculées une seule fois par niveau (`checkViewBlockBorder`), avec la double liste `dataScreenBlocks` / `viewScreenBlocks`. L'étape 7 (`MazeBorderCalculator`, source de vérité unique, image pré-rendue) est donc un **prérequis**.

**7 bis.0 Socle commun** (**fait le 03/12/2026, PR #91** ; temps en millisecondes de jeu, `MazeChangeScheduler` en plus pour appliquer les changements ; pas encore branché dans la boucle de jeu, ce sera 7 bis.1 ; la vue redessine toute l'image des murs via `layoutVersion`, redessin partiel à voir si besoin) :
- `MutableMaze` : seul point d'entrée pour changer un mur (`setWall(case, bool)`) ;
- `MazeChangeEvent` (**Observer**) : prévient la vue (redessiner seulement la zone touchée de l'image pré-rendue), les fantômes et, plus tard, le réseau ;
- `MazeChange` (**Command**) : un changement décrit comme un objet daté, par exemple « fermer (12,5) à t+30 s » ;
- `ReachabilityChecker` : refuse tout changement qui rendrait une gomme inaccessible (parcours en largeur, testé unitairement) ;
- `OccupancyRule` (**Strategy**) : que faire si un mur se ferme sur un personnage. Par défaut, attendre que la case soit libre (à confirmer).

Les variantes ne diffèrent que par **qui décide** du changement, sur le même principe que `PlayerInput` (étape 5).

7 bis.1 **A. Portes** (**faite le 03/12/2026, PR #93**) : `door: x,y` dans le fichier du niveau (case écrite `#`, fermée au départ ; raccourci secret ou zone-labyrinthe fermée). Pas de période : la porte s'ouvre quand un personnage qui a le pouvoir est à 2 pas de couloir, et se referme quand il s'éloigne. Pouvoir par niveau (`DoorPowerPolicy`) : personne avant le 4, Ladybug de 4 à 8, puis des fantômes tirés au sort. Reste possible : une hystérésis (fermer seulement au-delà de 3 pas) contre le battement à la limite du rayon, une zone derrière une porte invisible de l'extérieur (idée gardée), aucun niveau du jeu n'a encore de porte.
7 bis.2 **B. Murs mobiles** : une `MazeMutationStrategy` (planifiée ou aléatoire), réglable en XML.
7 bis.3 **D. Labyrinthe généré** : un `MazeGenerator` (**Builder**) produit un niveau, validé par le même `ReachabilityChecker` et chargé comme les fichiers de l'étape 7.
**C. Murs déclenchés par les joueurs** : traitée par les portes (7 bis.1) et le chantier « chemins cachés » (ex-6.7 + 7F-2, fusionnés le 03/12/2026, voir `plan/10-etape-06.md`) puis en 9.6 (réseau), une fois les capacités et les entrées par personnage en place.

**Ce que le pouvoir demande au socle** :
- `MazeChange` décrit le cycle d'un mur glissant : ouvrir maintenant, rester ouvert un certain temps, refermer ; le passage n'est plus possible à mi-fermeture.
- `OccupancyRule` : un mur ne se referme pas sur un personnage qui le traverse (il attend que la case soit libre).
- `ReachabilityChecker` : ne vérifie que les gommes **normales** (les gommes d'un couloir caché sont un bonus) ; il vérifie aussi qu'un mur glissant s'ouvre des deux côtés.
- `Dijkstra` reçoit les capacités du personnage qui calcule (coût de 2 cases pour un mur glissant).

**Vérification** : une porte s'ouvre et se ferme, les fantômes changent de chemin, aucune gomme ne devient inaccessible ; capture avant/après.
