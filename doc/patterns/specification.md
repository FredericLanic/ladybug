# Specification : une règle du jeu qu'on peut lire et tester

> Source : Eric Evans et Martin Fowler, « Specifications » (*Domain-Driven Design*). Introduit dans Ladybug à l'étape 6.3 et 6.4 (`Perception`, `VisibilityRule`), en novembre 2026.

**🟢 L'idée en une image (junior)**

Le règlement d'une piscine : « les enfants de moins de 8 ans doivent être accompagnés ». Cette règle ne vit pas dans la tête du maître-nageur, ni dans dix endroits à la fois : elle est **écrite sur un panneau**, et n'importe qui peut la lire, la vérifier ou la changer.

Dans Ladybug, en mode « lampe », le joueur ne voit que ce qui est près de lui. Avant, cette règle (« à quelle distance voit-on le labyrinthe, et les fantômes ? ») était enfouie, avec des nombres écrits en dur, au milieu du code de dessin. Maintenant, c'est un **objet à part**, avec un nom, qu'on peut tester sans ouvrir de fenêtre.

**🔵 Dans Ladybug (confirmé)**

*Avant* : deux longues conditions dans `CentralView`, la classe qui dessine, avec des « 3.5 » et des « 4 » écrits en clair.

```java
// CentralView.drawGhosts
.filter(ghost -> ghost.position().distance(ladybugPosition) <= 4 * BLOCK_SIZE || !ghost.computed()
        || ghosts.stream().anyMatch(gc -> !gc.computed() && ghost.position().distance(gc.position()) <= 4 * BLOCK_SIZE)
        || !snapshot.isInGame()
        || !snapshot.litLampMode())

// CentralView.drawMaze
if ((ladybugPosition.distance(positionScreenBlock) <= 3.5 * BLOCK_SIZE)
        || snapshot.ghosts().stream().filter(g -> !g.computed()).anyMatch(
                g -> g.position().distance(positionScreenBlock) <= 3.5 * BLOCK_SIZE)
        || !snapshot.isInGame()
        || !snapshot.litLampMode()) { … }
```

Impossible à tester sans dessiner, et les deux règles se ressemblaient sans partager de code.

*Après* : une classe `VisibilityRule` pour la règle, un `record Perception` pour ses réglages.

```java
public record Perception(double lightRadius, double detectRadius, boolean seesOpponentAlways) {
    public static final Perception STANDARD = new Perception(3.5, 4.0, false);   // les valeurs de toujours
}

public final class VisibilityRule {
    public boolean isBlockVisible(Position blockPosition)  { … }   // « cette case est-elle dessinée ? »
    public boolean isGhostVisible(Position ghostPosition, boolean humanGhost) { … }

    public static VisibilityRule of(GameSnapshot snapshot, Perception perception) { … }
}

// CentralView : plus aucune distance en dur
var visibility = VisibilityRule.of(snapshot, Perception.STANDARD);
ghosts.stream().filter(ghost -> visibility.isGhostVisible(ghost.position(), !ghost.computed()))…
```

Les « observateurs » (Ladybug et les fantômes joués par un humain) sont la liste de personnages dont on calcule la vue. En écran partagé, la vue montre l'union de ce que voit chaque joueur local, comme avant.

Où le trouver :
- [`VisibilityRule`](../../modules/ladybug-core/src/main/java/com/kycox/game/visibility/VisibilityRule.java) et [`Perception`](../../modules/ladybug-core/src/main/java/com/kycox/game/tools/Perception.java)
- [`VisibilityRuleTest`](../../modules/ladybug-core/src/test/java/com/kycox/game/visibility/VisibilityRuleTest.java)

**🟣 Le recul (senior / vétéran)**

- *Principe* : une *Specification* encapsule une règle métier booléenne (« est-ce visible ? ») dans un objet nommé, réutilisable et testable seul. Elle sépare **la règle** de **ce qu'on fait du résultat** (dessiner).
- *Pourquoi ça compte ici* : la vue est du code Swing, que les tests automatiques ne peignent pas. Sortir la règle de la vue permet de la tester avec de simples positions : rayon exact (3,5 cases), juste au-delà, fantôme humain toujours visible, union des observateurs, mode sans lampe. Le rendu graphique, lui, reste vérifié à la main.
- *Un refactoring pur d'abord.* Les valeurs sont celles d'avant, rangées dans `Perception.STANDARD` ; l'affichage a été comparé avant et après. Changer les valeurs est une autre décision, qu'on a repoussée.
- *Une décision à ne pas oublier* : l'IA des fantômes détecte Ladybug avec `maximumAttackDist` (Clyde 2 cases, Inky 2,5, Blinky et Pinky aucune détection par la distance), alors qu'un joueur humain voit à 4 cases. Unifier ces rayons (idée du plan : un seul `detectRadius` pour l'IA **et** la vue, pour l'équité) rendrait le jeu plus dur. Frédéric a choisi de **garder comme avant** (29/11/2026). `Perception` n'est donc pas encore lue dans le XML par personnage : elle n'aurait de sens que si les valeurs différaient.
- *Les limites* : les murs ne bloquent pas la vue (pas de ligne de vue) ; `seesOpponentAlways` (voir l'adversaire dans le noir) existe mais reste à `false`.
- *Alternatives* : un simple prédicat (`Predicate<Position>`) suffirait pour une règle ; la classe se justifie dès qu'il y en a plusieurs qui partagent des réglages (ici deux, avec les mêmes observateurs). Un pattern *Visitor* serait excessif.
- *Piège* : une couverture de test partielle. Sonar a d'ailleurs refusé la PR au premier passage (couverture du nouveau code à 56 % pour 80 % exigés) : la méthode `of(snapshot, …)`, qui construit la règle à partir de l'état du jeu, n'était pas testée. Elle l'est maintenant, avec de faux snapshots.

**✏️ Exercice**

Ajoutez à `VisibilityRule` une règle « le mur bloque la vue » : un fantôme situé derrière un mur n'est pas vu, même à 2 cases. De quelle information la règle a-t-elle besoin en plus (indice : le `Maze`) ? Comment la lui passer sans qu'elle dépende de `CentralView` ?
