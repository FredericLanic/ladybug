# Strategy : changer de façon de faire sans toucher au reste

> Source : Gamma, Helm, Johnson, Vlissides, *Design Patterns* (« Strategy »). Introduit dans Ladybug à l'étape 6 (6.1 pour le déplacement, 6.2a pour la vitesse), en novembre 2026.

**🟢 L'idée en une image (junior)**

Un GPS propose plusieurs façons d'aller au même endroit : « le plus rapide », « le plus court », « sans péage ». Vous ne changez pas de voiture pour autant : vous changez **la façon de calculer l'itinéraire**, et le reste du voyage ne bouge pas.

Dans Ladybug, un fantôme sait « se déplacer ». Mais Krok fonce sur Ladybug, Fizz lui tend une embuscade, Zorg erre au hasard. Chaque façon de choisir où aller est une **stratégie** : un petit objet qu'on branche sur le fantôme. Le fantôme, lui, ne sait plus laquelle il utilise : il appelle `move(...)` et la stratégie fait le travail.

**🔵 Dans Ladybug (confirmé)**

*Avant* : le choix était un `switch` à l'intérieur de `Ghost`, sur une énumération.

```java
// Ghost : tout fantôme embarque les trois comportements
private void moveByBehaviour(Ladybug ladybug, Maze maze) {
    switch (behaviour) {
        case SMART -> smartMoving(ladybug, maze);
        case AGGRESSIVE -> moveTo(ladybug.getPositionBlock(), maze);
        default -> defaultMoving(maze);
    }
}
```

Ajouter un quatrième comportement voulait dire ouvrir `Ghost`, ajouter une valeur à l'énumération et un cas au `switch`.

*Après* : une interface, trois classes d'une ligne chacune.

```java
public interface GhostMoveStrategy {
    void move(Ghost ghost, Ladybug ladybug, Maze maze);

    static GhostMoveStrategy of(GhostBehaviour behaviour) {      // le raccourci du XML
        return switch (behaviour) {
            case AGGRESSIVE -> new ChaseStrategy();
            case SMART      -> new AmbushStrategy();
            case CALM       -> new WanderStrategy();
        };
    }
}

public final class ChaseStrategy implements GhostMoveStrategy {
    public void move(Ghost ghost, Ladybug ladybug, Maze maze) {
        ghost.moveTo(ladybug.getPositionBlock(), maze);          // vise la case de Ladybug
    }
}
public final class AmbushStrategy implements GhostMoveStrategy {
    public void move(Ghost ghost, Ladybug ladybug, Maze maze) {
        ghost.moveTo(ladybug.getFrontPositionBlock(maze), maze); // vise la case devant elle
    }
}
```

`Ghost` garde une stratégie en champ, choisie quand on lui donne son `behaviour` (par exemple `behaviour="AGGRESSIVE"` dans le XML), et l'appelle :

```java
public void setBehaviour(GhostBehaviour behaviour) {
    this.behaviour = behaviour;
    this.moveStrategy = GhostMoveStrategy.of(behaviour);
}
// normalMoving : …
moveStrategy.move(this, ladybug, maze);
```

La **vitesse** a suivi le même chemin (6.2a) : `GhostSpeedPolicy` (`StandardSpeed`, et `RageSpeed` : voir la fiche [Decorator](decorator.md)) remplace trois copies du même code de vitesse dans `Fizz`, `Blub` et `Zorg`. Le XML choisit la politique de chaque fantôme.

Où le trouver :
- [`GhostMoveStrategy`](../../src/main/java/com/kycox/game/body/ghost/GhostMoveStrategy.java), [`ChaseStrategy`](../../src/main/java/com/kycox/game/body/ghost/ChaseStrategy.java), [`AmbushStrategy`](../../src/main/java/com/kycox/game/body/ghost/AmbushStrategy.java), [`WanderStrategy`](../../src/main/java/com/kycox/game/body/ghost/WanderStrategy.java)
- [`GhostSpeedPolicy`](../../src/main/java/com/kycox/game/body/ghost/GhostSpeedPolicy.java) et [`StandardSpeed`](../../src/main/java/com/kycox/game/body/ghost/StandardSpeed.java)
- [`GhostMoveStrategyTest`](../../src/test/java/com/kycox/game/body/ghost/GhostMoveStrategyTest.java)

**🟣 Le recul (senior / vétéran)**

- *Principe* : isoler une famille d'algorithmes interchangeables derrière une interface, pour que le client (`Ghost`) dépende de l'interface et non d'un cas particulier. Le `switch` sur un type est le signe classique qu'une stratégie est possible.
- *Le changement était-il sûr ?* Oui : c'est un refactoring pur. Le golden master (trois parties rejouées) est identique, et un test vérifie la case visée par chaque stratégie.
- *Une stratégie mince, volontairement* : les trois classes ne contiennent presque rien. Le vrai calcul (`moveTo`, `defaultMoving`) est resté dans `Ghost`, parce que la fuite, la régénération et la détection s'en servent aussi. On a rendu ces deux méthodes visibles dans le package plutôt que de les déplacer : déplacer le calcul aurait doublé le chantier pour un gain nul. Une stratégie n'a pas besoin d'être grosse pour être utile.
- *Stratégie ou état ?* Les états du fantôme (normal, effrayé, mort, régénéré) ressemblent à des stratégies mais n'en sont pas : ils changent **en cours de partie** sous l'effet du jeu, alors qu'une stratégie se choisit une fois (au XML). Pour les états, le pattern serait *State* ; `Ghost` garde donc sa machine à états, hors de l'étape 6.
- *Alternatives* : une lambda (`GhostMoveStrategy` est une interface à une seule méthode, donc utilisable comme interface fonctionnelle), ou la poursuite de l'énumération avec une méthode abstraite par valeur. L'énumération reste utile ici : elle sert de **raccourci** lisible dans le XML (`behaviour="AGGRESSIVE"`).
- *Pièges* :
  - **la stratégie par défaut** : un fantôme sans `behaviour` errait déjà au hasard via le `default` du `switch` ; la stratégie par défaut est donc `WanderStrategy` (voir [Null Object](null-object.md)) ;
  - **l'état partagé** : une stratégie ne doit pas garder d'état propre si on la partage entre fantômes ; ici elles n'en ont aucun, et chaque fantôme reçoit la sienne.

**✏️ Exercice**

Écrivez une quatrième stratégie, `FleeStrategy`, qui éloigne le fantôme de Ladybug (indice : `scaredOrFlashedMoving` fait déjà presque cela avec la carte des distances `DistanceMap`). Où brancheriez-vous le choix de cette stratégie sans toucher à `Ghost` ? Quelle valeur de l'énumération `GhostBehaviour` faudrait-il ajouter pour le raccourci du XML ?
