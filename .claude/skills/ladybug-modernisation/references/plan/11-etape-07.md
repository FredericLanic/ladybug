## Étape 7 : niveaux en fichiers
**Étape 7 terminée le 08/12/2026** (décision de Frédéric) : 7A à 7F-3 faites ; marathon des téléporteurs lancé à la main le 07/12, **20 parties sur 20 OK** ; il continue chaque nuit sur GitHub (`marathon.yml`). Restent ouverts hors étape : D35 (robot dépendant du hasard). I24 partie A faite le 09/12/2026 (PR #190).
7.1 Un fichier texte par niveau dans `resources/levels/`, avec la grille et un en-tête : départ, régénération, méga-gommes, téléportations.
**À prévoir dès 7.1 (pouvoir « glisser un mur », 6.7)** : l'en-tête et la grille du fichier de niveau doivent pouvoir **marquer des murs glissants** (par arête entre deux cases) et des **zones cachées** (les couloirs). Ne pas les écrire en dur dans le code.
7.2 `LevelLoader`, avec la même priorité dossier du jar > classpath.
7.3 Conversion de `Level1NG` à `Level8NG`, puis suppression de ces classes et des anciennes `Level1`, `Level3` et `Level`.

7.4 **Rendu du labyrinthe** (`view/map/ScreenBlockView`, `level/LevelNG`, `level/CheckScreenBlockBorders`).

Principe : **le style actuel est conservé à l'identique** (contours fins, coins arrondis, pointillés de gommes) ; c'est l'implémentation qui change.
- **Bordures typées** : le masque de bits `int` (`LEFT=1`, `UP=2`…) devient un `EnumSet<Border>`.
- **Autotiling** :
  - les vingt-cinq conditions de `displayBorders()` sont remplacées par un calcul de configuration des voisins et une **table** qui associe chaque configuration aux segments et arcs à dessiner ;
  - chaque cas est testable unitairement.
- **Fusion du calcul des bordures** : `screenBlockValue()` et `CheckScreenBlockBorders` deviennent une seule classe dédiée, par exemple `MazeBorderCalculator`. Une seule source de vérité au lieu de la double liste `screenBlocks`/`viewBlocks`.
- **Image pré-rendue** :
  - les murs sont dessinés une seule fois par niveau dans une `BufferedImage` ;
  - à chaque tick, on ne dessine plus que les gommes, les fruits, les téléporteurs et les personnages ;
  - le mode lampe devient un masque circulaire (`clip`) appliqué à cette image : **cercle lisse**, choisi par Frédéric le 02/12/2026 (seul changement visible de 7E, en 7E-3).
- **Murs glissants et zones cachées (6.7)** : `MazeTheme` porte une **couleur légèrement différente** pour le mur glissant ; le rendu distingue ces murs, et le masque (`clip`) du mode lampe sait aussi cacher une zone cachée.
- **Thème** : couleurs (murs, gommes, méga-gommes, régénération, téléportation) et épaisseur du trait sont sorties dans un objet `MazeTheme` configurable en XML. C'est la base des skins (CTEC27). Plusieurs styles de labyrinthe deviennent possibles plus tard.
- **Vérification** : capture du rendu avant/après sur chaque niveau. Les images doivent être identiques.

7F **Moteur de création de niveau** (décidé le 29/11/2026) : générateur + validateur, avec les règles du format de 7.1.
- **`LevelValidator`** (écrit dès 7A, car il découle du format) : grille rectangulaire, cases connexes depuis le départ, départs de Ladybug et des fantômes valides, zone de régénération présente, méga-gommes et téléportations bien placées (téléportations par paires), murs glissants qui ne coupent pas le niveau sans issue, zones cachées = couloirs. Renvoie la liste des erreurs en français. Sert aussi aux niveaux écrits à la main.
- **`LevelGenerator`** (PR 7F) : à partir d'une graine (`seed`), labyrinthe connexe symétrique avec boucles ; place départs, méga-gommes, téléportations, murs glissants et zones cachées ; passe par le validateur et recommence si refusé ; écrit un fichier au format de 7A relu par `LevelLoader`.
- Paramètres (taille, nombre de téléportations, densité de murs glissants) dans un objet, pas en dur.
- Test : 1000 niveaux avec des graines différentes, tous valides.
- Modèle : Opus était à proposer pour l'algorithme de génération ; la conception (treillis) a finalement été réfléchie par Sonnet (02/12), Opus reste possible si un blocage apparaît.
- **Conception du 02/12/2026** (Sonnet, puis refaite et confirmée avec Opus) : treillis symétrique sur les cases (carrefours pairs, piliers impairs, pas de zone 2 × 2), arbre couvrant (Prim) + miroir + boucles ; carrefours bouchés (`blockedCrossings`) pour les gros blocs ; culs-de-sac : nombre tiré au hasard entre 0 et 4 par niveau (même graine → même nombre), option méga-gomme au fond (évolution du format) ; départ, régénération et téléporteurs sur des lignes paires ; un seul `Random(seed)`, validateur en filet. Largeurs **15, 17, 19 ou 21** × 15 (15 × 15 par défaut) ; l'axe est une colonne de couloirs pour 15/19, de carrefours pour 17/21. Découpage : **7F-0** dessin pour toute taille (`WallSpot`, coins en dur pour 15 × 15), **7F-1** générateur + outil qui écrit dans `levels/`, **7F-2** cachettes (**fusionnée le 03/12/2026 avec 6.7 en « chemins cachés »**, voir `plan/10-etape-06.md` ; le jeu ignore encore `hidden`), **7F-3** niveaux inventés en partie après le dernier fichier (graine = numéro du niveau). Détail : journal du 02/12.

**Avancement (29/11/2026)** : 7.1, 7.2 et 7.3 faites (7A, PR #58, et 7B, PR #61 ; `megagums: N` ajouté au format). Format décrit dans `doc/format-niveau.md`. **7C faite le 30/11/2026** (PR #63 : `EnumSet<Border>`, `MazeBorderCalculator`, `CheckScreenBlockBorders` supprimée). **7D faite le 02/12/2026** (PR #69 : `LinesRendering` en table de règles `WallSpot`/`WallStroke`, golden des 4 rendus, 22 tests). **7E-1 faite le 02/12/2026** (PR #71 : `MazeTheme` réglable en XML ; gommes hors thème car ce sont des images). **7E-2 faite le 02/12/2026** (PR #73 : `MazeWallsImage`, pixels identiques prouvés par `MazeWallsImageTest`). **7E-3 faite le 02/12/2026** (PR #75 : `LampVeil`, dégradé réglable par `MazeTheme.lampSoftness`, 0,4 par défaut ; `isBlockVisible` supprimée). **7E terminée.** **7F-0 faite le 02/12/2026** (PR #81, dessin pour toute taille). **7F-1 faite le 02/12/2026** (PR #87 : `GeneratorSettings`, `LevelGenerator` en treillis, `LevelGeneratorTool` ; `LevelLoader.loadAll()` ne charge que `level-N`, donc un `generated-N.txt` doit être renommé). **7F-3 faite le 03/12/2026** (PR #89 : `ManageLevel` invente les niveaux après le dernier fichier, téléporteurs en bout de tunnel horizontal, correctif des fantômes régénérés, marathon du robot sur demande). Reste : 7F-2, fusionnée avec 6.7 en « chemins cachés » (après 7 bis).
