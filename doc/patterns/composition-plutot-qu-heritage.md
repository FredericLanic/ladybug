# Composition plutôt qu'héritage : des fantômes qu'on assemble au lieu de les écrire

> Source : Gamma et al., *Design Patterns* (« Favor object composition over class inheritance »), et Joshua Bloch, *Effective Java* (item « Favor composition over inheritance »). Introduit dans Ladybug à l'étape 6 (6.1, 6.2a, puis 6.5), en novembre 2026, sur décision de Frédéric : des fantômes 100 % configurables.

**🟢 L'idée en une image (junior)**

Deux façons d'avoir un robot qui fait la cuisine, nettoie et joue aux échecs :
- **l'héritage** : on construit un robot « cuisinier-nettoyeur », puis un robot « cuisinier-nettoyeur-joueur », puis un autre... une machine pour chaque combinaison ;
- **la composition** : on construit **un seul robot** avec des emplacements, et on y clipse les modules dont on a besoin (cuisine, ménage, échecs).

Pour les fantômes de Ladybug, c'est pareil. Avant, il y avait une classe par fantôme (`Blinky`, `Pinky`, `Inky`, `Clyde`). Maintenant il y a **une seule classe `Ghost`**, et on lui clipse ses modules dans un fichier XML : un nom, une couleur, une façon de se déplacer, une façon d'aller vite.

**🔵 Dans Ladybug (confirmé)**

*Avant* : une sous-classe par fantôme, et une classe mère qui les connaissait toutes.

```java
public abstract sealed class Ghost extends UserBody permits Blinky, Clyde, Inky, Pinky {
    public abstract void setInitSpeed(int numLevel);
    public abstract void setSpeed(int numLevel, int perCent);
    …
}

public final class Pinky extends Ghost {     // 39 lignes ; Inky et Clyde : le même texte,
    public void setInitSpeed(int numLevel) {  // à un détail près
        initSpeedIndex(getSpeedFunction().getRealIndexSpeedMinus(numLevel));
    }
    public void setSpeed(int numLevel, int perCent) { … }
}
```

Pour ajouter un cinquième fantôme, il fallait écrire une classe, l'ajouter à la liste `permits`, puis la déclarer dans le XML. Et trois de ces classes n'étaient que des copies d'un même code, avec des constantes différentes.

*Après* : les différences deviennent des **données** (le XML) et des **modules** (stratégie de déplacement, politique de vitesse).

```xml
<bean id="Blinky" class="com.kycox.game.body.ghost.Ghost" scope="prototype">
    <property name="name" value="Blinky" />
    <property name="color" value="RED" />
    <property name="behaviour" value="AGGRESSIVE" />      <!-- module : ChaseStrategy -->
    <property name="speedPolicy">                         <!-- module : RageSpeed autour de StandardSpeed -->
        …
    </property>
    <property name="speedFunction" ref="SpeedFunctionGhost" />
    <property name="sensitiveBehaviour" ref="GhostSensitiveBehaviour" />
</bean>
```

`Ghost` est devenue une classe concrète. Elle ne sait plus qui est Blinky : elle sait seulement qu'elle a un nom, une couleur, une stratégie et une politique de vitesse. Son nom, autrefois déduit du nom de la classe Java (`getClass()`), est maintenant une propriété comme une autre.

Le chemin s'est fait en trois temps, chacun vérifié par le golden master (journal des parties rejouées) :
1. 6.1 : le déplacement sort de `Ghost` dans des stratégies ([Strategy](strategy.md)) ;
2. 6.2a : la vitesse sort des quatre sous-classes dans des politiques ([Decorator](decorator.md) pour la rage) ;
3. 6.5 : il ne reste plus rien dans les sous-classes, on les supprime. Ajouter un fantôme = écrire un `<bean>`.

Où le trouver :
- [`Ghost`](../../src/main/java/com/kycox/game/body/ghost/Ghost.java) et [`application-context.xml`](../../modules/ladybug-spring/src/main/resources/application-context.xml)
- [`Ghosts`](../../src/test/java/com/kycox/game/testutil/Ghosts.java), l'utilitaire de test qui remplace `new Pinky()`

**🟣 Le recul (senior / vétéran)**

- *Principe* : l'héritage fige une relation « est un » à la compilation ; la composition exprime « a un » et se recompose à l'exécution. Un fantôme **n'est pas** un type de personnage : il **a** une façon de se déplacer et une façon d'aller vite. La preuve : les trois classes qui ne différaient que par des constantes.
- *L'ordre compte : refactoring d'abord, suppression ensuite.* On n'a supprimé les sous-classes qu'une fois vides. À chaque étape le golden master était identique à la ligne près, ce qui prouvait que rien ne bougeait. Supprimer les classes en premier aurait mélangé deux risques.
- *Ce que ça coûte* :
  - la logique de configuration glisse dans le XML : une faute de frappe (`behaviour="AGGRESIF"`) ne se voit plus à la compilation. Le test de chargement du contexte Spring (`SpringContextTest`) devient le filet de sécurité ;
  - sept fichiers de test utilisaient `new Pinky()` et ses semblables. Ils passent maintenant par un utilitaire (`Ghosts.named("Pinky")`), mécaniquement ;
  - le nom du fantôme, autrefois gratuit (nom de classe), doit être donné : s'il manque, `getName()` retombe sur « Ghost ».
- *Ce que ça rapporte* : un cinquième fantôme sans une ligne de Java, un fantôme aux réglages inédits (stratégie de Pinky, vitesse de Clyde) en trois lignes de XML, et une classe `Ghost` qui n'a plus à connaître ses futures variantes.
- *Quand l'héritage reste bon* : quand la sous-classe ajoute **vraiment** de l'état ou des méthodes qui n'existent pas ailleurs, et que la relation « est un » est stable. Ici, `Ghost extends UserBody` est resté un héritage : un fantôme est bien un corps pilotable par un joueur.
- *Limites actuelles* : les états du fantôme (normal, effrayé, mort, régénéré) sont toujours dans `Ghost`, hors de l'étape 6. Et la vue peut maintenant dessiner un nombre quelconque de fantômes, avec une image de repli pour une couleur inconnue ([Null Object](null-object.md)).

**✏️ Exercice**

Écrivez dans le XML un cinquième fantôme, « Sue », de couleur `PINK`, qui utilise la stratégie de Clyde (`behaviour="CALM"`) mais la vitesse de Blinky (`RageSpeed`). Que se passe-t-il dans la vue, qui ne connaît que quatre couleurs ? Quelle image s'affiche, et pourquoi ne plante-t-elle pas ?
