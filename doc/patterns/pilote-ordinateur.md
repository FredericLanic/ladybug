# Pilote de l'ordinateur : une carte des distances et quatre règles, sans hasard

> Source : le parcours en largeur (*breadth-first search*, BFS) d'un graphe, et l'idée de « carte de distances » (*distance map*, ou *Dijkstra map*) employée dans les jeux de type roguelike : on calcule une fois les distances depuis un point, puis on lit la carte autant de fois qu'on veut.

**🟢 L'idée en une image (junior)**

Imaginez que vous versez de l'eau sur une case du labyrinthe. Elle se répand d'une case à la voisine, un pas à la fois, et chaque case note à quel pas l'eau est arrivée : 0 ici, 1 à côté, 2 après, etc. Cette feuille de chiffres est une **carte des distances**. Pour aller de n'importe où vers cette case, il suffit de descendre les chiffres.

Dans Ladybug, un Ladybug de l'ordinateur (`LadybugPilot`) fait ce calcul chaque fois qu'il remplit une case : une carte pour lui, une carte pour chaque fantôme dangereux. Puis il applique quatre règles, dans l'ordre, et prend la première qui répond.

**🔵 Dans Ladybug (confirmé)**

*La carte* : `DistanceMap.from(case, labyrinthe, avecTunnels)` parcourt le labyrinthe en largeur. Les tunnels comptent pour le Ladybug (il peut les prendre), pas pour un fantôme (il ne les prend pas).

```java
var mine = DistanceMap.from(here, maze, true);          // le Ladybug passe par les tunnels
var ghostMaps = dangerousGhosts(ghosts).stream()
        .map(g -> DistanceMap.from(g.getPositionBlock(), maze, false)).toList();
```

*Les quatre règles* de `LadybugPilot.decide`, dans l'ordre :

1. **Fuir** un fantôme dangereux à 4 cases ou moins (`DANGER_DISTANCE`), vers la direction qui laisse le plus de cases où arriver *avant* lui. Sans effet tant que le Ladybug clignote (il est protégé après une vie perdue).
2. **Chasser** un fantôme effrayé à 10 cases ou moins (`CHASE_DISTANCE`).
3. Aller à la **méga-gomme** la plus proche quand un fantôme dangereux rôde à 8 cases ou moins (`MEGA_POINT_DISTANCE`).
4. Manger la **gomme ou le fruit** le plus proche, en laissant à un autre Ladybug ce qu'il atteint avant lui.

*Décider sur une case seulement* : entre deux cases, le pilote garde sa direction. La case d'un personnage vaut `pixel / 48`, arrondi vers le bas : vers la gauche ou le haut, il est « sur la case suivante » dès le premier pixel. Le pilote redécidait alors depuis cette case, un seuil (4 ou 8 cases) basculait, et le Ladybug tremblait sur place. Mesuré sur 20 parties : 15 856 demi-tours avant, 1 988 après. Le prix : face à un fantôme, la réaction attend la case suivante (une fraction de seconde, selon la vitesse).

*Pas de hasard* : deux parties identiques donnent les mêmes décisions. C'est ce qui permet un golden master (`computer-seed3`) : on fige le journal d'une partie où l'ordinateur joue, et le moindre changement de comportement saute aux yeux.

*Deux Ladybug de l'ordinateur* : à distance égale d'une gomme, le Ladybug placé avant dans la liste prend sa gomme la plus proche, l'autre en vise une autre. Sans cette règle, les deux jouaient sur la même case (vu à l'essai dans le navigateur).

*Les tunnels* : à l'entrée d'un tunnel, le Ladybug est téléporté à ce battement, et une demande de demi-tour serait prise de l'autre côté, qui le renverrait dans le tunnel, en boucle. Le pilote garde donc sa course à cet endroit (sauf pour fuir). Mesuré sur 20 parties : 1 493 téléportations avant la correction, 181 après ; 1 370 boucles avant, 74 après.

*Combien ça coûte* : une mesure à la demande (`-Dbeat.measure=true`, `BeatTimeTest`) donne 0,33 à 0,50 ms en moyenne par battement, 8 ms au pire, pour 40 ms disponibles.

*Et côté fantômes* : le même calcul sert à leur demi-tour entre deux cases. Un fantôme ne poursuit plus un Ladybug qui clignote : il se promène, et le Ladybug peut prendre la fuite.

**🟣 Le recul (vétéran)**

- **Ce n'est pas de l'intelligence artificielle** : quatre règles écrites à la main, sans apprentissage. Elles suffisent à passer le niveau 2 dans 20 parties sur 20, mais elles ne planifient pas plusieurs coups d'avance.
- **BFS ou Dijkstra** : tant que chaque pas coûte 1, le parcours en largeur suffit et reste plus simple et plus rapide que Dijkstra. Le changement s'imposerait si les cases avaient des coûts différents (terrain lent, fruit à éviter).
- **Les essais qui n'ont pas marché** : écarter les tunnels après trois passages a donné 4 857 boucles, bien pire. Un seul cas réel, mesuré, vaut mieux qu'une règle plausible.
- **Limite connue** : deux Ladybug de l'ordinateur sur la même case choisissent encore la même direction de fuite. Une piste : à égalité, le second évite la direction du premier.
- **Alternatives** : une recherche à profondeur limitée avec une fonction d'évaluation (comme aux échecs), ou une carte d'influence (danger par case) mise à jour à chaque battement.

**Exercice facultatif**

Ajoutez une cinquième règle : ramasser un fruit à 6 cases ou moins avant de chercher une gomme. Dans quel ordre la placer ? Écrivez le test d'abord (`LadybugPilotTest` contient des labyrinthes en texte faciles à copier), puis vérifiez qu'aucun golden master ne bouge sans que vous le vouliez.
