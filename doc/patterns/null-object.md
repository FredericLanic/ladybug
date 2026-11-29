# Null Object : une valeur de repli plutôt qu'un plantage

> Source : Martin Fowler, *Refactoring* (« Introduce Null Object ») ; Bobby Woolf, « Null Object » (*Pattern Languages of Program Design 3*). Appliqué dans Ladybug à l'étape 6 (6.1, 6.6 et I24), en novembre 2026.

**🟢 L'idée en une image (junior)**

Vous appelez quelqu'un qui n'est pas là : au lieu de laisser sonner dans le vide, un répondeur décroche et dit quelque chose de poli. L'appelant n'a pas besoin de savoir que la personne est absente.

Dans un programme, c'est pareil. Quand une information manque (un fantôme sans couleur, sans façon de se déplacer), on peut laisser le programme planter, ou lui donner une **valeur de repli** qui se comporte raisonnablement : une image par défaut, une stratégie neutre. Le reste du code n'a pas besoin de tester « est-ce vide ? » partout.

**🔵 Dans Ladybug (confirmé)**

Trois endroits de l'étape 6 ont une valeur de repli.

**1. Une couleur sans image** (6.6). *Avant* : `valueOf(color.name())` plantait si la couleur n'avait pas d'image.

```java
public static GhostsBodyImages of(GhostColor color) {
    return valueOf(color.name());                  // couleur inconnue ou nulle : exception
}
```

*Après* : une image par défaut, et le debug dessine en blanc.

```java
public static GhostsBodyImages of(GhostColor color) {
    if (color == null) return DEFAULT;             // DEFAULT = CYAN
    try {
        return valueOf(color.name());
    } catch (IllegalArgumentException unknownColor) {
        return DEFAULT;                            // plutôt qu'un plantage de la vue
    }
}
// GhostPalette.of(null) -> Color.WHITE
```

**2. Un fantôme sans façon de se déplacer** (6.1). La stratégie par défaut est « errer au hasard » :

```java
private GhostMoveStrategy moveStrategy = new WanderStrategy();    // jamais null
```

Avant, un fantôme sans `behaviour` plantait dans le `switch` (un `switch` sur `null` lève une exception). Maintenant, il erre : c'est exactement ce que faisait déjà le `default` du `switch` pour la valeur `CALM`.

**3. Pas d'échelle de difficulté dans le XML** (I24). Les classes qui en ont besoin ont une valeur par défaut, les 30 niveaux d'origine :

```java
public record DifficultyScale(int maxDifficultyLevel) {
    public static final DifficultyScale DEFAULT = new DifficultyScale(GameMainConstants.NBR_LEVELS);
}
// SpeedFunction : private DifficultyScale difficultyScale = DifficultyScale.DEFAULT;
```

C'est ce qui permet aux tests de créer un `new SpeedFunction()` sans configurer Spring.

Même idée pour le nom d'un fantôme : `Ghost.getName()` renvoie le nom du XML, sinon « Ghost ».

Où le trouver :
- [`GhostsBodyImages`](../../src/main/java/com/kycox/game/constant/ghost/GhostsBodyImages.java) et [`GhostPalette`](../../src/main/java/com/kycox/game/engine/view/ghost/GhostPalette.java), testés par [`GhostsBodyImagesTest`](../../src/test/java/com/kycox/game/constant/ghost/GhostsBodyImagesTest.java)
- [`Ghost`](../../src/main/java/com/kycox/game/body/ghost/Ghost.java) (stratégie par défaut) et [`DifficultyScale`](../../src/main/java/com/kycox/game/tools/maths/DifficultyScale.java)

**🟣 Le recul (senior / vétéran)**

- *Principe* : remplacer `null` (ou une exception) par un objet qui respecte le même contrat et fait « la chose neutre ». Le code appelant n'a plus de `if (x != null)`. Ici, on parle plus largement de **valeur par défaut** que de Null Object au sens strict (qui est une classe dédiée, `NoOpStrategy` par exemple) : `WanderStrategy` est une vraie stratégie, pas un objet vide.
- *Choisir le repli, c'est décider* : l'image par défaut est cyan, la couleur du debug est blanche. Ce choix est visible du joueur ; ici il ne se produit que si le XML déclare une couleur sans image, donc rarement. Le repli doit être **inoffensif**, pas forcément « juste ».
- *Le danger du repli silencieux* : une valeur par défaut peut **masquer une erreur de configuration**. Un fantôme à la mauvaise couleur ne plante plus, mais personne ne le remarque. Pour un réglage important, mieux vaut échouer au démarrage (le contexte Spring le fait quand une propriété du XML est inconnue). C'est pourquoi on n'a mis de repli que dans la **vue**, où un plantage serait pire que l'erreur.
- *Alternatives* : `Optional` pour dire explicitement « il peut manquer » (utilisé par `GhostsGroup.chooseHumanGhost`), ou une exception claire à la construction.
- *Piège* : un défaut qui change le comportement d'un test. Le test du robot dépendait, sans qu'on le sache, de la sensibilité des fantômes figée à ~25 % (un « défaut » involontaire : le niveau n'était jamais annoncé aux fantômes). Une valeur oubliée est un repli que personne n'a choisi.

**✏️ Exercice**

Que se passe-t-il si le XML déclare `<property name="color" value="GREEN" />` ? (Indice : regardez qui lit cette valeur, et quand l'erreur survient.) Où le repli de `GhostsBodyImages.of` ne sert-il à rien, et où un message d'erreur clair au démarrage vaudrait-il mieux ?
