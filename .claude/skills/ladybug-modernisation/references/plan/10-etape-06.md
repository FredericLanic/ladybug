## Étape 6 : fantômes 100 % configurables (assemblage de capacités)
**État des lieux (lecture du code, 28/11/2026)** : le XML règle déjà la couleur, le `behaviour` (AGGRESSIVE, SMART, CALM) et `maximumAttackDist`. Le choix « où aller » est un `switch` de `Ghost.moveByBehaviour` (le cas SMART tient en une ligne : viser la case devant Ladybug). La vitesse, elle, est dans les sous-classes (`setInitSpeed`, `setSpeed`) : Pinky, Inky et Clyde ont **le même code** de `setSpeed` (effrayé : indice de départ − 1 ; sinon indice de départ) et ne diffèrent que par la vitesse de départ (Blinky, Pinky, Inky : mode MINUS ; Clyde : mode NORMAL). Seule Blinky a un vrai comportement propre : la rage, quand elle est à l'ordinateur et pas effrayée (`BlinkySpeedIndex`, selon le pourcentage de gommes restantes et le niveau).
6.1 `GhostMoveStrategy` : `ChaseStrategy` (ex-AGGRESSIVE), `AmbushStrategy` (ex-SMART), `WanderStrategy` (ex-CALM). Le code est repris de `Ghost`.
6.2 `GhostSpeedPolicy` : `StandardSpeed` (modes NORMAL et MINUS, **paramètre du XML**) et `RageSpeed`, qui n'est pas une logique à part : c'est un **décorateur** de `StandardSpeed` qui y ajoute la rage de Blinky (évite de recopier le code commun). **Avant de déplacer la vitesse, écrire ses tests unitaires** : elle n'en a aucun, seul le golden master la verrouille, sur trois parties. À décider : `Ghost.setSettingAfterBeEaten` utilise une troisième variante (`getRealIndexSpeedPlus`) ; la mettre dans la politique de vitesse ou la laisser dans `Ghost`. Les états de `Ghost` (normal, effrayé ou clignotant, qui se régénère, qui meurt) ne sont ni du déplacement ni de la vitesse : **hors de l'étape 6**, `Ghost` garde sa machine à états (sinon le chantier double).
6.3 **`Perception`**, valable pour les fantômes **et** pour Ladybug :
- `lightRadius` : rayon éclairé ;
- `detectRadius` : ex-`maximumAttackDist`, utilisé à la fois par l'IA et pour la vue du joueur humain ;
- `seesOpponentAlways` : voir l'adversaire même dans le noir ;
- même paramètre pour l'IA et pour l'humain, ce qui garantit l'équité.

6.4 **Notion d'observateur dans la vue** :
- une classe `VisibilityRule` testable répond à « pour cet observateur, qu'est-ce qui est visible ? » ;
- `CentralView` ne contient plus aucune règle en dur ;
- en écran partagé, l'observateur regroupe tous les joueurs locaux (comportement actuel conservé).

6.5 `Ghost` devient une classe concrète. `Blinky`, `Pinky`, `Inky` et `Clyde` sont supprimées et remplacées par des `<bean>` XML. L'ancienne propriété `behaviour="AGGRESSIVE"` reste acceptée comme raccourci.
6.6 La vue gère un nombre quelconque de fantômes et les couleurs inconnues (image par défaut en repli).
6.7 **Pouvoir « agir sur les murs »** (variante C du labyrinthe dynamique, réalisée après l'étape 7 bis) : une capacité configurable en XML, par exemple « ce fantôme peut ouvrir un mur », « Ladybug peut poser un mur ». Elle passe par le socle de l'étape 7 bis (`MazeChange`, `ReachabilityChecker`). C'est une réponse possible à la question des pouvoirs.

**Vitesses : décisions du 28/11/2026** (discussion, rien codé)
- État actuel : indices dans `VALID_SPEEDS` (1, 2, 3, 4, 6, 8, 12 ; indices 0 à 6). Base par niveau = droite `SpeedFunction` (fantômes `lowLimit` 2, Ladybug 4). Départ : Blinky, Pinky, Inky = base − 1 (MINUS), Clyde = base. Effrayé : départ − 1. Rage de Blinky (ordinateur, pas effrayé) : parabole 0 → +1 à 80 % → +3 à 100 % de points mangés (`getPercentageEatenPoint`).
- **Règle 1** (assouplie le 28/11/2026) : au début de chaque niveau, **aucun fantôme n'est plus rapide que Ladybug** ; un fantôme peut avoir la **même vitesse** ou moins (Clyde l'égale dès le niveau 19). Protégée par un test (`GhostSpeedTest`, niveaux 1 à 30).
- **Règle 2, rage progressive qui arrive plus tôt avec le niveau** : la parabole actuelle est comprimée pour atteindre son maximum au pourcentage `T`, puis plateau jusqu'à 100 %. `bonus = parabole(min(100, p × 100 / T))`. `T` va de 100 % (niveau 1, comportement actuel) à **Tmin = 65 %** (niveau `maxDifficultyLevel`) : `T = 100 − (niveau − 1) × (100 − Tmin) / (maxDifficultyLevel − 1)`. Le `FIXME` (R de 80 à 20) est abandonné.
- **Règle 3, maximum de Blinky = vitesse de Ladybug** : `bonus max = indice de Ladybug au niveau − indice de départ de Blinky` (+3 niveaux 1 à 11, +2 vers le niveau 21, +1 vers le niveau 30). Aux derniers niveaux il ne reste qu'un cran (crans grossiers) : accepté pour l'instant. `RageSpeed` reçoit la `SpeedFunction` de Ladybug comme référence (indice de base du niveau ; effets temporaires de Ladybug ignorés).
- **Bug latent à corriger** : indices bornés à 6 (au niveau 30, `a×30 + b` vaut 7, hors liste ; la rage peut aussi dépasser). Paramètres XML de `RageSpeed` : `Tmin` (65) et référence Ladybug. Idée de simplification : remplacer NORMAL/MINUS par un décalage entier (−1, 0, +1), qui couvrirait aussi le `Plus` de `setSettingAfterBeEaten`.
- Ordre : tests unitaires de la vitesse **avant** le déplacement du code (6.2).
- Voir aussi **I24** (nombre de niveaux réglable), qui fournit `maxDifficultyLevel` aux courbes.

**Perception (6.3 et 6.4) : décisions du 28/11/2026** (discussion, rien codé)
- État actuel : l'IA d'un fantôme fonce sur Ladybug à moins de `maximumAttackDist` (96 ou 120 px, XML), distance en ligne droite à travers les murs. La vue (`CentralView`, mode lampe seulement) dessine le labyrinthe à **3,5 cases** de Ladybug ou d'un fantôme humain, et un fantôme à **4 cases** de Ladybug (ou s'il est humain, ou à 4 cases d'un fantôme humain). Le mode lampe est un booléen tiré au hasard par niveau (`LitLampMode`), basculable avec F6.
- `Perception`, portée par chaque personnage (fantôme ou Ladybug), lue en XML : `lightRadius` (labyrinthe visible, **3,5 cases**), `detectRadius` (voir ou détecter l'adversaire ; **4 cases** pour Ladybug, ex-`maximumAttackDist` pour les fantômes), `seesOpponentAlways` (**`false` par défaut**, activable par personnage en XML, sans effet tant que personne ne l'active).
- Chaque joueur ne voit que ce qu'il perçoit lui-même ; en écran partagé la vue unique montre l'**union** de ce que perçoivent les joueurs locaux (comportement actuel conservé). Le mode lampe reste un **interrupteur aléatoire par niveau**. Les murs ne bloquent pas la vue (pas de ligne de vue).
- Méthode : **refactoring pur d'abord** (`Perception` et `VisibilityRule` reproduisent exactement les règles actuelles, tests à l'appui), puis changements de valeurs dans un commit séparé.
- **À vérifier en codant** : un fantôme humain voit aujourd'hui à 4 cases alors que l'IA détecte à 96 ou 120 px ; si ces valeurs diffèrent, garder le comportement exigera un paramètre de plus (signaler avant d'avancer).
- Réseau (étape 9) : si l'hôte envoie tout le snapshot et que le client calcule sa visibilité, un client pourrait tricher ; accepté pour un réseau local.
- **Décision du 29/11/2026 (PR D)** : refactoring pur seulement. Les rayons de l'IA (`maximumAttackDist` : Clyde 2 cases, Inky 2,5, Blinky et Pinky aucune détection par la distance) et de la vue (4 cases) **ne sont pas unifiés** ; `Perception` n'est pas lue en XML par personnage. À reprendre si on veut des valeurs différentes.
- Découpage de l'étape 6 retenu en PR : A (6.0 tests de vitesse + 6.1), B (6.2a), C (I24 puis 6.2b), D (6.3 + 6.4), E (6.5 + 6.6) ; refactoring séparé des changements de jeu.
